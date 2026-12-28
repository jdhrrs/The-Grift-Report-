package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.LedgerWatchApp
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * Foreground monitoring service connected to Ethereum mainnet via public WebSocket RPC
 * (wss://ethereum-rpc.publicnode.com).
 *
 * Subscribes to:
 * 1) `newHeads` — tracks live block headers and triggers periodic Blockscout reconciliation
 * 2) `logs` for ERC-20 Transfer(from, to, value) events where `from` is a watched public wallet,
 *    catching outgoing token transfers and DEX swaps within seconds.
 */
class BlockchainMonitorService : Service() {

    companion object {
        const val ACTION_START = "com.example.action.START_MONITOR"
        const val ACTION_STOP = "com.example.action.STOP_MONITOR"
        const val ACTION_REFRESH_SUBS = "com.example.action.REFRESH_SUBSCRIPTIONS"

        private const val SERVICE_CHANNEL_ID = "ledgerwatch_monitor_service"
        private const val SERVICE_NOTIFICATION_ID = 7701
        private const val WS_ENDPOINT = "wss://ethereum-rpc.publicnode.com"

        // keccak256("Transfer(address,address,uint256)")
        private const val ERC20_TRANSFER_TOPIC =
            "0xddf252ad1be2c89b69c2b068fc378daa952ba7f163c4a11628f55a4df523b3ef"

        // Throttles REST lookups triggered by rapid block headers
        private const val MIN_BLOCK_SYNC_GAP_MS = 28_000L
        private const val MIN_LOG_SYNC_GAP_MS = 4_000L

        fun start(context: Context) {
            val intent = Intent(context, BlockchainMonitorService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, BlockchainMonitorService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun refreshSubscriptions(context: Context) {
            if (!MonitorStatusHub.status.value.isServiceRunning) return
            val intent = Intent(context, BlockchainMonitorService::class.java).apply {
                action = ACTION_REFRESH_SUBS
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val wsClient by lazy {
        OkHttpClient.Builder()
            .pingInterval(25, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .build()
    }

    private var webSocket: WebSocket? = null
    private var shouldRun = false
    private val requestId = AtomicLong(1L)
    private var lastBlockSyncMs = 0L
    private var lastLogSyncMs = 0L
    private var reconnectAttempt = 0
    private var currentAddresses: List<String> = emptyList()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createServiceChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopMonitoring()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_REFRESH_SUBS -> {
                if (shouldRun) {
                    serviceScope.launch {
                        reconnectWebSocket()
                    }
                }
                return START_STICKY
            }

            else -> {
                promoteToForeground("Connecting to Ethereum mainnet stream…")
                if (!shouldRun) {
                    shouldRun = true
                    MonitorStatusHub.update {
                        it.copy(
                            isServiceRunning = true,
                            connectionState = StreamConnectionState.CONNECTING,
                            lastMessage = "Opening WebSocket stream…"
                        )
                    }
                    serviceScope.launch {
                        connectWebSocket()
                    }
                }
                return START_STICKY
            }
        }
    }

    private suspend fun connectWebSocket() {
        if (!shouldRun) return
        val app = application as LedgerWatchApp
        val wallets = runCatching { app.container.repository.getWatchedAddressesOnce() }
            .getOrDefault(emptyList())
        currentAddresses = wallets

        MonitorStatusHub.update {
            it.copy(
                connectionState = if (reconnectAttempt == 0) StreamConnectionState.CONNECTING else StreamConnectionState.RECONNECTING,
                watchedAddressCount = wallets.size,
                lastMessage = "Subscribing to ${wallets.size} public wallet${if (wallets.size == 1) "" else "s"}…"
            )
        }

        val request = Request.Builder()
            .url(WS_ENDPOINT)
            .header("User-Agent", "LedgerWatch-Android/1.0")
            .build()

        webSocket?.cancel()
        webSocket = wsClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                reconnectAttempt = 0
                MonitorStatusHub.update {
                    it.copy(
                        isServiceRunning = true,
                        connectionState = StreamConnectionState.STREAMING,
                        lastMessage = "Streaming live blocks & outgoing transfers"
                    )
                }
                updateServiceNotification("Live WSS active • Watching ${wallets.size} wallets")
                sendSubscriptions(webSocket, wallets)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleIncomingMessage(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (!shouldRun) return
                MonitorStatusHub.update {
                    it.copy(
                        connectionState = StreamConnectionState.RECONNECTING,
                        lastMessage = t.message?.take(60) ?: "Stream interrupted — retrying"
                    )
                }
                scheduleReconnect()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (shouldRun) scheduleReconnect()
            }
        })
    }

    private fun sendSubscriptions(ws: WebSocket, addresses: List<String>) {
        // 1. Live block header subscription
        val newHeads = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", requestId.getAndIncrement())
            put("method", "eth_subscribe")
            put("params", JSONArray().put("newHeads"))
        }
        ws.send(newHeads.toString())

        // 2. Real-time outgoing ERC-20 Transfer / Swap event log subscription per watched wallet
        if (addresses.isNotEmpty()) {
            val paddedFromTopics = JSONArray().apply {
                addresses.forEach { addr ->
                    val clean = addr.lowercase(Locale.US).removePrefix("0x")
                    if (clean.length == 40) {
                        put("0x" + "0".repeat(24) + clean)
                    }
                }
            }
            if (paddedFromTopics.length() > 0) {
                val filterObj = JSONObject().apply {
                    put("topics", JSONArray().put(ERC20_TRANSFER_TOPIC).put(paddedFromTopics))
                }
                val logSub = JSONObject().apply {
                    put("jsonrpc", "2.0")
                    put("id", requestId.getAndIncrement())
                    put("method", "eth_subscribe")
                    put("params", JSONArray().put("logs").put(filterObj))
                }
                ws.send(logSub.toString())
            }
        }
    }

    private fun handleIncomingMessage(raw: String) {
        try {
            val json = JSONObject(raw)
            if (json.optString("method") != "eth_subscription") return
            val params = json.optJSONObject("params") ?: return
            val result = params.optJSONObject("result") ?: return
            val now = System.currentTimeMillis()

            // Distinguish newHeads (has "number", no "topics") vs logs (has "topics")
            if (result.has("topics")) {
                val txHash = result.optString("transactionHash").ifBlank { return }
                val blockHex = result.optString("blockNumber")
                val blockNum = parseHexLong(blockHex)

                MonitorStatusHub.update {
                    it.copy(
                        eventsReceived = it.eventsReceived + 1,
                        lastEventAtMs = now,
                        latestBlockNumber = maxOf(it.latestBlockNumber, blockNum),
                        lastMessage = "Outgoing token/swap log detected • fetching details"
                    )
                }

                if (now - lastLogSyncMs >= MIN_LOG_SYNC_GAP_MS) {
                    lastLogSyncMs = now
                    serviceScope.launch {
                        runImmediateSync(reason = "WSS event ${txHash.take(10)}…")
                    }
                }
            } else if (result.has("number")) {
                val blockNum = parseHexLong(result.optString("number"))
                if (blockNum > 0L) {
                    MonitorStatusHub.update {
                        it.copy(
                            latestBlockNumber = maxOf(it.latestBlockNumber, blockNum),
                            lastEventAtMs = now,
                            connectionState = StreamConnectionState.STREAMING
                        )
                    }
                    updateServiceNotification(
                        "Block #${String.format(Locale.US, "%,d", blockNum)} • Watching ${currentAddresses.size} wallets"
                    )
                }

                // Periodically reconcile native ETH transfers & DEX router calls on new blocks
                if (now - lastBlockSyncMs >= MIN_BLOCK_SYNC_GAP_MS) {
                    lastBlockSyncMs = now
                    serviceScope.launch {
                        runImmediateSync(reason = "Block #$blockNum check")
                    }
                }
            }
        } catch (_: Exception) {
            // Ignore malformed subscription frames safely
        }
    }

    private suspend fun runImmediateSync(reason: String) {
        val app = application as LedgerWatchApp
        val report = app.container.repository.syncAllWallets(notifyOnNew = true)
        if (report.newAlertsCount > 0) {
            MonitorStatusHub.update {
                it.copy(
                    lastAlertHeadline = "${report.newAlertsCount} new alert(s) via $reason",
                    lastMessage = "Flagged ${report.newAlertsCount} new transfer/swap alert(s)"
                )
            }
            updateServiceNotification("Alert flagged! ${report.newAlertsCount} new event(s) detected")
        }
    }

    private fun scheduleReconnect() {
        if (!shouldRun) return
        reconnectAttempt++
        val delayMs = (3_000L * reconnectAttempt.coerceAtMost(10)).coerceAtMost(30_000L)
        serviceScope.launch {
            delay(delayMs)
            if (shouldRun) connectWebSocket()
        }
    }

    private suspend fun reconnectWebSocket() {
        webSocket?.cancel()
        webSocket = null
        connectWebSocket()
    }

    private fun stopMonitoring() {
        shouldRun = false
        webSocket?.close(1000, "User stopped monitor")
        webSocket = null
        MonitorStatusHub.resetStopped()
    }

    private fun parseHexLong(hex: String?): Long {
        if (hex.isNullOrBlank()) return 0L
        return runCatching { hex.removePrefix("0x").toLong(16) }.getOrDefault(0L)
    }

    private fun promoteToForeground(contentText: String) {
        val notification = buildServiceNotification(contentText)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                SERVICE_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(SERVICE_NOTIFICATION_ID, notification)
        }
    }

    private fun updateServiceNotification(contentText: String) {
        if (!shouldRun) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(SERVICE_NOTIFICATION_ID, buildServiceNotification(contentText))
    }

    private fun buildServiceNotification(contentText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            SERVICE_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, BlockchainMonitorService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            SERVICE_NOTIFICATION_ID + 1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, SERVICE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alert_badge)
            .setContentTitle("The Grift Watch Live Monitor")
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openPending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    private fun createServiceChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                SERVICE_CHANNEL_ID,
                "Live Blockchain Stream Status",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ongoing status while The Grift Watch monitors Ethereum mainnet via WebSocket."
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stopMonitoring()
        serviceScope.cancel()
        super.onDestroy()
    }
}
