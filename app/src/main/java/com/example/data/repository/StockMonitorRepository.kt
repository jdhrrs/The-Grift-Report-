package com.example.data.repository

import com.example.alerts.AlertNotificationHelper
import com.example.data.local.AlertDao
import com.example.data.local.AlertEventEntity
import com.example.data.local.AlertRuleDao
import com.example.data.local.StockDao
import com.example.data.local.StockQuoteEntity
import com.example.data.local.StockTradeEntity
import com.example.data.remote.Form4XmlParser
import com.example.data.remote.MarketApi
import com.example.data.remote.SecEdgarApi
import com.example.domain.AlertEvent
import com.example.domain.AlertRuleConfig
import com.example.domain.Formatters
import com.example.domain.RiskLevel
import com.example.domain.StockQuote
import com.example.domain.StockTradeFiling
import com.example.domain.TrackedFamilyMember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

data class StockSyncReport(
    val quoteLoadedCount: Int,
    val tradesCount: Int,
    val newAlertsCount: Int,
    val errorMessage: String? = null
)

data class TrackedEquityTarget(
    val ticker: String,
    val companyName: String,
    val cik: String,
    val personTag: TrackedFamilyMember,
    val personLabel: String,
    val fetchQuote: Boolean = true,
    val maxPerIssuer: Int = 8,
    val maxForm4Xml: Int = 3
)

class StockMonitorRepository(
    private val marketApi: MarketApi,
    private val secEdgarApi: SecEdgarApi,
    private val httpClient: OkHttpClient,
    private val stockDao: StockDao,
    private val alertDao: AlertDao,
    private val alertRuleDao: AlertRuleDao,
    private val notificationHelper: AlertNotificationHelper
) {
    companion object {
        val TRACKED_TARGETS: List<TrackedEquityTarget> = listOf(
            TrackedEquityTarget(
                ticker = "DJT",
                companyName = "Trump Media & Technology Group",
                cik = "0001849635",
                personTag = TrackedFamilyMember.PRESIDENT,
                personLabel = "Donald Trump"
            ),
            TrackedEquityTarget(
                ticker = "PSQH",
                companyName = "PublicSquare (PSQ Holdings)",
                cik = "0001847064",
                personTag = TrackedFamilyMember.DON_JR,
                personLabel = "Donald Trump Jr."
            ),
            TrackedEquityTarget(
                ticker = "DOMH",
                companyName = "Dominari Holdings Inc.",
                cik = "0000012239",
                personTag = TrackedFamilyMember.DON_JR,
                personLabel = "Don Jr. & Eric Trump"
            ),
            TrackedEquityTarget(
                ticker = "ABTC",
                companyName = "American Bitcoin Corp.",
                cik = "0001755953",
                personTag = TrackedFamilyMember.ERIC_TRUMP,
                personLabel = "Eric Trump"
            ),
            TrackedEquityTarget(
                ticker = "QXO",
                companyName = "QXO, Inc. (Affinity Stake)",
                cik = "0001236275",
                personTag = TrackedFamilyMember.JARED_KUSHNER,
                personLabel = "Jared Kushner / Affinity"
            ),
            TrackedEquityTarget(
                ticker = "AFFINITY",
                companyName = "Affinity Partners GP LP",
                cik = "0002059583",
                personTag = TrackedFamilyMember.JARED_KUSHNER,
                personLabel = "Jared Kushner / Affinity",
                fetchQuote = false,
                maxPerIssuer = 10,
                maxForm4Xml = 0
            )
        )

        private val TRACKED_FORM_TYPES = setOf(
            "4", "4/A", "144", "SC 13D", "SC 13D/A", "SC 13G", "SC 13G/A",
            "13F-HR", "13F-HR/A", "8-K"
        )
    }

    val stockQuotes: Flow<List<StockQuote>> = stockDao.observeAllQuotes().map { list ->
        list.map { it.toDomain() }
    }

    val stockTrades: Flow<List<StockTradeFiling>> = stockDao.observeTrades().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun syncStockAndFilings(notifyOnNew: Boolean = true): StockSyncReport = withContext(Dispatchers.IO) {
        var quotesLoaded = 0
        val latestPrices = mutableMapOf<String, Double>()
        var errorMsg: String? = null

        val rules = alertRuleDao.getRulesOnce()?.let {
            AlertRuleConfig(
                highValueThresholdUsd = it.highValueThresholdUsd,
                notificationsEnabled = it.notificationsEnabled
            )
        } ?: AlertRuleConfig()
        val existingAlertIds = alertDao.getExistingAlertIds().toMutableSet()
        val existingTradeIds = stockDao.getAllTradeIds().toSet()

        var totalTrades = 0
        var newAlerts = 0

        // 1. Live quotes for all 5 equity tickers
        for (target in TRACKED_TARGETS.filter { it.fetchQuote }) {
            runCatching {
                val resp = marketApi.getChart(target.ticker)
                val result = resp.chart?.result?.firstOrNull() ?: return@runCatching
                val meta = result.meta ?: return@runCatching
                val price = meta.regularMarketPrice ?: 0.0
                if (price > 0.0) {
                    latestPrices[target.ticker] = price
                    val closes = result.indicators?.quote?.firstOrNull()?.close.orEmpty()
                        .filterNotNull()
                        .filter { it > 0.0 }
                    stockDao.upsertQuote(
                        StockQuoteEntity(
                            symbol = target.ticker,
                            companyName = target.companyName,
                            personTag = target.personTag.name,
                            price = price,
                            previousClose = meta.chartPreviousClose ?: meta.previousClose ?: price,
                            dayHigh = meta.regularMarketDayHigh ?: price,
                            dayLow = meta.regularMarketDayLow ?: price,
                            volume = meta.regularMarketVolume ?: 0L,
                            fiftyTwoWeekHigh = meta.fiftyTwoWeekHigh ?: price,
                            fiftyTwoWeekLow = meta.fiftyTwoWeekLow ?: price,
                            closeHistoryCsv = closes.joinToString(",") { it.toString() },
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                    quotesLoaded++
                }
            }.onFailure {
                if (errorMsg == null) errorMsg = it.message
            }
        }

        // 2. Real SEC EDGAR filings for every family member & Affinity Partners
        val allEntities = mutableListOf<StockTradeEntity>()
        for (target in TRACKED_TARGETS) {
            runCatching {
                val submissions = secEdgarApi.getSubmissions(target.cik)
                val recent = submissions.filings?.recent ?: return@runCatching
                val forms = recent.form.orEmpty()
                val accessions = recent.accessionNumber.orEmpty()
                val filingDates = recent.filingDate.orEmpty()
                val primaryDocs = recent.primaryDocument.orEmpty()
                val descriptions = recent.primaryDocDescription.orEmpty()
                val cikNoZeros = target.cik.trimStart('0')
                val fallbackPrice = latestPrices[target.ticker] ?: 0.0

                var addedForIssuer = 0
                var xmlFetched = 0

                for (i in forms.indices) {
                    if (addedForIssuer >= target.maxPerIssuer) break
                    val formType = forms.getOrNull(i)?.trim().orEmpty()
                    if (formType !in TRACKED_FORM_TYPES) continue

                    val accession = accessions.getOrNull(i).orEmpty()
                    if (accession.isBlank()) continue
                    val cleanAcc = accession.replace("-", "")
                    val filingDate = filingDates.getOrNull(i).orEmpty()
                    val rawDocStripped = primaryDocs.getOrNull(i).orEmpty().substringAfterLast("/")
                    val filingIndexUrl = "https://www.sec.gov/Archives/edgar/data/$cikNoZeros/$cleanAcc/$accession-index.html"

                    if ((formType == "4" || formType == "4/A") &&
                        rawDocStripped.endsWith(".xml", true) &&
                        xmlFetched < target.maxForm4Xml
                    ) {
                        xmlFetched++
                        val xmlUrl = "https://www.sec.gov/Archives/edgar/data/$cikNoZeros/$cleanAcc/$rawDocStripped"
                        val xmlTrades = Form4XmlParser.fetchAndParse(httpClient, xmlUrl)
                        if (xmlTrades.isNotEmpty()) {
                            xmlTrades.forEachIndexed { idx, trade ->
                                val effectivePrice = if (trade.pricePerShare > 0.0) trade.pricePerShare else fallbackPrice
                                val estUsd = trade.shares * effectivePrice
                                val isDisposition = trade.acquiredOrDisposed == "D" || trade.transactionCode == "S"
                                val action = when (trade.transactionCode) {
                                    "S" -> "Sale"
                                    "P" -> "Purchase"
                                    "G" -> "Gift / Transfer"
                                    "M" -> "Option Exercise"
                                    "F" -> "Tax Withholding"
                                    "A" -> "Grant / Award"
                                    else -> if (isDisposition) "Disposition" else "Acquisition"
                                }
                                val notable = (trade.transactionCode == "S" || isDisposition) && estUsd >= rules.highValueThresholdUsd
                                allEntities += StockTradeEntity(
                                    id = "${target.ticker}_${accession}_$idx",
                                    ticker = target.ticker,
                                    personTag = target.personTag.name,
                                    personLabel = target.personLabel,
                                    accessionNumber = accession,
                                    formType = formType,
                                    filingDate = trade.transactionDate.ifBlank { filingDate },
                                    ownerName = trade.ownerName,
                                    ownerRole = trade.ownerRole,
                                    actionLabel = action,
                                    transactionCode = trade.transactionCode.ifBlank { trade.acquiredOrDisposed },
                                    securityTitle = "${target.ticker} • ${trade.securityTitle}",
                                    shares = trade.shares,
                                    pricePerShare = trade.pricePerShare,
                                    estimatedUsdValue = estUsd,
                                    isDisposition = isDisposition,
                                    isNotableAlert = notable,
                                    filingUrl = filingIndexUrl
                                )
                            }
                            addedForIssuer++
                            continue
                        }
                    }

                    val action = when {
                        formType == "144" -> "Proposed Sale"
                        formType.startsWith("13F") -> "13F Holdings"
                        formType.startsWith("SC 13") -> "Ownership Filing"
                        formType.startsWith("4") -> "Insider Filing"
                        else -> descriptions.getOrNull(i)?.takeIf { it.isNotBlank() } ?: "Material Event"
                    }
                    allEntities += StockTradeEntity(
                        id = "${target.ticker}_${accession}_meta",
                        ticker = target.ticker,
                        personTag = target.personTag.name,
                        personLabel = target.personLabel,
                        accessionNumber = accession,
                        formType = formType,
                        filingDate = filingDate,
                        ownerName = when {
                            target.ticker == "AFFINITY" -> "Affinity Partners GP LP"
                            formType == "144" || formType.startsWith("4") -> "${target.personLabel} / Insider"
                            else -> target.companyName
                        },
                        ownerRole = "SEC Form $formType",
                        actionLabel = action,
                        transactionCode = formType,
                        securityTitle = if (target.ticker == "AFFINITY") "Institutional Equity Portfolio" else "${target.companyName} (${target.ticker})",
                        shares = 0.0,
                        pricePerShare = 0.0,
                        estimatedUsdValue = 0.0,
                        isDisposition = formType == "144",
                        isNotableAlert = formType == "144" || formType.startsWith("13F"),
                        filingUrl = filingIndexUrl
                    )
                    addedForIssuer++
                }
            }.onFailure {
                if (errorMsg == null) errorMsg = it.message
            }
        }

        if (allEntities.isNotEmpty()) {
            stockDao.upsertTrades(allEntities)
            totalTrades = allEntities.size

            for (entity in allEntities) {
                if (!entity.isNotableAlert) continue
                val alertId = "stock_${entity.id}"
                if (alertId in existingAlertIds) continue

                val isNewRecord = entity.id !in existingTradeIds
                val tsMs = parseDateMs(entity.filingDate)
                val friendlyForm = when {
                    entity.formType == "4" || entity.formType == "4/A" -> "insider trade report"
                    entity.formType == "144" -> "planned stock sale notice"
                    entity.formType.startsWith("13F") -> "quarterly holdings list"
                    entity.formType.startsWith("SC 13") -> "major ownership report"
                    else -> "company update"
                }
                val headline = if (entity.shares > 0.0) {
                    "${entity.personLabel}: ${entity.actionLabel} of ${entity.ticker}"
                } else {
                    "${entity.personLabel}: ${entity.ticker} $friendlyForm"
                }
                val usdText = if (entity.estimatedUsdValue >= 1.0) " · Est. ${Formatters.formatUsdCompact(entity.estimatedUsdValue)}" else ""
                val summary = "${entity.ownerName}$usdText"
                val score = when {
                    entity.estimatedUsdValue >= rules.highValueThresholdUsd * 4 -> 86
                    entity.formType == "144" -> 64
                    entity.formType.startsWith("13F") -> 48
                    else -> 60
                }
                val level = RiskLevel.fromScore(score)
                val reasons = listOf(
                    "Official $friendlyForm (Form ${entity.formType}) filed publicly for ${entity.ticker}",
                    if (entity.estimatedUsdValue >= 1.0) {
                        "Worth roughly ${Formatters.formatUsdCompact(entity.estimatedUsdValue)} — crossed your alert limit"
                    } else {
                        "Published on the SEC public record on ${entity.filingDate}"
                    }
                )

                val alertEntity = AlertEventEntity(
                    id = alertId,
                    txHash = entity.filingUrl,
                    walletAddress = entity.ticker,
                    walletLabel = "${entity.personLabel} • SEC",
                    headline = headline,
                    summary = summary,
                    assetSymbol = entity.ticker,
                    amountFormatted = if (entity.shares > 0.0) "${String.format(Locale.US, "%,.0f", entity.shares)} ${entity.ticker}" else "Form ${entity.formType}",
                    usdValue = entity.estimatedUsdValue,
                    direction = if (entity.isDisposition) "OUT" else "IN",
                    riskScore = score,
                    riskLevel = level.name,
                    reasonsSerialized = reasons.joinToString("||"),
                    timestampMs = tsMs,
                    isRead = false,
                    isDismissed = false,
                    wasNotified = false
                )

                val inserted = alertDao.insertIgnoreAlerts(listOf(alertEntity)).firstOrNull() ?: -1L
                if (inserted != -1L) {
                    existingAlertIds.add(alertId)
                    newAlerts++
                    if (notifyOnNew && isNewRecord && rules.notificationsEnabled && newAlerts == 1) {
                        notificationHelper.postSuspiciousTransferAlert(
                            AlertEvent(
                                id = alertEntity.id,
                                txHash = alertEntity.txHash,
                                walletAddress = alertEntity.walletAddress,
                                walletLabel = alertEntity.walletLabel,
                                headline = alertEntity.headline,
                                summary = alertEntity.summary,
                                assetSymbol = alertEntity.assetSymbol,
                                amountFormatted = alertEntity.amountFormatted,
                                usdValue = alertEntity.usdValue,
                                direction = alertEntity.direction,
                                riskScore = score,
                                riskLevel = level,
                                reasons = reasons,
                                timestampMs = tsMs,
                                isRead = false,
                                isDismissed = false
                            )
                        )
                        alertDao.markNotified(alertId)
                    }
                }
            }
        }

        StockSyncReport(
            quoteLoadedCount = quotesLoaded,
            tradesCount = totalTrades,
            newAlertsCount = newAlerts,
            errorMessage = if (quotesLoaded == 0 && totalTrades == 0) errorMsg else null
        )
    }

    private fun parseDateMs(dateStr: String): Long {
        return try {
            LocalDate.parse(dateStr.trim()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    private fun StockQuoteEntity.toDomain() = StockQuote(
        symbol = symbol,
        companyName = companyName,
        personTag = TrackedFamilyMember.entries.firstOrNull { it.name == personTag } ?: TrackedFamilyMember.PRESIDENT,
        price = price,
        previousClose = previousClose,
        dayHigh = dayHigh,
        dayLow = dayLow,
        volume = volume,
        fiftyTwoWeekHigh = fiftyTwoWeekHigh,
        fiftyTwoWeekLow = fiftyTwoWeekLow,
        closeHistory = closeHistoryCsv.split(",").mapNotNull { it.toDoubleOrNull() },
        updatedAtMs = updatedAtMs
    )

    private fun StockTradeEntity.toDomain() = StockTradeFiling(
        id = id,
        ticker = ticker,
        personTag = TrackedFamilyMember.entries.firstOrNull { it.name == personTag } ?: TrackedFamilyMember.PRESIDENT,
        personLabel = personLabel,
        accessionNumber = accessionNumber,
        formType = formType,
        filingDate = filingDate,
        ownerName = ownerName,
        ownerRole = ownerRole,
        actionLabel = actionLabel,
        transactionCode = transactionCode,
        securityTitle = securityTitle,
        shares = shares,
        pricePerShare = pricePerShare,
        estimatedUsdValue = estimatedUsdValue,
        isDisposition = isDisposition,
        isNotableAlert = isNotableAlert,
        filingUrl = filingUrl
    )
}
