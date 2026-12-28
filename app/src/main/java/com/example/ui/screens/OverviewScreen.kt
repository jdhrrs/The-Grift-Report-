package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.AlertEvent
import com.example.domain.EventCategory
import com.example.domain.EventCorrelationSummary
import com.example.domain.Formatters
import com.example.domain.PollingIntervalOption
import com.example.domain.RiskLevel
import com.example.domain.TrackedTransaction
import com.example.service.StreamConnectionState
import com.example.ui.LedgerUiState
import com.example.ui.components.IndependentDisclaimerStrip
import com.example.ui.components.LivePulsePill
import com.example.ui.components.RiskActivitySparkline
import com.example.ui.components.RiskBadge
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.accentColor
import com.example.ui.theme.CivicSapphire
import com.example.ui.theme.CivicSapphireBright
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.RiskCleared
import com.example.ui.theme.RiskCritical
import com.example.ui.theme.RiskElevated
import com.example.ui.theme.RiskHigh
import com.example.ui.theme.Surface0
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val previewDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

private fun formatPreviewDate(iso: String): String = runCatching {
    LocalDate.parse(iso.trim()).format(previewDateFormatter)
}.getOrDefault(iso)

@Composable
fun OverviewScreen(
    state: LedgerUiState,
    onScanNow: () -> Unit,
    onToggleMonitorService: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenWallets: () -> Unit,
    onOpenStocks: (String?) -> Unit,
    onOpenEvents: (EventCategory?) -> Unit,
    onOpenRules: () -> Unit,
    onInspectAlert: (AlertEvent) -> Unit,
    onInspectTransaction: (TrackedTransaction) -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_terminal)
    } else {
        null
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Telemetry Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, OutlineSubtle),
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 228.dp)) {
                    AsyncImage(
                        model = R.drawable.img_hero_terminal,
                        contentDescription = "Tracked public records header background",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Surface0.copy(alpha = 0.96f),
                                        Surface0.copy(alpha = 0.80f),
                                        Surface0.copy(alpha = 0.35f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LivePulsePill(
                                isSyncing = state.isSyncing || state.monitorStatus.connectionState == StreamConnectionState.STREAMING,
                                intervalLabel = if (state.monitorStatus.isServiceRunning) {
                                    "Live"
                                } else {
                                    PollingIntervalOption.fromSeconds(state.rules.pollingIntervalSeconds).label
                                }
                            )
                            Text(
                                text = "Public Records",
                                style = MaterialTheme.typography.labelMedium,
                                color = CivicSapphireBright
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Tracked Crypto Value",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkSecondary
                            )
                            Text(
                                text = if (state.totalTrackedUsd > 0) {
                                    Formatters.formatUsdCompact(state.totalTrackedUsd)
                                } else if (state.isSyncing) {
                                    "Loading…"
                                } else {
                                    "—"
                                },
                                style = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${state.wallets.size} wallets · ${state.stockTrades.size} stock filings · ${state.transactions.size} transfers",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onScanNow,
                                enabled = !state.isSyncing,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CivicSapphire),
                                modifier = Modifier.testTag("scan_now_button")
                            ) {
                                if (state.isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = "Refresh data now",
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (state.isSyncing) "Updating…" else "Refresh")
                            }
                            OutlinedButton(
                                onClick = onOpenRules,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, OutlineSubtle),
                                modifier = Modifier.testTag("open_rules_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "Alert settings",
                                    modifier = Modifier.size(17.dp),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Alert Settings", color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }

        // Dynamic Plain-English Summary Card
        item {
            TodaySummaryCard(state = state)
        }

        // Chart-Free "Connect the Dots" Story Preview Card
        val featuredStory = state.featuredStory
        if (featuredStory != null) {
            item {
                ConnectTheDotsPreviewCard(
                    story = featuredStory,
                    onOpenPardons = { onOpenEvents(featuredStory.event.category) },
                    onOpenAllEvents = { onOpenEvents(null) }
                )
            }
        }

        // Plain-English Quick Guide Card
        item {
            QuickGuideCard()
        }

        // Real-Time WebSocket Foreground Service Control Card
        item {
            val status = state.monitorStatus
            val isLive = status.connectionState == StreamConnectionState.STREAMING
            val accent = when (status.connectionState) {
                StreamConnectionState.STREAMING -> RiskCleared
                StreamConnectionState.CONNECTING, StreamConnectionState.RECONNECTING -> RiskElevated
                StreamConnectionState.ERROR -> RiskCritical
                StreamConnectionState.STOPPED -> CivicSapphireBright
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (status.isServiceRunning) accent.copy(alpha = 0.5f) else OutlineSubtle
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Sensors,
                            contentDescription = "Live WebSocket monitor",
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Text(
                                text = when (status.connectionState) {
                                    StreamConnectionState.STREAMING -> "Live Alert Monitor · Watching"
                                    StreamConnectionState.CONNECTING -> "Live Alert Monitor · Connecting…"
                                    StreamConnectionState.RECONNECTING -> "Live Alert Monitor · Reconnecting…"
                                    StreamConnectionState.ERROR -> "Live Alert Monitor · Issue"
                                    StreamConnectionState.STOPPED -> "Live Alert Monitor · Paused"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val subtext = when {
                            status.latestBlockNumber > 0L ->
                                "Watching new transfers in real time (${status.eventsReceived} spotted)"
                            status.isServiceRunning -> status.lastMessage
                            else -> "Tap Start to get pinged when large moves happen"
                        }
                        Text(
                            text = subtext,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isLive) RiskCleared else InkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = onToggleMonitorService,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (status.isServiceRunning) RiskCritical.copy(alpha = 0.18f) else CivicSapphire.copy(alpha = 0.22f),
                            contentColor = if (status.isServiceRunning) RiskCritical else CivicSapphireBright
                        ),
                        modifier = Modifier.testTag("toggle_live_monitor_button")
                    ) {
                        Icon(
                            imageVector = if (status.isServiceRunning) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                            contentDescription = if (status.isServiceRunning) "Stop stream" else "Start stream",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (status.isServiceRunning) "Stop" else "Start")
                    }
                }
            }
        }

        // Family Stock Watchlist Ticker Strip (DJT, PSQH, DOMH, ABTC, QXO)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Family Stocks & Insider Filings",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(onClick = { onOpenStocks(null) }) {
                        Text("${state.stockTrades.size} filings")
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open stocks",
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.stockQuotes.isEmpty()) {
                        listOf("DJT", "PSQH", "DOMH", "ABTC", "QXO").forEach { sym ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, OutlineSubtle),
                                modifier = Modifier
                                    .width(116.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenStocks(sym) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = sym,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = CivicSapphireBright
                                    )
                                    Text(
                                        text = if (state.isSyncing) "Loading…" else "—",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                        color = InkMuted
                                    )
                                }
                            }
                        }
                    } else {
                        state.stockQuotes.forEach { quote ->
                            val up = quote.changeUsd >= 0.0
                            val accent = if (up) RiskCleared else RiskCritical
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, OutlineSubtle),
                                modifier = Modifier
                                    .width(126.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenStocks(quote.symbol) }
                                    .testTag("ticker_chip_${quote.symbol.lowercase()}")
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = quote.symbol,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = quote.personTag.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = String.format(Locale.US, "$%.2f", quote.price),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%+.2f%%", quote.changePct),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sync Error Notice (if offline / rate limited)
        if (state.syncError != null && state.transactions.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, RiskCritical.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = "Sync warning",
                            tint = RiskCritical
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Live Feed Unavailable",
                                style = MaterialTheme.typography.titleSmall,
                                color = RiskCritical
                            )
                            Text(
                                text = state.syncError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Key Metric Row
        item {
            val peakLabel = when {
                state.peakRiskScore >= 80 -> "Major"
                state.peakRiskScore >= 55 -> "High"
                state.peakRiskScore >= 30 -> "Look"
                else -> "Quiet"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Alerts",
                    value = state.alerts.size.toString(),
                    accent = if (state.unreadAlertCount > 0) RiskCritical else RiskCleared,
                    caption = if (state.unreadAlertCount > 0) "${state.unreadAlertCount} new" else "Caught up",
                    icon = Icons.Outlined.NotificationsActive,
                    onClick = onOpenAlerts,
                    modifier = Modifier.weight(1f).testTag("metric_alerts_card")
                )
                MetricTile(
                    label = "Top Flag",
                    value = "${state.peakRiskScore}/100",
                    accent = RiskLevel.fromScore(state.peakRiskScore).accentColor(),
                    caption = peakLabel,
                    icon = Icons.Outlined.Shield,
                    onClick = onOpenAlerts,
                    modifier = Modifier.weight(1f).testTag("metric_risk_card")
                )
                MetricTile(
                    label = "Alert Min",
                    value = Formatters.formatUsdCompact(state.rules.highValueThresholdUsd),
                    accent = CivicSapphireBright,
                    caption = "Tap to adjust",
                    icon = Icons.Outlined.AccountBalanceWallet,
                    onClick = onOpenRules,
                    modifier = Modifier.weight(1f).testTag("metric_threshold_card")
                )
            }
        }

        // Optional Activity Chart (collapsed by default so no intimidating graphs greet readers)
        item {
            OptionalActivityChartCard(
                transactions = state.transactions,
                lastSyncAttemptMs = state.lastSyncAttemptMs
            )
        }

        // Highlighted Highest-Risk Alert Banner
        val topAlert = state.highestRiskAlert
        if (topAlert != null) {
            item {
                val accent = topAlert.riskLevel.accentColor()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onInspectAlert(topAlert) }
                        .testTag("top_alert_banner"),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Biggest Flag to Review",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = Formatters.formatRelativeTime(topAlert.timestampMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        RiskBadge(level = topAlert.riskLevel, score = topAlert.riskScore)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = topAlert.headline,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = topAlert.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                        if (topAlert.reasons.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = topAlert.reasons.first(),
                                style = MaterialTheme.typography.bodySmall,
                                color = RiskElevated,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tap for full plain-English breakdown →",
                            style = MaterialTheme.typography.labelSmall,
                            color = CivicSapphireBright
                        )
                    }
                }
            }
        }

        // Recent On-Chain Feed Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Latest Wallet Activity",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onOpenWallets,
                    modifier = Modifier.testTag("view_all_wallets_button")
                ) {
                    Text("Wallets")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "View wallets",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (state.transactions.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, OutlineSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (state.isSyncing) "Loading wallet activity…" else "No transfers loaded yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap Refresh above to pull the latest public transfers and stock filings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            }
        } else {
            items(state.transactions.take(6), key = { "${it.txHash}_${it.walletAddress}" }) { tx ->
                TransactionRowCard(
                    tx = tx,
                    onClick = { onInspectTransaction(tx) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            IndependentDisclaimerStrip()
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    caption: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TodaySummaryCard(state: LedgerUiState) {
    val walletText = if (state.totalTrackedUsd > 0.0) {
        "Watching ${state.wallets.size} public crypto wallets worth ${Formatters.formatUsdCompact(state.totalTrackedUsd)} total (${state.transactions.size} recent transfers loaded)."
    } else if (state.isSyncing) {
        "Checking ${state.wallets.size} public crypto wallets and recent stock filings right now…"
    } else {
        "Watching ${state.wallets.size} public crypto wallets. Tap Refresh to pull the latest balances."
    }

    val alertText = if (state.alerts.isNotEmpty()) {
        val top = state.highestRiskAlert
        if (top != null) {
            "${state.alerts.size} item${if (state.alerts.size == 1) "" else "s"} stood out for review. Top item: ${top.headline}."
        } else {
            "${state.alerts.size} item${if (state.alerts.size == 1) "" else "s"} crossed your ${Formatters.formatUsdCompact(state.rules.highValueThresholdUsd)} alert settings."
        }
    } else {
        "Nothing unusual has crossed your ${Formatters.formatUsdCompact(state.rules.highValueThresholdUsd)} alert limit yet."
    }

    val contextText = buildString {
        append("Loaded ${state.stockTrades.size} official stock filings")
        if (state.newsArticles.isNotEmpty()) {
            append(" and ${state.newsArticles.size} news headlines")
        }
        append(". Open Connect the Dots below to see pardons, policy news, and nearby money moves — no charts required.")
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_summary_card"),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CivicSapphire.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "The Short Version",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            SummaryLine(text = walletText, dotColor = CivicSapphireBright)
            SummaryLine(
                text = alertText,
                dotColor = if (state.alerts.isNotEmpty()) RiskElevated else RiskCleared
            )
            SummaryLine(text = contextText, dotColor = InkSecondary)
        }
    }
}

@Composable
private fun SummaryLine(text: String, dotColor: Color) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = InkSecondary
        )
    }
}

@Composable
private fun QuickGuideCard() {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { expanded = !expanded }
            .testTag("quick_guide_card"),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CivicSapphire.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.HelpOutline,
                        contentDescription = "How to read this app",
                        tint = CivicSapphireBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "How to Read This App",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Hide guide" else "Show guide",
                    tint = InkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GuideBullet(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        title = "Wallets",
                        desc = "Public crypto accounts tracked live — shows money moving in and out."
                    )
                    GuideBullet(
                        icon = Icons.Outlined.ShowChart,
                        title = "Stocks",
                        desc = "Official SEC paperwork filed when insiders buy or sell shares."
                    )
                    GuideBullet(
                        icon = Icons.Outlined.Newspaper,
                        title = "Events & News",
                        desc = "Major public dates and headlines lined up with that same 2-week span."
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideBullet(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = CivicSapphireBright,
            modifier = Modifier.padding(top = 2.dp).size(16.dp)
        )
        Text(
            text = "$title — $desc",
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )
    }
}

@Composable
private fun ConnectTheDotsPreviewCard(
    story: EventCorrelationSummary,
    onOpenPardons: () -> Unit,
    onOpenAllEvents: () -> Unit
) {
    val event = story.event
    val accent = when (event.category) {
        EventCategory.PARDONS -> RiskHigh
        EventCategory.REGULATORY -> RiskElevated
        EventCategory.FOREIGN_CAPITAL -> CivicSapphireBright
        EventCategory.VENTURES -> RiskCleared
        else -> InkSecondary
    }
    val hasOverlap = story.totalNearbyItems > 0
    val friendlyDate = remember(event.dateIso) { formatPreviewDate(event.dateIso) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("connect_dots_preview_card"),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Connect the Dots",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = event.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Simple 3-step stories linking public news and pardons with nearby wallet or stock activity.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Mini 2-step preview connector (no charts)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                Column(
                    modifier = Modifier
                        .width(22.dp)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .weight(1f)
                            .padding(vertical = 3.dp)
                            .background(OutlineSubtle)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 10.dp)
                ) {
                    Text(
                        text = "1. What happened · $friendlyDate",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .width(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (hasOverlap) CivicSapphireBright else InkMuted)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "2. Same 2-week window",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasOverlap) CivicSapphireBright else InkMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                    val overlapCopy = if (hasOverlap) {
                        buildString {
                            if (story.nearbyTxCount > 0) append("${story.nearbyTxCount} transfer${if (story.nearbyTxCount == 1) "" else "s"}")
                            if (story.nearbyTxCount > 0 && story.nearbyFilingCount > 0) append(" & ")
                            if (story.nearbyFilingCount > 0) append("${story.nearbyFilingCount} stock filing${if (story.nearbyFilingCount == 1) "" else "s"}")
                            append(" happened nearby — tap to see both sides.")
                        }
                    } else {
                        "No cached transfers in that 2-week span — tap to read both sides & sources."
                    }
                    Text(
                        text = overlapCopy,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onOpenPardons,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = accent.copy(alpha = 0.2f),
                        contentColor = accent
                    ),
                    modifier = Modifier.testTag("open_pardons_timeline_button")
                ) {
                    Text("See Pardons & Timeline")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open pardons and timeline",
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = onOpenAllEvents,
                    modifier = Modifier.testTag("open_all_events_button")
                ) {
                    Text("All stories")
                }
            }
        }
    }
}

@Composable
private fun OptionalActivityChartCard(
    transactions: List<TrackedTransaction>,
    lastSyncAttemptMs: Long
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { expanded = !expanded }
            .testTag("optional_chart_toggle_card"),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 32.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ShowChart,
                        contentDescription = "Optional activity chart",
                        tint = InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = if (expanded) "Hide Activity Chart" else "Show Activity Chart (optional)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (expanded) {
                                "Taller spikes mean bigger moves · Gold line = flagged"
                            } else {
                                "Prefer plain English? Leave this closed."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse chart" else "Expand chart",
                    tint = InkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    if (lastSyncAttemptMs > 0L) {
                        Text(
                            text = "Updated ${Formatters.formatRelativeTime(lastSyncAttemptMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    RiskActivitySparkline(
                        transactions = transactions,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                    )
                }
            }
        }
    }
}
