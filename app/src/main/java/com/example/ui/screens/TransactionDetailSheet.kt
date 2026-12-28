package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.Formatters
import com.example.domain.TrackedTransaction
import com.example.ui.components.RiskBadge
import com.example.ui.components.accentColor
import com.example.ui.components.copyToClipboard
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineSubtle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    tx: TrackedTransaction,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val baseTxHash = tx.txHash.substringBefore("_")
    val accent = tx.riskLevel.accentColor()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RiskBadge(level = tx.riskLevel, score = tx.riskScore)
                Text(
                    text = when (tx.direction) {
                        "OUT" -> "Money Out"
                        "IN" -> "Money In"
                        else -> "App Action"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary
                )
            }

            Column {
                Text(
                    text = tx.amountFormatted,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (tx.usdValue >= 0.01) {
                    Text(
                        text = Formatters.formatUsdExact(tx.usdValue),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                        color = InkSecondary
                    )
                }
            }

            // Risk Score Bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Why This Was Flagged",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${tx.riskScore} / 100",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((tx.riskScore / 100f).coerceIn(0.03f, 1f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(accent)
                        )
                    }
                    tx.riskReasons.forEach { reason ->
                        Text(
                            text = "• $reason",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            }

            HorizontalDivider(color = OutlineSubtle)

            DetailRow(label = "Tracked Wallet", value = tx.walletLabel)
            DetailRow(
                label = "From",
                value = tx.fromLabel?.let { "$it (${Formatters.shortenAddress(tx.fromAddress)})" }
                    ?: Formatters.shortenAddress(tx.fromAddress),
                mono = true
            )
            DetailRow(
                label = "To",
                value = tx.toLabel?.let { "$it (${Formatters.shortenAddress(tx.toAddress)})" }
                    ?: Formatters.shortenAddress(tx.toAddress).ifBlank { "New App / Contract" },
                mono = true
            )
            if (!tx.methodName.isNullOrBlank()) {
                DetailRow(label = "Action Type", value = tx.methodName)
            }
            DetailRow(label = "Date & Time", value = Formatters.formatFullTimestamp(tx.timestampMs))
            if (tx.blockNumber > 0L) {
                DetailRow(label = "Block #", value = String.format(Locale.US, "%,d", tx.blockNumber), mono = true)
            }
            if (tx.gasFeeEth > 0.0) {
                DetailRow(
                    label = "Network Fee",
                    value = "${String.format(Locale.US, "%.6f", tx.gasFeeEth)} ETH",
                    mono = true
                )
            }
            val isSecFiling = tx.txHash.startsWith("https://", ignoreCase = true)
            DetailRow(
                label = "Status",
                value = if (tx.status.equals("ok", ignoreCase = true)) "Completed" else tx.status.uppercase()
            )
            DetailRow(
                label = if (isSecFiling) "Filing Source" else "Receipt ID",
                value = if (isSecFiling) "SEC Public Archive" else Formatters.shortenAddress(baseTxHash),
                mono = !isSecFiling
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        copyToClipboard(
                            context,
                            if (isSecFiling) "Filing URL" else "Transaction Hash",
                            if (isSecFiling) tx.txHash else baseTxHash
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).testTag("copy_tx_hash_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy reference",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSecFiling) "Copy Link" else "Copy Hash")
                }
                Button(
                    onClick = {
                        val url = if (isSecFiling) tx.txHash else "https://eth.blockscout.com/tx/$baseTxHash"
                        openExternalUrl(context, url)
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).testTag("open_tx_explorer_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInNew,
                        contentDescription = if (isSecFiling) "Open SEC filing" else "Open in Blockscout",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSecFiling) "Open Filing" else "View Receipt")
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = value,
            style = if (mono) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
