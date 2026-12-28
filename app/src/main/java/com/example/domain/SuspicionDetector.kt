package com.example.domain

import kotlin.math.abs

/**
 * Deterministic on-chain risk scoring engine.
 * Explicitly identifies outgoing transfers, DEX token swaps (Uniswap, 1inch, CowSwap, etc.),
 * approval spikes, rapid bursts, and high-value moves against user-configured thresholds.
 */
object SuspicionDetector {

    private val swapKeywords = listOf(
        "swap", "exactinput", "exactoutput", "uniswap", "1inch", "cowswap",
        "sushiswap", "paraswap", "fillorder", "settle", "unoswap", "clipper"
    )

    private val elevatedMethods = setOf(
        "approve",
        "setapprovalforall",
        "increaseallowance",
        "permit",
        "transferfrom",
        "execute",
        "executetxn",
        "exectransaction",
        "multicall",
        "batchtransfer",
        "withdraw"
    )

    private val stableSymbols = setOf("USDC", "USDT", "DAI", "USDS", "USD1", "PYUSD", "FDUSD")

    data class RiskAssessment(
        val score: Int,
        val level: RiskLevel,
        val reasons: List<String>,
        val isSwapDetected: Boolean = false
    )

    fun isLikelySwap(tx: TrackedTransaction): Boolean {
        val methodLower = tx.methodName?.trim()?.lowercase().orEmpty()
        val toLabelLower = tx.toLabel?.trim()?.lowercase().orEmpty()
        return swapKeywords.any { methodLower.contains(it) || toLabelLower.contains(it) }
    }

    fun evaluate(
        tx: TrackedTransaction,
        siblingTimestampsMs: List<Long>,
        rules: AlertRuleConfig
    ): RiskAssessment {
        var score = 0
        val reasons = mutableListOf<String>()

        val threshold = rules.highValueThresholdUsd.coerceAtLeast(1_000.0)
        val swapDetected = isLikelySwap(tx)

        // 1. Value threshold analysis
        when {
            tx.usdValue >= threshold * 4 -> {
                score += 48
                reasons += "Very large move: ${Formatters.formatUsdCompact(tx.usdValue)} (over 4× your alert limit)"
            }
            tx.usdValue >= threshold -> {
                score += 36
                reasons += "Bigger than your ${Formatters.formatUsdCompact(threshold)} alert limit (${Formatters.formatUsdCompact(tx.usdValue)})"
            }
            tx.usdValue >= threshold * 0.4 -> {
                score += 18
                reasons += "Sizable transfer: ${Formatters.formatUsdCompact(tx.usdValue)}"
            }
        }

        // 2. DEX Swap detection
        if (swapDetected) {
            score += if (tx.usdValue >= threshold) 34 else 22
            val venue = tx.toLabel?.takeIf { it.isNotBlank() } ?: "a crypto exchange app"
            reasons += "Swapped one coin for another using $venue"
        }

        // 3. Outgoing movement / stablecoin exit
        if (rules.alertOnLargeOutflow && tx.direction.equals("OUT", ignoreCase = true)) {
            if (tx.usdValue >= threshold) {
                score += 24
                val stableTag = if (tx.assetSymbol.uppercase() in stableSymbols) " cash-style coin (${tx.assetSymbol})" else ""
                reasons += "Large$stableTag sent out over your ${Formatters.formatUsdCompact(threshold)} limit"
            } else if (tx.usdValue >= threshold * 0.25 && tx.assetSymbol.uppercase() in stableSymbols) {
                score += 14
                reasons += "Notable amount of cash-style coin (${tx.assetSymbol}) sent out"
            }
        }

        // 4. Elevated smart contract / approval methods
        val methodLower = tx.methodName?.trim()?.lowercase().orEmpty()
        if (rules.alertOnContractApproval && methodLower.isNotEmpty() && !swapDetected) {
            when {
                methodLower.contains("approve") || methodLower.contains("permit") -> {
                    score += 30
                    reasons += "Gave an app permission to spend coins from this wallet"
                }
                methodLower.contains("exectransaction") || methodLower.contains("multicall") -> {
                    score += 24
                    reasons += "Shared wallet ran a group transaction"
                }
                methodLower in elevatedMethods -> {
                    score += 16
                    reasons += "Ran a special control action on a crypto app"
                }
            }
        }

        // 5. Unlabeled / unverified counterparty
        if (rules.alertOnUnknownCounterparty) {
            val counterpartyKnown = if (tx.direction == "IN") {
                !tx.fromLabel.isNullOrBlank()
            } else {
                !tx.toLabel.isNullOrBlank()
            }

            if (tx.isContractInteraction && !tx.isToVerifiedContract && tx.toAddress.isNotBlank()) {
                score += 22
                reasons += "Interacted with a crypto app whose code isn't publicly verified"
            } else if (!counterpartyKnown && tx.usdValue >= (threshold * 0.2).coerceAtLeast(10_000.0)) {
                score += 15
                reasons += "Large move to or from an unlabeled wallet"
            }
        }

        // 6. Rapid burst activity (>= 3 txns within 15 minutes)
        if (rules.alertOnRapidBurst && tx.timestampMs > 0L) {
            val windowMs = 15L * 60L * 1000L
            val nearbyCount = siblingTimestampsMs.count { abs(it - tx.timestampMs) <= windowMs }
            if (nearbyCount >= 4) {
                score += 22
                reasons += "Quick burst of activity: $nearbyCount transfers in 15 minutes"
            } else if (nearbyCount >= 3) {
                score += 14
                reasons += "Cluster of transfers: $nearbyCount moves in 15 minutes"
            }
        }

        // 7. Elevated gas fee urgency signal (> 80 gwei)
        if (tx.gasPriceGwei >= 80.0) {
            score += 10
            reasons += "Paid a high rush fee to push this transfer through quickly"
        }

        // 8. Reverted high-value attempt
        if (tx.status.equals("error", ignoreCase = true) || tx.status.equals("reverted", ignoreCase = true)) {
            score += 15
            reasons += "This transfer failed and was cancelled automatically"
        }

        val clampedScore = score.coerceIn(0, 100)
        val level = RiskLevel.fromScore(clampedScore)

        if (reasons.isEmpty()) {
            reasons += "Everyday wallet activity — nothing unusual spotted"
        }

        return RiskAssessment(
            score = clampedScore,
            level = level,
            reasons = reasons.distinct(),
            isSwapDetected = swapDetected
        )
    }

    fun shouldTriggerAlert(level: RiskLevel, score: Int, isSwap: Boolean = false): Boolean {
        return level == RiskLevel.CRITICAL || level == RiskLevel.HIGH || score >= 35 || (isSwap && score >= 22)
    }
}
