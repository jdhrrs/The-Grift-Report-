package com.example.domain

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

enum class RiskLevel(val label: String, val sortRank: Int) {
    CRITICAL("Critical", 4),
    HIGH("High Risk", 3),
    ELEVATED("Elevated", 2),
    LOW("Normal", 1);

    companion object {
        fun fromScore(score: Int): RiskLevel = when {
            score >= 80 -> CRITICAL
            score >= 55 -> HIGH
            score >= 30 -> ELEVATED
            else -> LOW
        }

        fun fromString(raw: String): RiskLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LOW
    }
}

enum class AlertSeverityFilter(val label: String) {
    ALL("All"),
    CRITICAL("Critical"),
    HIGH("High"),
    ELEVATED("Elevated"),
    UNREAD("Unread")
}

enum class DisclosureCategory(val label: String) {
    ALL("All Filings"),
    CRYPTO("Digital Assets"),
    EQUITIES("Equities & Media"),
    ENTITIES("Holdings & LLCs"),
    REAL_ESTATE("Real Estate")
}

enum class PollingIntervalOption(val label: String, val seconds: Long) {
    SEC_30("30s", 30L),
    MIN_1("1m", 60L),
    MIN_5("5m", 300L),
    MANUAL("Manual", 0L);

    companion object {
        fun fromSeconds(seconds: Long): PollingIntervalOption =
            entries.firstOrNull { it.seconds == seconds } ?: MIN_1
    }
}

data class TokenHolding(
    val symbol: String,
    val name: String,
    val balanceFormatted: String,
    val usdValue: Double,
    val contractAddress: String
)

data class WalletSummary(
    val address: String,
    val label: String,
    val attributionSource: String,
    val category: String,
    val isBuiltIn: Boolean,
    val ethBalance: Double,
    val ethPriceUsd: Double,
    val tokenUsdTotal: Double,
    val totalUsdValue: Double,
    val txCount: Int,
    val lastSyncedAtMs: Long,
    val lastError: String?,
    val isContract: Boolean,
    val topTokens: List<TokenHolding> = emptyList()
)

data class TrackedTransaction(
    val txHash: String,
    val walletAddress: String,
    val walletLabel: String,
    val direction: String, // "IN", "OUT", "CONTRACT"
    val assetSymbol: String,
    val amountFormatted: String,
    val usdValue: Double,
    val fromAddress: String,
    val fromLabel: String?,
    val toAddress: String,
    val toLabel: String?,
    val methodName: String?,
    val isContractInteraction: Boolean,
    val isToVerifiedContract: Boolean,
    val isTokenTransfer: Boolean,
    val gasFeeEth: Double,
    val gasPriceGwei: Double,
    val blockNumber: Long,
    val timestampMs: Long,
    val status: String,
    val riskScore: Int,
    val riskLevel: RiskLevel,
    val riskReasons: List<String>
)

data class AlertEvent(
    val id: String,
    val txHash: String,
    val walletAddress: String,
    val walletLabel: String,
    val headline: String,
    val summary: String,
    val assetSymbol: String,
    val amountFormatted: String,
    val usdValue: Double,
    val direction: String,
    val riskScore: Int,
    val riskLevel: RiskLevel,
    val reasons: List<String>,
    val timestampMs: Long,
    val isRead: Boolean,
    val isDismissed: Boolean
)

data class AlertRuleConfig(
    val highValueThresholdUsd: Double = 250_000.0,
    val alertOnLargeOutflow: Boolean = true,
    val alertOnContractApproval: Boolean = true,
    val alertOnRapidBurst: Boolean = true,
    val alertOnUnknownCounterparty: Boolean = true,
    val pollingIntervalSeconds: Long = 60L,
    val notificationsEnabled: Boolean = true
)

data class DisclosureRecord(
    val id: String,
    val title: String,
    val entityName: String,
    val category: DisclosureCategory,
    val filingForm: String,
    val filingYear: String,
    val valueRangeLabel: String,
    val estimatedMidUsd: Double,
    val incomeStreamLabel: String,
    val summary: String,
    val linkedWalletAddress: String?,
    val sourceUrl: String,
    val verificationNote: String
)

enum class TrackedFamilyMember(val label: String) {
    ALL("All"),
    PRESIDENT("Trump"),
    DON_JR("Don Jr."),
    ERIC_TRUMP("Eric"),
    JARED_KUSHNER("Kushner")
}

data class StockQuote(
    val symbol: String,
    val companyName: String,
    val personTag: TrackedFamilyMember = TrackedFamilyMember.PRESIDENT,
    val price: Double,
    val previousClose: Double,
    val dayHigh: Double,
    val dayLow: Double,
    val volume: Long,
    val fiftyTwoWeekHigh: Double,
    val fiftyTwoWeekLow: Double,
    val closeHistory: List<Double>,
    val updatedAtMs: Long
) {
    val changeUsd: Double get() = if (previousClose > 0.0) price - previousClose else 0.0
    val changePct: Double get() = if (previousClose > 0.0) (changeUsd / previousClose) * 100.0 else 0.0
}

data class StockTradeFiling(
    val id: String,
    val ticker: String,
    val personTag: TrackedFamilyMember,
    val personLabel: String,
    val accessionNumber: String,
    val formType: String, // "4", "144", "SC 13D", "13F-HR", "8-K"
    val filingDate: String,
    val ownerName: String,
    val ownerRole: String,
    val actionLabel: String, // "Sale", "Purchase", "Gift / Transfer", "Proposed Sale", "13F Holdings"
    val transactionCode: String,
    val securityTitle: String,
    val shares: Double,
    val pricePerShare: Double,
    val estimatedUsdValue: Double,
    val isDisposition: Boolean,
    val isNotableAlert: Boolean,
    val filingUrl: String
)

enum class EventCategory(val label: String) {
    ALL("All Events"),
    PARDONS("Pardons & Clemency"),
    REGULATORY("SEC / Regulatory"),
    FOREIGN_CAPITAL("Foreign Capital"),
    VENTURES("Family Ventures"),
    POLICY("Policy & Diplomacy")
}

data class PublicEventRecord(
    val id: String,
    val title: String,
    val dateIso: String, // YYYY-MM-DD
    val timestampMs: Long,
    val category: EventCategory,
    val personLabel: String,
    val factualSummary: String,
    val criticsPerspective: String,
    val responsePerspective: String,
    val attributionSource: String,
    val sourceUrl: String,
    val linkedWalletAddress: String? = null,
    val linkedTicker: String? = null
)

data class EventCorrelationSummary(
    val event: PublicEventRecord,
    val nearbyTxCount: Int,
    val nearbyFilingCount: Int,
    val nearbyUsdVolume: Double
) {
    val totalNearbyItems: Int get() = nearbyTxCount + nearbyFilingCount
}

data class NewsArticleRecord(
    val id: String,
    val title: String,
    val sourceName: String,
    val publishedAtMs: Long,
    val publishedLabel: String,
    val articleUrl: String,
    val topicLabel: String,
    val linkedTicker: String? = null,
    val linkedWalletAddress: String? = null
)

data class NewsCorrelationSummary(
    val article: NewsArticleRecord,
    val nearbyTxCount: Int,
    val nearbyFilingCount: Int,
    val nearbyUsdVolume: Double
) {
    val totalNearbyItems: Int get() = nearbyTxCount + nearbyFilingCount
}

object Formatters {
    private val usdCompact = NumberFormat.getCurrencyInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }
    private val usdExact = NumberFormat.getCurrencyInstance(Locale.US).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 2
    }
    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.US)
        .withZone(ZoneId.systemDefault())
    private val fullDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy • HH:mm:ss z", Locale.US)
        .withZone(ZoneId.systemDefault())

    fun formatUsdCompact(value: Double): String {
        val absVal = abs(value)
        val sign = if (value < 0) "-" else ""
        return when {
            absVal >= 1_000_000_000 -> String.format(Locale.US, "%s$%.2fB", sign, absVal / 1_000_000_000.0)
            absVal >= 1_000_000 -> String.format(Locale.US, "%s$%.2fM", sign, absVal / 1_000_000.0)
            absVal >= 10_000 -> String.format(Locale.US, "%s$%.1fK", sign, absVal / 1_000.0)
            absVal >= 1.0 -> usdCompact.format(value)
            absVal > 0.0 -> usdExact.format(value)
            else -> "$0"
        }
    }

    fun formatUsdExact(value: Double): String = usdExact.format(value)

    fun formatCryptoAmount(amount: Double, symbol: String): String {
        return when {
            amount >= 1_000_000 -> String.format(Locale.US, "%.2fM %s", amount / 1_000_000.0, symbol)
            amount >= 1_000 -> String.format(Locale.US, "%,.1f %s", amount, symbol)
            amount >= 1.0 -> String.format(Locale.US, "%,.3f %s", amount, symbol)
            amount >= 0.0001 -> String.format(Locale.US, "%.5f %s", amount, symbol)
            amount > 0.0 -> String.format(Locale.US, "<0.0001 %s", symbol)
            else -> "0 $symbol"
        }
    }

    fun shortenAddress(address: String): String {
        if (address.length <= 12) return address
        return "${address.take(6)}…${address.takeLast(4)}"
    }

    fun formatRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        if (timestampMs <= 0L) return "Never"
        val diffSec = ((nowMs - timestampMs) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 10 -> "Just now"
            diffSec < 60 -> "${diffSec}s ago"
            diffSec < 3600 -> "${diffSec / 60}m ago"
            diffSec < 86_400 -> "${diffSec / 3600}h ago"
            diffSec < 604_800 -> "${diffSec / 86_400}d ago"
            else -> try {
                shortDateFormatter.format(Instant.ofEpochMilli(timestampMs))
            } catch (_: Exception) {
                "${diffSec / 86_400}d ago"
            }
        }
    }

    fun formatFullTimestamp(timestampMs: Long): String {
        if (timestampMs <= 0L) return "Unavailable"
        return try {
            fullDateFormatter.format(Instant.ofEpochMilli(timestampMs))
        } catch (_: Exception) {
            "Unavailable"
        }
    }

    fun isValidEthAddress(address: String): Boolean {
        val trimmed = address.trim()
        return trimmed.matches(Regex("^0x[a-fA-F0-9]{40}$"))
    }
}
