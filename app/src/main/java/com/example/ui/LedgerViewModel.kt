package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PublicEventsData
import com.example.data.repository.NewsMonitorRepository
import com.example.data.repository.StockMonitorRepository
import com.example.data.repository.WalletMonitorRepository
import com.example.domain.AlertEvent
import com.example.domain.AlertRuleConfig
import com.example.domain.AlertSeverityFilter
import com.example.domain.DisclosureCategory
import com.example.domain.DisclosureRecord
import com.example.domain.EventCategory
import com.example.domain.EventCorrelationSummary
import com.example.domain.NewsArticleRecord
import com.example.domain.NewsCorrelationSummary
import com.example.domain.RiskLevel
import com.example.domain.StockQuote
import com.example.domain.StockTradeFiling
import com.example.domain.TrackedFamilyMember
import com.example.domain.TrackedTransaction
import com.example.domain.WalletSummary
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs
import com.example.service.BlockchainMonitorService
import com.example.service.MonitorStatusHub
import com.example.service.MonitorStreamStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    OVERVIEW("Overview"),
    ALERTS("Alerts"),
    WALLETS("Wallets"),
    DISCLOSURES("Stocks"),
    EVENTS("Events")
}

enum class FilingsSection(val label: String) {
    STOCK_TRADES("Family Stocks & SEC"),
    OGE_FILINGS("OGE 278e Filings")
}

enum class EventsSection(val label: String) {
    TIMELINE("Timeline Events"),
    NEWS("News Cross-Ref")
}

private fun parseIsoDateUtcMs(date: String): Long = runCatching {
    LocalDate.parse(date.trim()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}.getOrDefault(0L)

data class LedgerUiState(
    val selectedTab: AppTab = AppTab.OVERVIEW,
    val selectedFilingsSection: FilingsSection = FilingsSection.STOCK_TRADES,
    val selectedEventsSection: EventsSection = EventsSection.TIMELINE,
    val wallets: List<WalletSummary> = emptyList(),
    val transactions: List<TrackedTransaction> = emptyList(),
    val alerts: List<AlertEvent> = emptyList(),
    val unreadAlertCount: Int = 0,
    val disclosures: List<DisclosureRecord> = emptyList(),
    val stockQuotes: List<StockQuote> = emptyList(),
    val selectedTicker: String = "DJT",
    val selectedStockPerson: TrackedFamilyMember = TrackedFamilyMember.ALL,
    val stockTrades: List<StockTradeFiling> = emptyList(),
    val newsArticles: List<NewsArticleRecord> = emptyList(),
    val monitorStatus: MonitorStreamStatus = MonitorStreamStatus(),
    val rules: AlertRuleConfig = AlertRuleConfig(),
    val alertFilter: AlertSeverityFilter = AlertSeverityFilter.ALL,
    val disclosureFilter: DisclosureCategory = DisclosureCategory.ALL,
    val selectedEventCategory: EventCategory = EventCategory.ALL,
    val selectedWalletFilter: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncAttemptMs: Long = 0L,
    val syncError: String? = null,
    val snackbarMessage: String? = null,
    val showRulesSheet: Boolean = false,
    val showAddWalletDialog: Boolean = false,
    val selectedTransaction: TrackedTransaction? = null,
    val notificationPermissionGranted: Boolean = true
) {
    val activeQuote: StockQuote?
        get() = stockQuotes.firstOrNull { it.symbol == selectedTicker } ?: stockQuotes.firstOrNull()

    val filteredStockTrades: List<StockTradeFiling>
        get() = when (selectedStockPerson) {
            TrackedFamilyMember.ALL -> stockTrades
            TrackedFamilyMember.ERIC_TRUMP -> stockTrades.filter {
                it.personTag == TrackedFamilyMember.ERIC_TRUMP || it.ticker == "DOMH"
            }
            else -> stockTrades.filter { it.personTag == selectedStockPerson }
        }

    val totalTrackedUsd: Double
        get() = wallets.sumOf { it.totalUsdValue }

    val highestRiskAlert: AlertEvent?
        get() = alerts.maxWithOrNull(compareBy<AlertEvent> { it.riskLevel.sortRank }.thenBy { it.riskScore })

    val filteredAlerts: List<AlertEvent>
        get() = alerts.filter { alert ->
            when (alertFilter) {
                AlertSeverityFilter.ALL -> true
                AlertSeverityFilter.CRITICAL -> alert.riskLevel == RiskLevel.CRITICAL
                AlertSeverityFilter.HIGH -> alert.riskLevel == RiskLevel.HIGH || alert.riskLevel == RiskLevel.CRITICAL
                AlertSeverityFilter.ELEVATED -> alert.riskLevel == RiskLevel.ELEVATED
                AlertSeverityFilter.UNREAD -> !alert.isRead
            }
        }

    val filteredDisclosures: List<DisclosureRecord>
        get() = if (disclosureFilter == DisclosureCategory.ALL) {
            disclosures
        } else {
            disclosures.filter { it.category == disclosureFilter }
        }

    val visibleTransactions: List<TrackedTransaction>
        get() = if (selectedWalletFilter == null) {
            transactions
        } else {
            transactions.filter { it.walletAddress.equals(selectedWalletFilter, ignoreCase = true) }
        }

    val filteredEventCorrelations: List<EventCorrelationSummary>
        get() {
            val windowMs = 14L * 86_400_000L
            return PublicEventsData.timelineEvents
                .filter { selectedEventCategory == EventCategory.ALL || it.category == selectedEventCategory }
                .map { evt ->
                    val nearbyTxs = transactions.filter { tx ->
                        val dateClose = tx.timestampMs > 0L && abs(tx.timestampMs - evt.timestampMs) <= windowMs
                        val walletMatchesOrAny = evt.linkedWalletAddress == null ||
                            tx.walletAddress.equals(evt.linkedWalletAddress, ignoreCase = true)
                        dateClose && walletMatchesOrAny
                    }
                    val nearbyFilings = stockTrades.filter { trade ->
                        val tradeMs = parseIsoDateUtcMs(trade.filingDate)
                        val dateClose = tradeMs > 0L && abs(tradeMs - evt.timestampMs) <= windowMs
                        val tickerMatchesOrAny = evt.linkedTicker == null ||
                            trade.ticker.equals(evt.linkedTicker, ignoreCase = true)
                        dateClose && tickerMatchesOrAny
                    }
                    EventCorrelationSummary(
                        event = evt,
                        nearbyTxCount = nearbyTxs.size,
                        nearbyFilingCount = nearbyFilings.size,
                        nearbyUsdVolume = nearbyTxs.sumOf { it.usdValue } + nearbyFilings.sumOf { it.estimatedUsdValue }
                    )
                }
        }

    /** Always picks the most recent pardon/clemency story (falling back to latest event) with ±14-day overlap counts. */
    val featuredStory: EventCorrelationSummary?
        get() {
            val evt = PublicEventsData.timelineEvents.firstOrNull { it.category == EventCategory.PARDONS }
                ?: PublicEventsData.timelineEvents.firstOrNull()
                ?: return null
            val windowMs = 14L * 86_400_000L
            val nearbyTxs = transactions.filter { tx ->
                val dateClose = tx.timestampMs > 0L && abs(tx.timestampMs - evt.timestampMs) <= windowMs
                val walletMatchesOrAny = evt.linkedWalletAddress == null ||
                    tx.walletAddress.equals(evt.linkedWalletAddress, ignoreCase = true)
                dateClose && walletMatchesOrAny
            }
            val nearbyFilings = stockTrades.filter { trade ->
                val tradeMs = parseIsoDateUtcMs(trade.filingDate)
                val dateClose = tradeMs > 0L && abs(tradeMs - evt.timestampMs) <= windowMs
                val tickerMatchesOrAny = evt.linkedTicker == null ||
                    trade.ticker.equals(evt.linkedTicker, ignoreCase = true)
                dateClose && tickerMatchesOrAny
            }
            return EventCorrelationSummary(
                event = evt,
                nearbyTxCount = nearbyTxs.size,
                nearbyFilingCount = nearbyFilings.size,
                nearbyUsdVolume = nearbyTxs.sumOf { it.usdValue } + nearbyFilings.sumOf { it.estimatedUsdValue }
            )
        }

    val newsCorrelations: List<NewsCorrelationSummary>
        get() {
            val windowMs = 14L * 86_400_000L
            return newsArticles.map { article ->
                if (article.publishedAtMs <= 0L) {
                    NewsCorrelationSummary(
                        article = article,
                        nearbyTxCount = 0,
                        nearbyFilingCount = 0,
                        nearbyUsdVolume = 0.0
                    )
                } else {
                    val nearbyTxs = transactions.filter { tx ->
                        val dateClose = tx.timestampMs > 0L && abs(tx.timestampMs - article.publishedAtMs) <= windowMs
                        val walletMatches = article.linkedWalletAddress == null ||
                            tx.walletAddress.equals(article.linkedWalletAddress, ignoreCase = true)
                        dateClose && walletMatches
                    }
                    val nearbyFilings = stockTrades.filter { trade ->
                        val tradeMs = parseIsoDateUtcMs(trade.filingDate)
                        val dateClose = tradeMs > 0L && abs(tradeMs - article.publishedAtMs) <= windowMs
                        val tickerMatches = article.linkedTicker == null ||
                            trade.ticker.equals(article.linkedTicker, ignoreCase = true)
                        dateClose && tickerMatches
                    }
                    NewsCorrelationSummary(
                        article = article,
                        nearbyTxCount = nearbyTxs.size,
                        nearbyFilingCount = nearbyFilings.size,
                        nearbyUsdVolume = nearbyTxs.sumOf { it.usdValue } + nearbyFilings.sumOf { it.estimatedUsdValue }
                    )
                }
            }
        }

    val peakRiskScore: Int
        get() = maxOf(
            transactions.maxOfOrNull { it.riskScore } ?: 0,
            alerts.maxOfOrNull { it.riskScore } ?: 0
        )
}

private data class LocalUiFlags(
    val selectedTab: AppTab = AppTab.OVERVIEW,
    val selectedFilingsSection: FilingsSection = FilingsSection.STOCK_TRADES,
    val selectedEventsSection: EventsSection = EventsSection.TIMELINE,
    val selectedTicker: String = "DJT",
    val selectedStockPerson: TrackedFamilyMember = TrackedFamilyMember.ALL,
    val alertFilter: AlertSeverityFilter = AlertSeverityFilter.ALL,
    val disclosureFilter: DisclosureCategory = DisclosureCategory.ALL,
    val selectedEventCategory: EventCategory = EventCategory.ALL,
    val selectedWalletFilter: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncAttemptMs: Long = 0L,
    val syncError: String? = null,
    val snackbarMessage: String? = null,
    val showRulesSheet: Boolean = false,
    val showAddWalletDialog: Boolean = false,
    val selectedTransaction: TrackedTransaction? = null,
    val notificationPermissionGranted: Boolean = true
)

class LedgerViewModel(
    private val repository: WalletMonitorRepository,
    private val stockRepository: StockMonitorRepository,
    private val newsRepository: NewsMonitorRepository,
    initialOpenAlerts: Boolean = false
) : ViewModel() {

    private val localFlags = MutableStateFlow(
        LocalUiFlags(
            selectedTab = if (initialOpenAlerts) AppTab.ALERTS else AppTab.OVERVIEW,
            notificationPermissionGranted = repository.hasNotificationPermission()
        )
    )

    private var pollingJob: Job? = null

    val uiState: StateFlow<LedgerUiState> = combine(
        repository.wallets,
        repository.transactions,
        repository.alerts,
        repository.unreadAlertCount,
        repository.disclosures,
        repository.rules,
        stockRepository.stockQuotes,
        stockRepository.stockTrades,
        MonitorStatusHub.status,
        newsRepository.articles,
        localFlags
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val wallets = arr[0] as List<WalletSummary>
        @Suppress("UNCHECKED_CAST")
        val transactions = arr[1] as List<TrackedTransaction>
        @Suppress("UNCHECKED_CAST")
        val alerts = arr[2] as List<AlertEvent>
        val unread = arr[3] as Int
        @Suppress("UNCHECKED_CAST")
        val disclosures = arr[4] as List<DisclosureRecord>
        val rules = arr[5] as AlertRuleConfig
        @Suppress("UNCHECKED_CAST")
        val quotes = arr[6] as List<StockQuote>
        @Suppress("UNCHECKED_CAST")
        val trades = arr[7] as List<StockTradeFiling>
        val streamStatus = arr[8] as MonitorStreamStatus
        @Suppress("UNCHECKED_CAST")
        val newsArticles = arr[9] as List<NewsArticleRecord>
        val flags = arr[10] as LocalUiFlags

        LedgerUiState(
            selectedTab = flags.selectedTab,
            selectedFilingsSection = flags.selectedFilingsSection,
            selectedEventsSection = flags.selectedEventsSection,
            wallets = wallets,
            transactions = transactions,
            alerts = alerts,
            unreadAlertCount = unread,
            disclosures = disclosures,
            stockQuotes = quotes,
            selectedTicker = flags.selectedTicker,
            selectedStockPerson = flags.selectedStockPerson,
            stockTrades = trades,
            newsArticles = newsArticles,
            monitorStatus = streamStatus,
            rules = rules,
            alertFilter = flags.alertFilter,
            disclosureFilter = flags.disclosureFilter,
            selectedEventCategory = flags.selectedEventCategory,
            selectedWalletFilter = flags.selectedWalletFilter,
            isSyncing = flags.isSyncing,
            lastSyncAttemptMs = flags.lastSyncAttemptMs,
            syncError = flags.syncError,
            snackbarMessage = flags.snackbarMessage,
            showRulesSheet = flags.showRulesSheet,
            showAddWalletDialog = flags.showAddWalletDialog,
            selectedTransaction = flags.selectedTransaction,
            notificationPermissionGranted = flags.notificationPermissionGranted
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LedgerUiState(
            selectedTab = if (initialOpenAlerts) AppTab.ALERTS else AppTab.OVERVIEW,
            notificationPermissionGranted = repository.hasNotificationPermission()
        )
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            refreshAll(notifyOnNew = true)
            startLivePollingObserver()
        }
    }

    private fun startLivePollingObserver() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            repository.rules.collectLatest { rule ->
                if (rule.pollingIntervalSeconds <= 0L) return@collectLatest
                while (isActive) {
                    delay(rule.pollingIntervalSeconds * 1000L)
                    if (!localFlags.value.isSyncing) {
                        refreshAll(notifyOnNew = true, silent = true)
                    }
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        localFlags.update { it.copy(selectedTab = tab) }
    }

    fun selectFilingsSection(section: FilingsSection) {
        localFlags.update { it.copy(selectedFilingsSection = section) }
    }

    fun selectEventsSection(section: EventsSection) {
        localFlags.update { it.copy(selectedEventsSection = section) }
    }

    fun selectTicker(symbol: String) {
        localFlags.update { it.copy(selectedTicker = symbol) }
    }

    fun selectStockPerson(person: TrackedFamilyMember) {
        localFlags.update {
            val suggestedTicker = when (person) {
                TrackedFamilyMember.PRESIDENT -> "DJT"
                TrackedFamilyMember.DON_JR -> "PSQH"
                TrackedFamilyMember.ERIC_TRUMP -> "ABTC"
                TrackedFamilyMember.JARED_KUSHNER -> "QXO"
                TrackedFamilyMember.ALL -> it.selectedTicker
            }
            it.copy(selectedStockPerson = person, selectedTicker = suggestedTicker)
        }
    }

    fun openStocksTab(ticker: String? = null) {
        localFlags.update {
            it.copy(
                selectedTab = AppTab.DISCLOSURES,
                selectedFilingsSection = FilingsSection.STOCK_TRADES,
                selectedTicker = ticker ?: it.selectedTicker
            )
        }
    }

    fun openEventsTab(category: EventCategory? = null) {
        localFlags.update {
            it.copy(
                selectedTab = AppTab.EVENTS,
                selectedEventsSection = EventsSection.TIMELINE,
                selectedEventCategory = category ?: EventCategory.ALL
            )
        }
    }

    fun toggleLiveMonitorService(context: Context) {
        val running = MonitorStatusHub.status.value.isServiceRunning
        if (running) {
            BlockchainMonitorService.stop(context)
            localFlags.update { it.copy(snackbarMessage = "Real-time WebSocket monitor stopped") }
        } else {
            BlockchainMonitorService.start(context)
            localFlags.update { it.copy(snackbarMessage = "Starting live Ethereum WebSocket monitor…") }
        }
    }

    fun refreshAll(notifyOnNew: Boolean = true, silent: Boolean = false) {
        if (localFlags.value.isSyncing) return
        viewModelScope.launch {
            localFlags.update { it.copy(isSyncing = true, syncError = null) }
            val walletReport = repository.syncAllWallets(notifyOnNew = notifyOnNew)
            val stockReport = stockRepository.syncStockAndFilings(notifyOnNew = notifyOnNew)
            val newsCount = runCatching { newsRepository.syncNews() }.getOrDefault(0)
            val totalNewAlerts = walletReport.newAlertsCount + stockReport.newAlertsCount

            localFlags.update { current ->
                val message = when {
                    !silent && totalNewAlerts > 0 ->
                        "$totalNewAlerts new crypto/stock alert${if (totalNewAlerts > 1) "s" else ""} flagged"
                    !silent && (walletReport.syncedWallets > 0 || newsCount > 0) ->
                        buildString {
                            append("Synced ${walletReport.syncedWallets} wallets, ${stockReport.quoteLoadedCount} stocks & ${stockReport.tradesCount} SEC filings")
                            if (newsCount > 0) append(" • $newsCount news items")
                        }
                    !silent && walletReport.errorMessage != null -> walletReport.errorMessage
                    else -> current.snackbarMessage
                }
                current.copy(
                    isSyncing = false,
                    lastSyncAttemptMs = System.currentTimeMillis(),
                    syncError = walletReport.errorMessage,
                    snackbarMessage = message
                )
            }
        }
    }

    fun syncSingleWallet(address: String) {
        viewModelScope.launch {
            localFlags.update { it.copy(isSyncing = true) }
            val result = repository.syncWalletByAddress(address)
            localFlags.update {
                it.copy(
                    isSyncing = false,
                    lastSyncAttemptMs = System.currentTimeMillis(),
                    snackbarMessage = if (result.isSuccess) {
                        val added = result.getOrDefault(0)
                        if (added > 0) "Wallet synced • $added new alert(s)" else "Wallet synced live"
                    } else {
                        result.exceptionOrNull()?.message ?: "Could not sync wallet"
                    }
                )
            }
        }
    }

    fun setAlertFilter(filter: AlertSeverityFilter) {
        localFlags.update { it.copy(alertFilter = filter) }
    }

    fun setDisclosureFilter(filter: DisclosureCategory) {
        localFlags.update { it.copy(disclosureFilter = filter) }
    }

    fun setEventCategory(category: EventCategory) {
        localFlags.update { it.copy(selectedEventCategory = category) }
    }

    fun setWalletFilter(address: String?) {
        localFlags.update { it.copy(selectedWalletFilter = address) }
    }

    fun inspectAlert(alert: AlertEvent) {
        viewModelScope.launch { repository.markAlertRead(alert.id) }
        val matchingTx = uiState.value.transactions.firstOrNull { it.txHash == alert.txHash }
        val fallbackTx = matchingTx ?: TrackedTransaction(
            txHash = alert.txHash,
            walletAddress = alert.walletAddress,
            walletLabel = alert.walletLabel,
            direction = alert.direction,
            assetSymbol = alert.assetSymbol,
            amountFormatted = alert.amountFormatted,
            usdValue = alert.usdValue,
            fromAddress = alert.walletAddress,
            fromLabel = alert.walletLabel,
            toAddress = "",
            toLabel = null,
            methodName = null,
            isContractInteraction = false,
            isToVerifiedContract = true,
            isTokenTransfer = alert.assetSymbol != "ETH" && alert.txHash.startsWith("0x"),
            gasFeeEth = 0.0,
            gasPriceGwei = 0.0,
            blockNumber = 0L,
            timestampMs = alert.timestampMs,
            status = "ok",
            riskScore = alert.riskScore,
            riskLevel = alert.riskLevel,
            riskReasons = alert.reasons
        )
        localFlags.update { it.copy(selectedTransaction = fallbackTx) }
    }

    fun inspectTransaction(tx: TrackedTransaction) {
        localFlags.update { it.copy(selectedTransaction = tx) }
    }

    fun dismissTransactionSheet() {
        localFlags.update { it.copy(selectedTransaction = null) }
    }

    fun markAllAlertsRead() {
        viewModelScope.launch {
            repository.markAllAlertsRead()
            localFlags.update { it.copy(snackbarMessage = "All alerts marked as reviewed") }
        }
    }

    fun dismissAlert(id: String) {
        viewModelScope.launch {
            repository.dismissAlert(id)
            localFlags.update { it.copy(snackbarMessage = "Alert archived") }
        }
    }

    fun openRulesSheet() {
        localFlags.update {
            it.copy(
                showRulesSheet = true,
                notificationPermissionGranted = repository.hasNotificationPermission()
            )
        }
    }

    fun closeRulesSheet() {
        localFlags.update { it.copy(showRulesSheet = false) }
    }

    fun updateRules(config: AlertRuleConfig) {
        viewModelScope.launch { repository.updateRules(config) }
    }

    fun openAddWalletDialog() {
        localFlags.update { it.copy(showAddWalletDialog = true) }
    }

    fun closeAddWalletDialog() {
        localFlags.update { it.copy(showAddWalletDialog = false) }
    }

    fun addCustomWallet(context: Context, address: String, label: String, note: String) {
        viewModelScope.launch {
            val result = repository.addCustomWallet(address, label, note)
            if (result.isSuccess) {
                BlockchainMonitorService.refreshSubscriptions(context)
            }
            localFlags.update {
                if (result.isSuccess) {
                    it.copy(
                        showAddWalletDialog = false,
                        snackbarMessage = "Public wallet added & subscribed live"
                    )
                } else {
                    it.copy(snackbarMessage = result.exceptionOrNull()?.message ?: "Invalid address")
                }
            }
        }
    }

    fun removeCustomWallet(context: Context, address: String) {
        viewModelScope.launch {
            repository.removeCustomWallet(address)
            BlockchainMonitorService.refreshSubscriptions(context)
            localFlags.update {
                it.copy(
                    selectedWalletFilter = if (it.selectedWalletFilter == address) null else it.selectedWalletFilter,
                    snackbarMessage = "Removed from watchlist"
                )
            }
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        localFlags.update {
            it.copy(
                notificationPermissionGranted = granted,
                snackbarMessage = if (granted) {
                    "Real-time alert notifications enabled"
                } else {
                    "Notifications denied — alerts still appear inside the app"
                }
            )
        }
    }

    fun sendTestAlert() {
        val posted = repository.sendTestNotification()
        localFlags.update {
            it.copy(
                notificationPermissionGranted = repository.hasNotificationPermission(),
                snackbarMessage = if (posted) {
                    "Test notification sent"
                } else {
                    "Enable notification permission to receive system alerts"
                }
            )
        }
    }

    fun jumpToWalletTransactions(address: String) {
        localFlags.update {
            it.copy(
                selectedTab = AppTab.WALLETS,
                selectedWalletFilter = address.lowercase()
            )
        }
    }

    fun clearSnackbar() {
        localFlags.update { it.copy(snackbarMessage = null) }
    }

    class Factory(
        private val repository: WalletMonitorRepository,
        private val stockRepository: StockMonitorRepository,
        private val newsRepository: NewsMonitorRepository,
        private val initialOpenAlerts: Boolean = false
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LedgerViewModel(repository, stockRepository, newsRepository, initialOpenAlerts) as T
        }
    }
}
