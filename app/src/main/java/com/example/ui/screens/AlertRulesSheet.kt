package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AlertRuleConfig
import com.example.domain.Formatters
import com.example.domain.PollingIntervalOption
import com.example.ui.components.IndependentDisclaimerStrip
import com.example.ui.theme.CivicSapphireBright
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.RiskCleared
import kotlin.math.roundToInt

private val thresholdStepsUsd = listOf(
    10_000.0,
    25_000.0,
    50_000.0,
    100_000.0,
    250_000.0,
    500_000.0,
    1_000_000.0,
    2_500_000.0,
    5_000_000.0
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertRulesSheet(
    rules: AlertRuleConfig,
    permissionGranted: Boolean,
    onUpdateRules: (AlertRuleConfig) -> Unit,
    onRequestPermission: () -> Unit,
    onSendTestAlert: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialIndex = remember(rules.highValueThresholdUsd) {
        val idx = thresholdStepsUsd.indexOfFirst { it >= rules.highValueThresholdUsd }
        if (idx >= 0) idx.toFloat() else 4f
    }
    var sliderIdx by remember(initialIndex) { mutableFloatStateOf(initialIndex) }
    val activeThreshold = thresholdStepsUsd[sliderIdx.roundToInt().coerceIn(0, thresholdStepsUsd.lastIndex)]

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
            Text(
                text = "Real-Time Alert Rules",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Customize which on-chain events trigger suspicious transfer alerts and system notifications.",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )

            // Threshold Slider Card
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, OutlineSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "High-Value Floor",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = Formatters.formatUsdCompact(activeThreshold),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CivicSapphireBright
                        )
                    }
                    Slider(
                        value = sliderIdx,
                        onValueChange = { sliderIdx = it },
                        onValueChangeFinished = {
                            val chosen = thresholdStepsUsd[sliderIdx.roundToInt().coerceIn(0, thresholdStepsUsd.lastIndex)]
                            onUpdateRules(rules.copy(highValueThresholdUsd = chosen))
                        },
                        valueRange = 0f..(thresholdStepsUsd.lastIndex.toFloat()),
                        steps = thresholdStepsUsd.size - 2,
                        modifier = Modifier.testTag("threshold_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("$10K", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        Text("$250K", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        Text("$5M", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                    }
                }
            }

            // Polling Interval
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Live Scan Interval",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PollingIntervalOption.entries.forEach { option ->
                        FilterChip(
                            selected = rules.pollingIntervalSeconds == option.seconds,
                            onClick = { onUpdateRules(rules.copy(pollingIntervalSeconds = option.seconds)) },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("poll_interval_${option.name.lowercase()}")
                        )
                    }
                }
            }

            HorizontalDivider(color = OutlineSubtle)

            // Detection Toggles
            RuleToggleRow(
                title = "System Push Notifications",
                subtitle = "Alert immediately when a new suspicious transfer lands",
                checked = rules.notificationsEnabled,
                onCheckedChange = { enabled ->
                    if (enabled && !permissionGranted) {
                        onRequestPermission()
                    }
                    onUpdateRules(rules.copy(notificationsEnabled = enabled))
                },
                testTag = "toggle_push_notifications"
            )
            RuleToggleRow(
                title = "Large Outflows & Stablecoins",
                subtitle = "Elevate score for outgoing ETH/USDC/USDT moves",
                checked = rules.alertOnLargeOutflow,
                onCheckedChange = { onUpdateRules(rules.copy(alertOnLargeOutflow = it)) },
                testTag = "toggle_outflow"
            )
            RuleToggleRow(
                title = "Contract Approvals & Multisig Calls",
                subtitle = "Flag approve(), permit(), multicall(), and execTransaction()",
                checked = rules.alertOnContractApproval,
                onCheckedChange = { onUpdateRules(rules.copy(alertOnContractApproval = it)) },
                testTag = "toggle_approvals"
            )
            RuleToggleRow(
                title = "Rapid Burst Clustering",
                subtitle = "Flag 3+ transfers occurring within a 15-minute window",
                checked = rules.alertOnRapidBurst,
                onCheckedChange = { onUpdateRules(rules.copy(alertOnRapidBurst = it)) },
                testTag = "toggle_burst"
            )
            RuleToggleRow(
                title = "Unverified Counterparties",
                subtitle = "Flag interactions with unlabeled wallets or unverified contracts",
                checked = rules.alertOnUnknownCounterparty,
                onCheckedChange = { onUpdateRules(rules.copy(alertOnUnknownCounterparty = it)) },
                testTag = "toggle_counterparty"
            )

            // Test Notification Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (!permissionGranted) {
                            onRequestPermission()
                        } else {
                            onSendTestAlert()
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).testTag("send_test_alert_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = "Send test alert",
                        tint = if (permissionGranted) RiskCleared else CivicSapphireBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (permissionGranted) "Send Test Alert" else "Allow Alerts")
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).testTag("done_rules_button")
                ) {
                    Text("Done")
                }
            }

            IndependentDisclaimerStrip()
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun RuleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
