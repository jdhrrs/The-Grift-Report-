package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "watched_wallets")
data class WatchedWalletEntity(
    @PrimaryKey val address: String, // lowercase canonical
    val label: String,
    val attributionSource: String,
    val category: String,
    val isBuiltIn: Boolean,
    val ethBalance: Double = 0.0,
    val ethPriceUsd: Double = 0.0,
    val tokenUsdTotal: Double = 0.0,
    val totalUsdValue: Double = 0.0,
    val txCount: Int = 0,
    val isContract: Boolean = false,
    val topTokensSerialized: String = "", // symbol|name|balance|usd|addr;;...
    val lastSyncedAtMs: Long = 0L,
    val lastError: String? = null
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val txHash: String,
    val walletAddress: String,
    val walletLabel: String,
    val direction: String,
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
    val riskLevel: String,
    val riskReasonsSerialized: String // pipe-delimited
)

@Entity(tableName = "alert_events")
data class AlertEventEntity(
    @PrimaryKey val id: String, // txHash + walletAddress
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
    val riskLevel: String,
    val reasonsSerialized: String,
    val timestampMs: Long,
    val isRead: Boolean = false,
    val isDismissed: Boolean = false,
    val wasNotified: Boolean = false
)

@Entity(tableName = "alert_rules")
data class AlertRuleEntity(
    @PrimaryKey val id: Int = 1,
    val highValueThresholdUsd: Double = 250_000.0,
    val alertOnLargeOutflow: Boolean = true,
    val alertOnContractApproval: Boolean = true,
    val alertOnRapidBurst: Boolean = true,
    val alertOnUnknownCounterparty: Boolean = true,
    val pollingIntervalSeconds: Long = 60L,
    val notificationsEnabled: Boolean = true
)

@Entity(tableName = "disclosures")
data class DisclosureEntity(
    @PrimaryKey val id: String,
    val title: String,
    val entityName: String,
    val category: String,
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

@Entity(tableName = "stock_quotes")
data class StockQuoteEntity(
    @PrimaryKey val symbol: String,
    val companyName: String,
    val personTag: String,
    val price: Double,
    val previousClose: Double,
    val dayHigh: Double,
    val dayLow: Double,
    val volume: Long,
    val fiftyTwoWeekHigh: Double,
    val fiftyTwoWeekLow: Double,
    val closeHistoryCsv: String,
    val updatedAtMs: Long
)

@Entity(tableName = "stock_trades")
data class StockTradeEntity(
    @PrimaryKey val id: String,
    val ticker: String,
    val personTag: String,
    val personLabel: String,
    val accessionNumber: String,
    val formType: String,
    val filingDate: String,
    val ownerName: String,
    val ownerRole: String,
    val actionLabel: String,
    val transactionCode: String,
    val securityTitle: String,
    val shares: Double,
    val pricePerShare: Double,
    val estimatedUsdValue: Double,
    val isDisposition: Boolean,
    val isNotableAlert: Boolean,
    val filingUrl: String
)
