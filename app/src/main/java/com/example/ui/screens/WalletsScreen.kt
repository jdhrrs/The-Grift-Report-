package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.Formatters
import com.example.domain.TrackedTransaction
import com.example.domain.WalletSummary
import com.example.ui.LedgerUiState
import com.example.ui.components.AddressCopyChip
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.CivicSapphire
import com.example.ui.theme.CivicSapphireBright
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.RiskCleared
import com.example.ui.theme.RiskCritical

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalletsScreen(
    state: LedgerUiState,
    onAddWalletClick: () -> Unit,
    onSyncWallet: (String) -> Unit,
    onRemoveWallet: (String) -> Unit,
    onFilterWallet: (String?) -> Unit,
    onInspectTransaction: (TrackedTransaction) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tracked Crypto Wallets",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Public crypto accounts updated live (read-only)",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                FilledTonalButton(
                    onClick = onAddWalletClick,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("add_wallet_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Track wallet",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Track")
                }
            }
        }

        items(state.wallets, key = { it.address }) { wallet ->
            val isSelected = state.selectedWalletFilter.equals(wallet.address, ignoreCase = true)
            WalletDetailCard(
                wallet = wallet,
                isSelected = isSelected,
                onSelect = { onFilterWallet(if (isSelected) null else wallet.address) },
                onSync = { onSyncWallet(wallet.address) },
                onRemove = { onRemoveWallet(wallet.address) },
                onOpenExplorer = {
                    openExternalUrl(context, "https://eth.blockscout.com/address/${wallet.address}")
                }
            )
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, OutlineSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Family wallet scope: Donald Jr., Eric, Barron, and Jared Kushner have not publicly published personal 0x addresses. Shared WLFI multisig flows are monitored above; tap Track to add any newly attributed public address.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (state.selectedWalletFilter != null) {
                        "Transfers for This Wallet"
                    } else {
                        "Recent Transfers"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (state.selectedWalletFilter != null) {
                    TextButton(
                        onClick = { onFilterWallet(null) },
                        modifier = Modifier.testTag("clear_wallet_filter_button")
                    ) {
                        Text("Show All")
                    }
                }
            }
        }

        if (state.visibleTransactions.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, OutlineSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (state.isSyncing) "Syncing live transactions…" else "No cached transfers for this selection yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(state.visibleTransactions.take(40), key = { "${it.txHash}_${it.walletAddress}" }) { tx ->
                TransactionRowCard(
                    tx = tx,
                    onClick = { onInspectTransaction(tx) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletDetailCard(
    wallet: WalletSummary,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onSync: () -> Unit,
    onRemove: () -> Unit,
    onOpenExplorer: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onSelect)
            .testTag("wallet_card_${wallet.address.take(8)}"),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) CivicSapphire else OutlineSubtle
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (wallet.isBuiltIn) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = "Publicly attributed",
                                tint = CivicSapphireBright,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = wallet.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (wallet.isBuiltIn) CivicSapphireBright else RiskCleared
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = wallet.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = wallet.attributionSource,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (wallet.lastSyncedAtMs > 0L) Formatters.formatUsdCompact(wallet.totalUsdValue) else "—",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (wallet.lastSyncedAtMs > 0L) {
                            Formatters.formatCryptoAmount(wallet.ethBalance, "ETH")
                        } else {
                            "Pending sync"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                }
            }

            if (wallet.lastError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Sync note: ${wallet.lastError}",
                    style = MaterialTheme.typography.bodySmall,
                    color = RiskCritical
                )
            }

            if (wallet.topTokens.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    wallet.topTokens.take(4).forEach { token ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, OutlineSubtle)
                        ) {
                            Text(
                                text = "${token.symbol} ${if (token.usdValue >= 1.0) Formatters.formatUsdCompact(token.usdValue) else ""}".trim(),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AddressCopyChip(address = wallet.address)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onSync) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refresh wallet",
                            tint = InkSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onOpenExplorer) {
                        Icon(
                            imageVector = Icons.Outlined.OpenInNew,
                            contentDescription = "Open in Blockscout",
                            tint = InkSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    if (!wallet.isBuiltIn) {
                        IconButton(onClick = onRemove) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove wallet",
                                tint = RiskCritical,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddWalletDialog(
    onDismiss: () -> Unit,
    onAdd: (address: String, label: String, note: String) -> Unit
) {
    var address by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val isValid = Formatters.isValidEthAddress(address)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Track Public Address",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Add any public Ethereum address (0x...) to monitor balances, token transfers, and suspicious activity alerts live.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Ethereum Address (0x...)") },
                    singleLine = true,
                    isError = address.isNotBlank() && !isValid,
                    modifier = Modifier.fillMaxWidth().testTag("add_wallet_address_input")
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label (e.g., Affiliated Treasury)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_wallet_label_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Attribution / Source Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(address, label, note) },
                enabled = isValid,
                modifier = Modifier.testTag("confirm_add_wallet_button")
            ) {
                Text("Add & Scan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
