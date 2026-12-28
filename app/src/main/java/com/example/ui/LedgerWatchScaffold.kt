package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.screens.AddWalletDialog
import com.example.ui.screens.AlertRulesSheet
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.DisclosuresScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.TransactionDetailSheet
import com.example.ui.screens.WalletsScreen
import com.example.ui.theme.CivicSapphireBright
import com.example.ui.theme.InkMuted
import com.example.ui.theme.RiskCritical

private data class NavEntry(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navEntries = listOf(
    NavEntry(AppTab.OVERVIEW, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    NavEntry(AppTab.ALERTS, Icons.Filled.NotificationsActive, Icons.Outlined.NotificationsActive),
    NavEntry(AppTab.WALLETS, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NavEntry(AppTab.DISCLOSURES, Icons.Filled.ShowChart, Icons.Outlined.ShowChart),
    NavEntry(AppTab.EVENTS, Icons.Filled.Timeline, Icons.Outlined.Timeline)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerWatchScaffold(
    state: LedgerUiState,
    viewModel: LedgerViewModel,
    onRequestNotificationPermission: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Back navigation returns from secondary tabs to Overview
    BackHandler(enabled = state.selectedTab != AppTab.OVERVIEW) {
        viewModel.selectTab(AppTab.OVERVIEW)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Text(
                            text = "The Grift Watch",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.refreshAll(notifyOnNew = true) },
                            enabled = !state.isSyncing,
                            modifier = Modifier.testTag("topbar_sync_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Sync wallets now",
                                tint = if (state.isSyncing) CivicSapphireBright else MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(
                            onClick = { viewModel.openRulesSheet() },
                            modifier = Modifier.testTag("topbar_rules_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Alert settings",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        navEntries.forEach { entry ->
                            val selected = state.selectedTab == entry.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(entry.tab) },
                                icon = {
                                    NavTabIcon(
                                        entry = entry,
                                        selected = selected,
                                        unreadAlertCount = state.unreadAlertCount
                                    )
                                },
                                label = { Text(entry.tab.label) },
                                modifier = Modifier.testTag("nav_${entry.tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navEntries.forEach { entry ->
                            val selected = state.selectedTab == entry.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(entry.tab) },
                                icon = {
                                    NavTabIcon(
                                        entry = entry,
                                        selected = selected,
                                        unreadAlertCount = state.unreadAlertCount
                                    )
                                },
                                label = { Text(entry.tab.label) },
                                modifier = Modifier.testTag("rail_${entry.tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentMod = Modifier.fillMaxHeight().widthIn(max = 840.dp)
                    when (state.selectedTab) {
                        AppTab.OVERVIEW -> OverviewScreen(
                            state = state,
                            onScanNow = { viewModel.refreshAll(notifyOnNew = true) },
                            onToggleMonitorService = { viewModel.toggleLiveMonitorService(context) },
                            onOpenAlerts = { viewModel.selectTab(AppTab.ALERTS) },
                            onOpenWallets = { viewModel.selectTab(AppTab.WALLETS) },
                            onOpenStocks = { ticker -> viewModel.openStocksTab(ticker) },
                            onOpenEvents = { category -> viewModel.openEventsTab(category) },
                            onOpenRules = { viewModel.openRulesSheet() },
                            onInspectAlert = { viewModel.inspectAlert(it) },
                            onInspectTransaction = { viewModel.inspectTransaction(it) },
                            modifier = contentMod
                        )

                        AppTab.ALERTS -> AlertsScreen(
                            state = state,
                            onSelectFilter = { viewModel.setAlertFilter(it) },
                            onInspectAlert = { viewModel.inspectAlert(it) },
                            onDismissAlert = { viewModel.dismissAlert(it) },
                            onMarkAllRead = { viewModel.markAllAlertsRead() },
                            onOpenRules = { viewModel.openRulesSheet() },
                            onRequestPermission = onRequestNotificationPermission,
                            modifier = contentMod
                        )

                        AppTab.WALLETS -> WalletsScreen(
                            state = state,
                            onAddWalletClick = { viewModel.openAddWalletDialog() },
                            onSyncWallet = { viewModel.syncSingleWallet(it) },
                            onRemoveWallet = { viewModel.removeCustomWallet(context, it) },
                            onFilterWallet = { viewModel.setWalletFilter(it) },
                            onInspectTransaction = { viewModel.inspectTransaction(it) },
                            modifier = contentMod
                        )

                        AppTab.DISCLOSURES -> DisclosuresScreen(
                            state = state,
                            onSelectSection = { viewModel.selectFilingsSection(it) },
                            onSelectTicker = { viewModel.selectTicker(it) },
                            onSelectPerson = { viewModel.selectStockPerson(it) },
                            onSelectCategory = { viewModel.setDisclosureFilter(it) },
                            onInspectLinkedWallet = { viewModel.jumpToWalletTransactions(it) },
                            modifier = contentMod
                        )

                        AppTab.EVENTS -> EventsScreen(
                            state = state,
                            onSelectEventsSection = { viewModel.selectEventsSection(it) },
                            onSelectCategory = { viewModel.setEventCategory(it) },
                            onRefreshNews = { viewModel.refreshAll(notifyOnNew = false) },
                            onInspectWallet = { viewModel.jumpToWalletTransactions(it) },
                            onInspectTicker = { viewModel.openStocksTab(it) },
                            modifier = contentMod
                        )
                    }
                }
            }
        }
    }

    if (state.showRulesSheet) {
        AlertRulesSheet(
            rules = state.rules,
            permissionGranted = state.notificationPermissionGranted,
            onUpdateRules = { viewModel.updateRules(it) },
            onRequestPermission = onRequestNotificationPermission,
            onSendTestAlert = { viewModel.sendTestAlert() },
            onDismiss = { viewModel.closeRulesSheet() }
        )
    }

    if (state.showAddWalletDialog) {
        AddWalletDialog(
            onDismiss = { viewModel.closeAddWalletDialog() },
            onAdd = { addr, label, note -> viewModel.addCustomWallet(context, addr, label, note) }
        )
    }

    val inspectingTx = state.selectedTransaction
    if (inspectingTx != null) {
        TransactionDetailSheet(
            tx = inspectingTx,
            onDismiss = { viewModel.dismissTransactionSheet() }
        )
    }
}

@Composable
private fun NavTabIcon(
    entry: NavEntry,
    selected: Boolean,
    unreadAlertCount: Int
) {
    val icon = if (selected) entry.selectedIcon else entry.unselectedIcon
    val tint = if (selected) CivicSapphireBright else InkMuted
    if (entry.tab == AppTab.ALERTS && unreadAlertCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = RiskCritical) {
                    Text(
                        text = if (unreadAlertCount > 99) "99+" else unreadAlertCount.toString(),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = entry.tab.label,
                tint = tint
            )
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = entry.tab.label,
            tint = tint
        )
    }
}
