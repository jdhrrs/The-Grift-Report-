package com.example.data.repository

import com.example.alerts.AlertNotificationHelper
import com.example.data.local.AlertDao
import com.example.data.local.AlertEventEntity
import com.example.data.local.AlertRuleDao
import com.example.data.local.AlertRuleEntity
import com.example.data.local.DisclosureDao
import com.example.data.local.DisclosureEntity
import com.example.data.local.PublicSeedData
import com.example.data.local.TransactionDao
import com.example.data.local.TransactionEntity
import com.example.data.local.WalletDao
import com.example.data.local.WatchedWalletEntity
import com.example.data.remote.BlockscoutApi
import com.example.data.remote.EthWalletSnapshot
import com.example.data.remote.EthplorerClient
import com.example.domain.AlertEvent
import com.example.domain.AlertRuleConfig
import com.example.domain.DisclosureCategory
import com.example.domain.DisclosureRecord
import com.example.domain.Formatters
import com.example.domain.RiskLevel
import com.example.domain.SuspicionDetector
import com.example.domain.TokenHolding
import com.example.domain.TrackedTransaction
import com.example.domain.WalletSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant

data class SyncReport(
    val syncedWallets: Int,
    val failedWallets: Int,
    val newAlertsCount: Int,
    val errorMessage: String? = null
)

class WalletMonitorRepository(
    private val api: BlockscoutApi,
    private val httpClient: OkHttpClient,
    private val walletDao: WalletDao,
    private val transactionDao: TransactionDao,
    private val alertDao: AlertDao,
    private val alertRuleDao: AlertRuleDao,
    private val disclosureDao: DisclosureDao,
    private val notificationHelper: AlertNotificationHelper
) {

    val wallets: Flow<List<WalletSummary>> = walletDao.observeWallets().map { list ->
        list.map { it.toDomain() }
    }

    val transactions: Flow<List<TrackedTransaction>> = transactionDao.observeAllTransactions().map { list ->
        list.map { it.toDomain() }
    }

    val alerts: Flow<List<AlertEvent>> = alertDao.observeActiveAlerts().map { list ->
        list.map { it.toDomain() }
    }

    val unreadAlertCount: Flow<Int> = alertDao.observeUnreadCount()

    val rules: Flow<AlertRuleConfig> = alertRuleDao.observeRules().map { entity ->
        entity?.toDomain() ?: AlertRuleConfig()
    }

    val disclosures: Flow<List<DisclosureRecord>> = disclosureDao.observeDisclosures().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        walletDao.insertIgnoreWallets(PublicSeedData.defaultWallets)
        disclosureDao.upsertDisclosures(PublicSeedData.defaultDisclosures)
        if (alertRuleDao.getRulesOnce() == null) {
            alertRuleDao.upsertRules(AlertRuleEntity())
        }
    }

    suspend fun getWatchedAddressesOnce(): List<String> = withContext(Dispatchers.IO) {
        ensureSeeded()
        walletDao.getAllWalletsOnce().map { it.address }
    }

    suspend fun syncAllWallets(notifyOnNew: Boolean = true): SyncReport = withContext(Dispatchers.IO) {
        ensureSeeded()
        val currentWallets = walletDao.getAllWalletsOnce()
        val currentRules = alertRuleDao.getRulesOnce()?.toDomain() ?: AlertRuleConfig()
        val existingAlertIds = alertDao.getExistingAlertIds().toMutableSet()

        var synced = 0
        var failed = 0
        var newAlerts = 0
        var firstError: String? = null

        for (wallet in currentWallets) {
            val result = syncSingleWallet(wallet, currentRules, existingAlertIds, notifyOnNew)
            if (result.isSuccess) {
                synced++
                newAlerts += result.getOrDefault(0)
            } else {
                failed++
                if (firstError == null) {
                    firstError = result.exceptionOrNull()?.message
                }
            }
        }

        SyncReport(
            syncedWallets = synced,
            failedWallets = failed,
            newAlertsCount = newAlerts,
            errorMessage = if (synced == 0 && failed > 0) firstError ?: "Unable to reach blockchain indexers" else null
        )
    }

    suspend fun syncWalletByAddress(address: String): Result<Int> = withContext(Dispatchers.IO) {
        val canonical = address.trim().lowercase()
        val wallet = walletDao.getAllWalletsOnce().firstOrNull { it.address == canonical }
            ?: return@withContext Result.failure(IllegalArgumentException("Wallet not found"))
        val currentRules = alertRuleDao.getRulesOnce()?.toDomain() ?: AlertRuleConfig()
        val existingAlertIds = alertDao.getExistingAlertIds().toMutableSet()
        syncSingleWallet(wallet, currentRules, existingAlertIds, notifyOnNew = true)
    }

    private suspend fun syncSingleWallet(
        wallet: WatchedWalletEntity,
        rules: AlertRuleConfig,
        existingAlertIds: MutableSet<String>,
        notifyOnNew: Boolean
    ): Result<Int> {
        val blockscoutResult = runCatching { fetchFromBlockscout(wallet) }
        val snapshot = blockscoutResult.getOrNull()
            ?: runCatching { EthplorerClient.fetchWalletSnapshot(httpClient, wallet.address, wallet.label) }
                .getOrElse { fallbackError ->
                    val primaryError = blockscoutResult.exceptionOrNull()
                    val combinedMessage = formatSyncError(primaryError ?: fallbackError)
                    walletDao.upsertWallet(wallet.copy(lastError = combinedMessage))
                    return Result.failure(Exception(combinedMessage))
                }

        return persistWalletSnapshot(
            wallet = wallet,
            snapshot = snapshot,
            rules = rules,
            existingAlertIds = existingAlertIds,
            notifyOnNew = notifyOnNew
        )
    }

    private suspend fun fetchFromBlockscout(wallet: WatchedWalletEntity): EthWalletSnapshot {
        val addressInfo = api.getAddressInfo(wallet.address)
        val tokenBalances = runCatching { api.getTokenBalances(wallet.address) }.getOrDefault(emptyList())
        val txResp = runCatching { api.getTransactions(wallet.address) }.getOrNull()
        val tokenTxResp = runCatching { api.getTokenTransfers(wallet.address) }.getOrNull()

        val blockscoutEthPrice = addressInfo.exchangeRate?.toDoubleOrNull() ?: 0.0
        val ethPrice = if (blockscoutEthPrice > 0.0) {
            blockscoutEthPrice
        } else {
            EthplorerClient.fetchEthPriceUsd(httpClient)
        }
        val ethBalance = parseUnits(addressInfo.coinBalance, 18)

        val parsedTokens = tokenBalances.mapNotNull { dto ->
            val meta = dto.token ?: return@mapNotNull null
            val decimals = meta.decimals?.toIntOrNull() ?: 18
            val qty = parseUnits(dto.value, decimals)
            if (qty <= 0.0) return@mapNotNull null
            val symbol = meta.symbol?.takeIf { it.isNotBlank() } ?: "TOKEN"
            val price = meta.exchangeRate?.toDoubleOrNull()
                ?: if (symbol.uppercase() in setOf("USDC", "USDT", "DAI", "USD1", "USDS")) 1.0 else 0.0
            val usd = qty * price
            TokenHolding(
                symbol = symbol,
                name = meta.name?.takeIf { it.isNotBlank() } ?: symbol,
                balanceFormatted = Formatters.formatCryptoAmount(qty, symbol),
                usdValue = usd,
                contractAddress = (meta.addressHash ?: meta.address).orEmpty()
            )
        }.sortedByDescending { it.usdValue }

        val tokenUsdTotal = parsedTokens.sumOf { it.usdValue }
        val rawTxs = mutableListOf<TrackedTransaction>()

        // Parse native ETH / contract transactions
        txResp?.items.orEmpty().take(30).forEach { dto ->
            val hash = dto.hash ?: return@forEach
            val fromAddr = dto.from?.hash.orEmpty()
            val toAddr = dto.to?.hash.orEmpty()
            val valueEth = parseUnits(dto.value, 18)
            val usd = valueEth * ethPrice
            val gasFeeEth = parseUnits(dto.fee?.value, 18)
            val gasPriceGwei = parseUnits(dto.gasPrice, 9)
            val isOut = fromAddr.equals(wallet.address, ignoreCase = true)
            val isIn = toAddr.equals(wallet.address, ignoreCase = true)
            val isContractCall = dto.txTypes?.any { it.contains("contract", ignoreCase = true) } == true ||
                !dto.method.isNullOrBlank()
            val direction = when {
                isOut && isIn -> "CONTRACT"
                isOut -> "OUT"
                isIn -> "IN"
                else -> "CONTRACT"
            }

            rawTxs += TrackedTransaction(
                txHash = hash,
                walletAddress = wallet.address,
                walletLabel = wallet.label,
                direction = direction,
                assetSymbol = "ETH",
                amountFormatted = if (valueEth > 0) Formatters.formatCryptoAmount(valueEth, "ETH") else "Contract Call",
                usdValue = usd,
                fromAddress = fromAddr,
                fromLabel = dto.from?.name ?: dto.from?.ensDomainName,
                toAddress = toAddr,
                toLabel = dto.to?.name ?: dto.to?.ensDomainName,
                methodName = dto.method?.takeIf { it.isNotBlank() },
                isContractInteraction = isContractCall,
                isToVerifiedContract = dto.to?.isVerified ?: (dto.to?.isContract != true),
                isTokenTransfer = false,
                gasFeeEth = gasFeeEth,
                gasPriceGwei = gasPriceGwei,
                blockNumber = dto.blockNumber ?: 0L,
                timestampMs = parseIsoTimestampMs(dto.timestamp),
                status = dto.status ?: dto.result ?: "ok",
                riskScore = 0,
                riskLevel = RiskLevel.LOW,
                riskReasons = emptyList()
            )
        }

        // Parse ERC-20 token transfers
        tokenTxResp?.items.orEmpty().take(30).forEach { dto ->
            val baseHash = dto.transactionHash ?: dto.txHash ?: return@forEach
            val meta = dto.token
            val decimals = dto.total?.decimals?.toIntOrNull()
                ?: meta?.decimals?.toIntOrNull()
                ?: 18
            val amount = parseUnits(dto.total?.value, decimals)
            val symbol = meta?.symbol?.takeIf { it.isNotBlank() } ?: "ERC20"
            val price = meta?.exchangeRate?.toDoubleOrNull()
                ?: if (symbol.uppercase() in setOf("USDC", "USDT", "DAI", "USD1", "USDS")) 1.0 else 0.0
            val usd = amount * price
            val fromAddr = dto.from?.hash.orEmpty()
            val toAddr = dto.to?.hash.orEmpty()
            val isOut = fromAddr.equals(wallet.address, ignoreCase = true)
            val direction = if (isOut) "OUT" else "IN"
            val compositeKey = "${baseHash}_${symbol}_${if (isOut) "o" else "i"}"

            // Avoid cluttering with zero-value spam ERC-721/dust if native tx exists
            if (meta?.type?.equals("ERC-721", ignoreCase = true) == true && usd <= 0.0) {
                return@forEach
            }

            rawTxs += TrackedTransaction(
                txHash = compositeKey,
                walletAddress = wallet.address,
                walletLabel = wallet.label,
                direction = direction,
                assetSymbol = symbol,
                amountFormatted = Formatters.formatCryptoAmount(amount, symbol),
                usdValue = usd,
                fromAddress = fromAddr,
                fromLabel = dto.from?.name ?: dto.from?.ensDomainName,
                toAddress = toAddr,
                toLabel = dto.to?.name ?: dto.to?.ensDomainName,
                methodName = dto.method?.takeIf { it.isNotBlank() } ?: dto.type,
                isContractInteraction = false,
                isToVerifiedContract = true,
                isTokenTransfer = true,
                gasFeeEth = 0.0,
                gasPriceGwei = 0.0,
                blockNumber = dto.blockNumber ?: 0L,
                timestampMs = parseIsoTimestampMs(dto.timestamp),
                status = "ok",
                riskScore = 0,
                riskLevel = RiskLevel.LOW,
                riskReasons = emptyList()
            )
        }

        return EthWalletSnapshot(
            ethBalance = ethBalance,
            ethPriceUsd = ethPrice,
            topTokens = parsedTokens.take(8),
            tokenUsdTotal = tokenUsdTotal,
            transactions = rawTxs,
            isContract = addressInfo.isContract ?: wallet.isContract
        )
    }

    private suspend fun persistWalletSnapshot(
        wallet: WatchedWalletEntity,
        snapshot: EthWalletSnapshot,
        rules: AlertRuleConfig,
        existingAlertIds: MutableSet<String>,
        notifyOnNew: Boolean
    ): Result<Int> {
        val totalUsd = (snapshot.ethBalance * snapshot.ethPriceUsd) + snapshot.tokenUsdTotal

        // Score transactions with burst-window context
        val timestamps = snapshot.transactions.map { it.timestampMs }.filter { it > 0L }
        val scoredEntities = snapshot.transactions.map { tx ->
            val assessment = SuspicionDetector.evaluate(tx, timestamps, rules)
            val scored = tx.copy(
                riskScore = assessment.score,
                riskLevel = assessment.level,
                riskReasons = assessment.reasons
            )
            scored.toEntity()
        }

        // Persist wallet & transactions
        walletDao.upsertWallet(
            wallet.copy(
                ethBalance = snapshot.ethBalance,
                ethPriceUsd = snapshot.ethPriceUsd,
                tokenUsdTotal = snapshot.tokenUsdTotal,
                totalUsdValue = totalUsd,
                txCount = scoredEntities.size,
                isContract = snapshot.isContract,
                topTokensSerialized = serializeTokens(snapshot.topTokens),
                lastSyncedAtMs = System.currentTimeMillis(),
                lastError = null
            )
        )

        if (scoredEntities.isNotEmpty()) {
            transactionDao.upsertTransactions(scoredEntities)
        }

        // Create alert events for genuinely suspicious transfers or swaps
        val newAlertEntities = mutableListOf<AlertEventEntity>()
        val hadExistingAlerts = existingAlertIds.isNotEmpty()
        for (entity in scoredEntities) {
            val level = RiskLevel.fromString(entity.riskLevel)
            val isSwap = entity.riskReasonsSerialized.contains("Token swap detected", ignoreCase = true)
            if (!SuspicionDetector.shouldTriggerAlert(level, entity.riskScore, isSwap)) continue
            val alertId = "${entity.txHash}_${wallet.address}"
            if (alertId in existingAlertIds) continue

            val directionPhrase = when {
                isSwap -> "Swap"
                entity.direction == "OUT" -> "Outgoing"
                entity.direction == "IN" -> "Incoming"
                else -> "Contract"
            }
            val headline = "$directionPhrase ${entity.amountFormatted}"
            val valuePart = if (entity.usdValue >= 1.0) " (${Formatters.formatUsdCompact(entity.usdValue)})" else ""
            val summary = "${wallet.label}$valuePart • Score ${entity.riskScore}/100"

            newAlertEntities += AlertEventEntity(
                id = alertId,
                txHash = entity.txHash,
                walletAddress = wallet.address,
                walletLabel = wallet.label,
                headline = headline,
                summary = summary,
                assetSymbol = entity.assetSymbol,
                amountFormatted = entity.amountFormatted,
                usdValue = entity.usdValue,
                direction = entity.direction,
                riskScore = entity.riskScore,
                riskLevel = entity.riskLevel,
                reasonsSerialized = entity.riskReasonsSerialized,
                timestampMs = entity.timestampMs,
                isRead = false,
                isDismissed = false,
                wasNotified = false
            )
        }

        var insertedCount = 0
        if (newAlertEntities.isNotEmpty()) {
            val results = alertDao.insertIgnoreAlerts(newAlertEntities)
            newAlertEntities.forEachIndexed { idx, alertEntity ->
                if (results[idx] != -1L) {
                    existingAlertIds.add(alertEntity.id)
                    insertedCount++
                    // Dispatch system notification for live new alerts (and top 1 on initial seed)
                    if (notifyOnNew && rules.notificationsEnabled && (hadExistingAlerts || idx == 0)) {
                        val domainAlert = alertEntity.toDomain()
                        notificationHelper.postSuspiciousTransferAlert(domainAlert)
                        alertDao.markNotified(alertEntity.id)
                    }
                }
            }
        }

        return Result.success(insertedCount)
    }

    private fun formatSyncError(error: Throwable?): String {
        val raw = error?.message.orEmpty()
        return when {
            raw.contains("403") -> "Explorer temporarily blocked request (retry shortly)"
            raw.contains("429") -> "Rate limited by explorer API (retry shortly)"
            raw.contains("timeout", ignoreCase = true) -> "Explorer request timed out"
            raw.contains("Unable to resolve host", ignoreCase = true) -> "No internet connection"
            raw.isNotBlank() -> raw
            else -> "Sync failed"
        }
    }

    suspend fun addCustomWallet(address: String, label: String, note: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val trimmed = address.trim()
            if (!Formatters.isValidEthAddress(trimmed)) {
                return@withContext Result.failure(IllegalArgumentException("Enter a valid 0x Ethereum address (42 characters)."))
            }
            val canonical = trimmed.lowercase()
            val entity = WatchedWalletEntity(
                address = canonical,
                label = label.trim().ifEmpty { "Tracked Public Wallet" },
                attributionSource = note.trim().ifEmpty { "User Watchlist Entry" },
                category = "Custom Watch",
                isBuiltIn = false
            )
            walletDao.upsertWallet(entity)
            syncSingleWallet(
                entity,
                alertRuleDao.getRulesOnce()?.toDomain() ?: AlertRuleConfig(),
                alertDao.getExistingAlertIds().toMutableSet(),
                notifyOnNew = true
            )
            Result.success(Unit)
        }

    suspend fun removeCustomWallet(address: String) = withContext(Dispatchers.IO) {
        val canonical = address.trim().lowercase()
        walletDao.deleteCustomWallet(canonical)
        walletDao.deleteTransactionsForWallet(canonical)
    }

    suspend fun markAlertRead(id: String) = withContext(Dispatchers.IO) {
        alertDao.markRead(id)
    }

    suspend fun markAllAlertsRead() = withContext(Dispatchers.IO) {
        alertDao.markAllRead()
    }

    suspend fun dismissAlert(id: String) = withContext(Dispatchers.IO) {
        alertDao.dismissAlert(id)
    }

    suspend fun updateRules(config: AlertRuleConfig) = withContext(Dispatchers.IO) {
        alertRuleDao.upsertRules(
            AlertRuleEntity(
                id = 1,
                highValueThresholdUsd = config.highValueThresholdUsd,
                alertOnLargeOutflow = config.alertOnLargeOutflow,
                alertOnContractApproval = config.alertOnContractApproval,
                alertOnRapidBurst = config.alertOnRapidBurst,
                alertOnUnknownCounterparty = config.alertOnUnknownCounterparty,
                pollingIntervalSeconds = config.pollingIntervalSeconds,
                notificationsEnabled = config.notificationsEnabled
            )
        )
    }

    fun sendTestNotification(): Boolean = notificationHelper.postTestNotification()

    fun hasNotificationPermission(): Boolean = notificationHelper.hasNotificationPermission()

    // --- Helpers ---

    private fun parseUnits(raw: String?, decimals: Int): Double {
        if (raw.isNullOrBlank()) return 0.0
        return try {
            val bd = BigDecimal(raw.trim())
            val safeDecimals = decimals.coerceIn(0, 36)
            bd.movePointLeft(safeDecimals).setScale(8, RoundingMode.HALF_UP).toDouble()
        } catch (_: Exception) {
            0.0
        }
    }

    private fun parseIsoTimestampMs(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        return try {
            Instant.parse(raw.trim()).toEpochMilli()
        } catch (_: Exception) {
            0L
        }
    }

    private fun serializeTokens(tokens: List<TokenHolding>): String =
        tokens.joinToString(";;") { t ->
            listOf(t.symbol, t.name, t.balanceFormatted, t.usdValue.toString(), t.contractAddress)
                .joinToString("|") { it.replace("|", " ").replace(";;", " ") }
        }

    private fun deserializeTokens(serialized: String): List<TokenHolding> {
        if (serialized.isBlank()) return emptyList()
        return serialized.split(";;").mapNotNull { chunk ->
            val parts = chunk.split("|")
            if (parts.size < 5) null
            else TokenHolding(
                symbol = parts[0],
                name = parts[1],
                balanceFormatted = parts[2],
                usdValue = parts[3].toDoubleOrNull() ?: 0.0,
                contractAddress = parts[4]
            )
        }
    }

    private fun WatchedWalletEntity.toDomain() = WalletSummary(
        address = address,
        label = label,
        attributionSource = attributionSource,
        category = category,
        isBuiltIn = isBuiltIn,
        ethBalance = ethBalance,
        ethPriceUsd = ethPriceUsd,
        tokenUsdTotal = tokenUsdTotal,
        totalUsdValue = totalUsdValue,
        txCount = txCount,
        lastSyncedAtMs = lastSyncedAtMs,
        lastError = lastError,
        isContract = isContract,
        topTokens = deserializeTokens(topTokensSerialized)
    )

    private fun TrackedTransaction.toEntity() = TransactionEntity(
        txHash = txHash,
        walletAddress = walletAddress,
        walletLabel = walletLabel,
        direction = direction,
        assetSymbol = assetSymbol,
        amountFormatted = amountFormatted,
        usdValue = usdValue,
        fromAddress = fromAddress,
        fromLabel = fromLabel,
        toAddress = toAddress,
        toLabel = toLabel,
        methodName = methodName,
        isContractInteraction = isContractInteraction,
        isToVerifiedContract = isToVerifiedContract,
        isTokenTransfer = isTokenTransfer,
        gasFeeEth = gasFeeEth,
        gasPriceGwei = gasPriceGwei,
        blockNumber = blockNumber,
        timestampMs = timestampMs,
        status = status,
        riskScore = riskScore,
        riskLevel = riskLevel.name,
        riskReasonsSerialized = riskReasons.joinToString("||")
    )

    private fun TransactionEntity.toDomain() = TrackedTransaction(
        txHash = txHash,
        walletAddress = walletAddress,
        walletLabel = walletLabel,
        direction = direction,
        assetSymbol = assetSymbol,
        amountFormatted = amountFormatted,
        usdValue = usdValue,
        fromAddress = fromAddress,
        fromLabel = fromLabel,
        toAddress = toAddress,
        toLabel = toLabel,
        methodName = methodName,
        isContractInteraction = isContractInteraction,
        isToVerifiedContract = isToVerifiedContract,
        isTokenTransfer = isTokenTransfer,
        gasFeeEth = gasFeeEth,
        gasPriceGwei = gasPriceGwei,
        blockNumber = blockNumber,
        timestampMs = timestampMs,
        status = status,
        riskScore = riskScore,
        riskLevel = RiskLevel.fromString(riskLevel),
        riskReasons = riskReasonsSerialized.split("||").filter { it.isNotBlank() }
    )

    private fun AlertEventEntity.toDomain() = AlertEvent(
        id = id,
        txHash = txHash,
        walletAddress = walletAddress,
        walletLabel = walletLabel,
        headline = headline,
        summary = summary,
        assetSymbol = assetSymbol,
        amountFormatted = amountFormatted,
        usdValue = usdValue,
        direction = direction,
        riskScore = riskScore,
        riskLevel = RiskLevel.fromString(riskLevel),
        reasons = reasonsSerialized.split("||").filter { it.isNotBlank() },
        timestampMs = timestampMs,
        isRead = isRead,
        isDismissed = isDismissed
    )

    private fun AlertRuleEntity.toDomain() = AlertRuleConfig(
        highValueThresholdUsd = highValueThresholdUsd,
        alertOnLargeOutflow = alertOnLargeOutflow,
        alertOnContractApproval = alertOnContractApproval,
        alertOnRapidBurst = alertOnRapidBurst,
        alertOnUnknownCounterparty = alertOnUnknownCounterparty,
        pollingIntervalSeconds = pollingIntervalSeconds,
        notificationsEnabled = notificationsEnabled
    )

    private fun DisclosureEntity.toDomain() = DisclosureRecord(
        id = id,
        title = title,
        entityName = entityName,
        category = DisclosureCategory.entries.firstOrNull { it.name == category } ?: DisclosureCategory.ENTITIES,
        filingForm = filingForm,
        filingYear = filingYear,
        valueRangeLabel = valueRangeLabel,
        estimatedMidUsd = estimatedMidUsd,
        incomeStreamLabel = incomeStreamLabel,
        summary = summary,
        linkedWalletAddress = linkedWalletAddress,
        sourceUrl = sourceUrl,
        verificationNote = verificationNote
    )
}
