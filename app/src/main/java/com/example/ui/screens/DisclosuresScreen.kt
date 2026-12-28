package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DisclosureCategory
import com.example.domain.DisclosureRecord
import com.example.domain.Formatters
import com.example.domain.StockQuote
import com.example.domain.StockTradeFiling
import com.example.domain.TrackedFamilyMember
import com.example.ui.FilingsSection
import com.example.ui.LedgerUiState
import com.example.ui.components.IndependentDisclaimerStrip
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.CivicSapphire
import com.example.ui.theme.CivicSapphireBright
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.RiskCleared
import com.example.ui.theme.RiskCritical
import com.example.ui.theme.RiskElevated
import com.example.ui.theme.RiskHigh
import java.util.Locale

@Composable
fun DisclosuresScreen(
    state: LedgerUiState,
    onSelectSection: (FilingsSection) -> Unit,
    onSelectTicker: (String) -> Unit,
    onSelectPerson: (TrackedFamilyMember) -> Unit,
    onSelectCategory: (DisclosureCategory) -> Unit,
    onInspectLinkedWallet: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val maxMidUsd = (state.disclosures.maxOfOrNull { it.estimatedMidUsd } ?: 1.0).coerceAtLeast(1.0)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Stocks & Public Disclosures",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    FilingsSection.entries.forEachIndexed { idx, section ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = FilingsSection.entries.size
                            ),
                            onClick = { onSelectSection(section) },
                            selected = state.selectedFilingsSection == section,
                            modifier = Modifier.testTag("filings_section_${section.name.lowercase()}")
                        ) {
                            Text(section.label, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (state.selectedFilingsSection == FilingsSection.STOCK_TRADES) {
            // Selectable Multi-Ticker Strip
            if (state.stockQuotes.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.stockQuotes.forEach { quote ->
                            val selected = quote.symbol == state.activeQuote?.symbol
                            val up = quote.changeUsd >= 0.0
                            val changeColor = if (up) RiskCleared else RiskCritical
                            Surface(
                                color = if (selected) CivicSapphire.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) CivicSapphire else OutlineSubtle
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectTicker(quote.symbol) }
                                    .testTag("select_ticker_${quote.symbol.lowercase()}")
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                    Text(
                                        text = quote.symbol,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "$%.2f", quote.price)}  ${String.format(Locale.US, "%+.1f%%", quote.changePct)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = changeColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Active Ticker Quote Hero Card
            item {
                EquityQuoteCard(quote = state.activeQuote, isSyncing = state.isSyncing)
            }

            // Family Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TrackedFamilyMember.entries.forEach { member ->
                            FilterChip(
                                selected = state.selectedStockPerson == member,
                                onClick = { onSelectPerson(member) },
                                label = { Text(member.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CivicSapphire.copy(alpha = 0.22f),
                                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("person_filter_${member.name.lowercase()}")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SEC EDGAR Filings (${state.filteredStockTrades.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "6 CIKs LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = CivicSapphireBright
                        )
                    }
                    Text(
                        text = "Covers DJT, PSQH, DOMH, ABTC, QXO & Affinity Partners (13F-HR / Form 4 / 144). Other personal trades appear via 30–45 day OGE 278-T filings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }

            if (state.filteredStockTrades.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, OutlineSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(22.dp)) {
                            Text(
                                text = if (state.isSyncing) "Fetching live SEC EDGAR filings…" else "No filings match this filter",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap the sync icon at the top to refresh Form 4 trades, Form 144 notices, and Affinity Partners 13F-HR filings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                }
            } else {
                items(state.filteredStockTrades, key = { it.id }) { trade ->
                    StockTradeCard(
                        trade = trade,
                        onOpenFiling = { openExternalUrl(context, trade.filingUrl) }
                    )
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Public OGE Form 278e asset brackets cross-referenced with on-chain wallets where available.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DisclosureCategory.entries.forEach { category ->
                            FilterChip(
                                selected = state.disclosureFilter == category,
                                onClick = { onSelectCategory(category) },
                                label = { Text(category.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CivicSapphire.copy(alpha = 0.22f),
                                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("disclosure_filter_${category.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            items(state.filteredDisclosures, key = { it.id }) { record ->
                DisclosureCard(
                    record = record,
                    relativeWeight = (kotlin.math.ln(record.estimatedMidUsd + 1.0) / kotlin.math.ln(maxMidUsd + 1.0))
                        .toFloat()
                        .coerceIn(0.18f, 1f),
                    onOpenSource = { openExternalUrl(context, record.sourceUrl) },
                    onViewWallet = { addr -> onInspectLinkedWallet(addr) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            IndependentDisclaimerStrip()
        }
    }
}

@Composable
private fun EquityQuoteCard(quote: StockQuote?, isSyncing: Boolean) {
    val isPositive = (quote?.changeUsd ?: 0.0) >= 0.0
    val accent = if (isPositive) RiskCleared else RiskCritical

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, OutlineSubtle)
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
                        Icon(
                            imageVector = Icons.Outlined.ShowChart,
                            contentDescription = "Live quote",
                            tint = CivicSapphireBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (quote != null) "${quote.symbol} • ${quote.personTag.label.uppercase()}" else "MARKET QUOTE",
                            style = MaterialTheme.typography.labelSmall,
                            color = CivicSapphireBright
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = quote?.companyName ?: "Select a tracked ticker",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (quote != null) {
                    Surface(
                        color = accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%+.2f%%", quote.changePct),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (quote != null) String.format(Locale.US, "$%.2f", quote.price) else if (isSyncing) "Loading…" else "—",
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (quote != null) {
                    Text(
                        text = String.format(Locale.US, "%+.2f (1M)", quote.changeUsd),
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }

            if (quote != null && quote.closeHistory.size >= 2) {
                Spacer(modifier = Modifier.height(12.dp))
                StockSparkline(
                    prices = quote.closeHistory,
                    lineColor = accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                )
            }

            if (quote != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    QuoteStat("Today", "$${String.format(Locale.US, "%.2f", quote.dayLow)}–$${String.format(Locale.US, "%.2f", quote.dayHigh)}")
                    QuoteStat("Past Year", "$${String.format(Locale.US, "%.2f", quote.fiftyTwoWeekLow)}–$${String.format(Locale.US, "%.2f", quote.fiftyTwoWeekHigh)}")
                    QuoteStat("Shares Traded", Formatters.formatUsdCompact(quote.volume.toDouble()).removePrefix("$"))
                }
            }
        }
    }
}

@Composable
private fun QuoteStat(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun StockSparkline(
    prices: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (prices.size < 2) return@Canvas
        val minVal = prices.minOrNull() ?: return@Canvas
        val maxVal = prices.maxOrNull() ?: return@Canvas
        val span = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0
        val stepX = size.width / (prices.size - 1).coerceAtLeast(1)

        val line = Path()
        val fill = Path()
        prices.forEachIndexed { idx, price ->
            val x = idx * stepX
            val norm = ((price - minVal) / span).toFloat().coerceIn(0.05f, 0.95f)
            val y = size.height * (1f - norm)
            if (idx == 0) {
                line.moveTo(x, y)
                fill.moveTo(x, size.height)
                fill.lineTo(x, y)
            } else {
                line.lineTo(x, y)
                fill.lineTo(x, y)
            }
        }
        fill.lineTo(size.width, size.height)
        fill.close()

        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = line,
            color = lineColor,
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun StockTradeCard(
    trade: StockTradeFiling,
    onOpenFiling: () -> Unit
) {
    val accent = when {
        trade.isNotableAlert -> RiskHigh
        trade.isDisposition -> RiskElevated
        trade.actionLabel == "Purchase" -> RiskCleared
        else -> CivicSapphireBright
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (trade.isNotableAlert) 1.5.dp else 1.dp,
            color = if (trade.isNotableAlert) accent.copy(alpha = 0.55f) else OutlineSubtle
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val friendlyForm = when {
                        trade.formType == "4" || trade.formType == "4/A" -> "Insider Trade"
                        trade.formType == "144" -> "Planned Sale"
                        trade.formType.startsWith("13F") -> "Fund Holdings"
                        trade.formType.startsWith("SC 13") -> "Major Ownership"
                        else -> "Company Update"
                    }
                    Surface(
                        color = accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${trade.ticker} · $friendlyForm",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = trade.personTag.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                }
                Text(
                    text = trade.filingDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${trade.personLabel}: ${trade.actionLabel}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Filed by ${trade.ownerName} (Form ${trade.formType})",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (trade.shares > 0.0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (trade.estimatedUsdValue >= 1.0) Formatters.formatUsdCompact(trade.estimatedUsdValue) else "—",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = accent
                        )
                        Text(
                            text = "${String.format(Locale.US, "%,.0f", trade.shares)} shares",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (trade.pricePerShare > 0.0) {
                        "About $${String.format(Locale.US, "%.2f", trade.pricePerShare)} per share"
                    } else {
                        trade.securityTitle
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onOpenFiling) {
                    Text("Read Filing")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Outlined.OpenInNew,
                        contentDescription = "Open SEC filing",
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DisclosureCard(
    record: DisclosureRecord,
    relativeWeight: Float,
    onOpenSource: () -> Unit,
    onViewWallet: (String) -> Unit
) {
    val categoryColor = when (record.category) {
        DisclosureCategory.CRYPTO -> RiskElevated
        DisclosureCategory.EQUITIES -> CivicSapphireBright
        DisclosureCategory.REAL_ESTATE -> RiskCleared
        else -> InkSecondary
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = categoryColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = record.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = categoryColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "Annual Ethics Report · ${record.filingYear}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = record.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${record.entityName} • ${record.incomeStreamLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Estimated Value",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
                Text(
                    text = record.valueRangeLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(relativeWeight)
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(categoryColor)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = record.summary,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (record.linkedWalletAddress != null) {
                    OutlinedButton(
                        onClick = { onViewWallet(record.linkedWalletAddress) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CivicSapphire.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("linked_wallet_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Link,
                            contentDescription = "Inspect linked wallet",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("View Wallet")
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalance,
                            contentDescription = "Filing record",
                            tint = InkMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = record.verificationNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                }

                TextButton(onClick = onOpenSource) {
                    Text("Source")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Outlined.OpenInNew,
                        contentDescription = "Open filing source",
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
