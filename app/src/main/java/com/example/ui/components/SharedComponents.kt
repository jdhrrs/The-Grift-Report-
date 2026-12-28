package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.Formatters
import com.example.domain.RiskLevel
import com.example.domain.TrackedTransaction
import com.example.ui.theme.CivicSapphire
import com.example.ui.theme.CivicSapphireBright
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.RiskCleared
import com.example.ui.theme.RiskClearedContainer
import com.example.ui.theme.RiskCritical
import com.example.ui.theme.RiskCriticalContainer
import com.example.ui.theme.RiskElevated
import com.example.ui.theme.RiskElevatedContainer
import com.example.ui.theme.RiskHigh
import com.example.ui.theme.RiskHighContainer

fun RiskLevel.accentColor(): Color = when (this) {
    RiskLevel.CRITICAL -> RiskCritical
    RiskLevel.HIGH -> RiskHigh
    RiskLevel.ELEVATED -> RiskElevated
    RiskLevel.LOW -> RiskCleared
}

fun RiskLevel.containerColor(): Color = when (this) {
    RiskLevel.CRITICAL -> RiskCriticalContainer
    RiskLevel.HIGH -> RiskHighContainer
    RiskLevel.ELEVATED -> RiskElevatedContainer
    RiskLevel.LOW -> RiskClearedContainer
}

@Composable
fun RiskBadge(level: RiskLevel, score: Int? = null, modifier: Modifier = Modifier) {
    val fg = level.accentColor()
    val bg = level.containerColor()
    val friendlyLabel = when (level) {
        RiskLevel.CRITICAL -> "Major Flag"
        RiskLevel.HIGH -> "High Flag"
        RiskLevel.ELEVATED -> "Worth a Look"
        RiskLevel.LOW -> "Normal"
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = if (score != null) "$friendlyLabel ($score)" else friendlyLabel,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LivePulsePill(
    isSyncing: Boolean,
    intervalLabel: String,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val dotColor = if (isSyncing) CivicSapphireBright else RiskCleared

    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = if (isSyncing) "Updating…" else "Live · $intervalLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun AddressCopyChip(address: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable {
                copyToClipboard(context, "Wallet Address", address)
            },
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = Formatters.shortenAddress(address),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                color = CivicSapphireBright
            )
            Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = "Copy address",
                tint = InkSecondary,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
fun TransactionRowCard(
    tx: TrackedTransaction,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (dirIcon, dirTint, dirLabel) = when (tx.direction) {
        "OUT" -> Triple(Icons.AutoMirrored.Filled.CallMade, RiskHigh, "Money Out")
        "IN" -> Triple(Icons.AutoMirrored.Filled.CallReceived, RiskCleared, "Money In")
        else -> Triple(Icons.Outlined.Code, CivicSapphireBright, "App Action")
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (tx.riskLevel == RiskLevel.CRITICAL || tx.riskLevel == RiskLevel.HIGH) {
                tx.riskLevel.accentColor().copy(alpha = 0.45f)
            } else {
                OutlineSubtle
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(dirTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = dirIcon,
                    contentDescription = dirLabel,
                    tint = dirTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = dirLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = dirTint,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (tx.riskScore >= 30) {
                        RiskBadge(level = tx.riskLevel)
                    }
                }
                val plainHeadline = when {
                    tx.direction == "IN" && tx.usdValue >= 1.0 ->
                        "Received ${Formatters.formatUsdCompact(tx.usdValue)} in ${tx.assetSymbol}"
                    tx.direction == "OUT" && tx.usdValue >= 1.0 ->
                        "Sent ${Formatters.formatUsdCompact(tx.usdValue)} in ${tx.assetSymbol}"
                    tx.amountFormatted.equals("Contract Call", ignoreCase = true) ->
                        "Used an app on Ethereum"
                    tx.direction == "IN" -> "Received ${tx.amountFormatted}"
                    tx.direction == "OUT" -> "Sent ${tx.amountFormatted}"
                    else -> tx.amountFormatted
                }
                Text(
                    text = plainHeadline,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${tx.walletLabel} · ${Formatters.formatRelativeTime(tx.timestampMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (tx.usdValue >= 1.0) Formatters.formatUsdCompact(tx.usdValue) else "No $ price",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (tx.direction == "OUT" && tx.usdValue >= 10_000.0) {
                        RiskHigh
                    } else if (tx.usdValue >= 1.0) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        InkMuted
                    }
                )
                Text(
                    text = tx.assetSymbol,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }
        }
    }
}

@Composable
fun RiskActivitySparkline(
    transactions: List<TrackedTransaction>,
    modifier: Modifier = Modifier
) {
    val scores = transactions.take(18).reversed().map { it.riskScore.toFloat() }
    val primaryColor = CivicSapphire
    val elevatedColor = RiskElevated
    val criticalColor = RiskCritical

    Canvas(modifier = modifier) {
        if (scores.size < 2) {
            // Subtle baseline grid when awaiting initial live sync
            drawLine(
                color = primaryColor.copy(alpha = 0.25f),
                start = Offset(0f, size.height * 0.72f),
                end = Offset(size.width, size.height * 0.72f),
                strokeWidth = 3f
            )
            return@Canvas
        }

        val stepX = size.width / (scores.size - 1).coerceAtLeast(1)
        val path = Path()
        val fillPath = Path()

        scores.forEachIndexed { i, rawScore ->
            val x = i * stepX
            val normalized = (rawScore / 100f).coerceIn(0.04f, 0.96f)
            val y = size.height * (1f - normalized)
            if (i == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                val prevX = (i - 1) * stepX
                val prevNorm = (scores[i - 1] / 100f).coerceIn(0.04f, 0.96f)
                val prevY = size.height * (1f - prevNorm)
                val cx = (prevX + x) / 2f
                path.cubicTo(cx, prevY, cx, y, x, y)
                fillPath.cubicTo(cx, prevY, cx, y, x, y)
            }
        }

        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        // Danger threshold dashed line (score = 55)
        val thresholdY = size.height * 0.45f
        drawLine(
            color = elevatedColor.copy(alpha = 0.3f),
            start = Offset(0f, thresholdY),
            end = Offset(size.width, thresholdY),
            strokeWidth = 1.5f
        )

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(primaryColor.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = path,
            color = primaryColor,
            style = Stroke(width = 4f, cap = StrokeCap.Round)
        )

        scores.forEachIndexed { i, rawScore ->
            if (rawScore >= 30f) {
                val x = i * stepX
                val y = size.height * (1f - (rawScore / 100f).coerceIn(0.04f, 0.96f))
                val nodeColor = when {
                    rawScore >= 80f -> criticalColor
                    rawScore >= 55f -> RiskHigh
                    else -> elevatedColor
                }
                drawCircle(color = nodeColor, radius = 6f, center = Offset(x, y))
            }
        }
    }
}

@Composable
fun IndependentDisclaimerStrip(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "Disclosure notice",
                tint = InkMuted,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Independent tracker using public blockchain records, SEC filings, and ethics disclosures. Not affiliated with any government agency. Flags highlight unusual patterns, not proof of wrongdoing.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }
    }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}

fun openExternalUrl(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
    }
}
