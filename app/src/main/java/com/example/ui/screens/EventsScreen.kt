package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.example.domain.EventCategory
import com.example.domain.EventCorrelationSummary
import com.example.domain.Formatters
import com.example.domain.NewsCorrelationSummary
import com.example.ui.EventsSection
import com.example.ui.LedgerUiState
import com.example.ui.components.IndependentDisclaimerStrip
import com.example.ui.components.openExternalUrl
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CivicSapphire
import com.example.ui.theme.CivicSapphireBright
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.RiskCleared
import com.example.ui.theme.RiskElevated
import com.example.ui.theme.RiskHigh
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val friendlyIsoDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

private fun formatFriendlyIsoDate(iso: String): String = runCatching {
    LocalDate.parse(iso.trim()).format(friendlyIsoDateFormatter)
}.getOrDefault(iso)

@Composable
fun EventsScreen(
    state: LedgerUiState,
    onSelectEventsSection: (EventsSection) -> Unit,
    onSelectCategory: (EventCategory) -> Unit,
    onRefreshNews: () -> Unit,
    onInspectWallet: (String) -> Unit,
    onInspectTicker: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Connect the Dots",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    EventsSection.entries.forEachIndexed { idx, section ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = EventsSection.entries.size
                            ),
                            onClick = { onSelectEventsSection(section) },
                            selected = state.selectedEventsSection == section,
                            modifier = Modifier.testTag("events_section_${section.name.lowercase()}")
                        ) {
                            Text(section.label, maxLines = 1)
                        }
                    }
                }

                if (state.selectedEventsSection == EventsSection.TIMELINE) {
                    Text(
                        text = "No charts needed — follow each story in 3 plain steps: what happened, any money moves within 2 weeks, and what both sides say.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CivicSapphire.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Context note",
                                tint = CivicSapphireBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Dates lining up only shows timing — it does not prove causation, favors, or wrongdoing. Every story shows both critics' concerns and official responses.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EventCategory.entries.forEach { category ->
                            val chipTint = if (category == EventCategory.PARDONS) {
                                RiskHigh
                            } else {
                                CivicSapphire
                            }
                            FilterChip(
                                selected = state.selectedEventCategory == category,
                                onClick = { onSelectCategory(category) },
                                label = { Text(category.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = chipTint.copy(alpha = 0.22f),
                                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("event_filter_${category.name.lowercase()}")
                            )
                        }
                    }
                } else {
                    Text(
                        text = "See which crypto transfers or stock filings happened within 2 weeks before or after major public news.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CivicSapphire.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Attribution disclaimer",
                                tint = CivicSapphireBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Headlines come live from each news outlet's RSS feed. Dates lining up only shows timing — it does not prove wrongdoing or intent.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                }
            }
        }

        if (state.selectedEventsSection == EventsSection.TIMELINE) {
            items(state.filteredEventCorrelations, key = { it.event.id }) { item ->
                EventCorrelationCard(
                    summary = item,
                    onOpenSource = { openExternalUrl(context, item.event.sourceUrl) },
                    onInspectWallet = { addr -> onInspectWallet(addr) },
                    onInspectTicker = { sym -> onInspectTicker(sym) }
                )
            }
        } else {
            if (state.newsCorrelations.isEmpty()) {
                item {
                    NewsEmptyStateCard(
                        isSyncing = state.isSyncing,
                        onRefresh = onRefreshNews
                    )
                }
            } else {
                items(state.newsCorrelations, key = { it.article.id }) { item ->
                    NewsCorrelationCard(
                        summary = item,
                        onReadArticle = { openExternalUrl(context, item.article.articleUrl) },
                        onInspectWallet = { addr -> onInspectWallet(addr) },
                        onInspectTicker = { sym -> onInspectTicker(sym) }
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            IndependentDisclaimerStrip()
        }
    }
}

@Composable
private fun NewsEmptyStateCard(
    isSyncing: Boolean,
    onRefresh: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isSyncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = CivicSapphireBright,
                    strokeWidth = 2.5.dp
                )
                Text(
                    text = "Fetching live publisher headlines…",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Article,
                    contentDescription = "No headlines loaded",
                    tint = InkMuted,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "No news headlines cached yet",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tap refresh to pull recent articles about tracked tickers and disclosed entities from Google News RSS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                OutlinedButton(
                    onClick = onRefresh,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("news_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Refresh news",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Refresh Headlines")
                }
            }
        }
    }
}

@Composable
private fun NewsCorrelationCard(
    summary: NewsCorrelationSummary,
    onReadArticle: () -> Unit,
    onInspectWallet: (String) -> Unit,
    onInspectTicker: (String) -> Unit
) {
    val article = summary.article
    val topicAccent = when {
        article.linkedWalletAddress != null -> RiskCleared
        article.linkedTicker == "DJT" -> RiskElevated
        else -> CivicSapphireBright
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("news_card_${article.id}"),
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
                Text(
                    text = "${article.sourceName} • ${article.publishedLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CivicSapphireBright,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = topicAccent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = article.topicLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = topicAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = article.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, OutlineSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Timeline,
                        contentDescription = "Date proximity overlap",
                        tint = if (summary.totalNearbyItems > 0) CivicSapphireBright else InkMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    val matchText = when {
                        article.publishedAtMs <= 0L -> "Publish date unavailable for 2-week check"
                        summary.totalNearbyItems > 0 -> buildString {
                            append("Same 2-week span: ")
                            if (summary.nearbyTxCount > 0) append("${summary.nearbyTxCount} transfer${if (summary.nearbyTxCount == 1) "" else "s"}")
                            if (summary.nearbyTxCount > 0 && summary.nearbyFilingCount > 0) append(" & ")
                            if (summary.nearbyFilingCount > 0) append("${summary.nearbyFilingCount} stock filing${if (summary.nearbyFilingCount == 1) "" else "s"}")
                            if (summary.nearbyUsdVolume >= 1_000.0) {
                                append(" · ${Formatters.formatUsdCompact(summary.nearbyUsdVolume)}")
                            }
                        }
                        else -> "No matching transfers or filings within 2 weeks"
                    }
                    Text(
                        text = matchText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (summary.totalNearbyItems > 0) MaterialTheme.colorScheme.onSurface else InkMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (article.linkedWalletAddress != null) {
                    OutlinedButton(
                        onClick = { onInspectWallet(article.linkedWalletAddress) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("news_wallet_${article.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = "Inspect wallet",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Wallet")
                    }
                }
                if (article.linkedTicker != null) {
                    OutlinedButton(
                        onClick = { onInspectTicker(article.linkedTicker) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("news_ticker_${article.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ShowChart,
                            contentDescription = "View ticker",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(article.linkedTicker)
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = onReadArticle,
                    modifier = Modifier.testTag("news_read_${article.id}")
                ) {
                    Text("Read Article")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Outlined.OpenInNew,
                        contentDescription = "Open article in browser",
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EventCorrelationCard(
    summary: EventCorrelationSummary,
    onOpenSource: () -> Unit,
    onInspectWallet: (String) -> Unit,
    onInspectTicker: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val event = summary.event
    val categoryColor = when (event.category) {
        EventCategory.PARDONS -> RiskHigh
        EventCategory.REGULATORY -> RiskElevated
        EventCategory.FOREIGN_CAPITAL -> CivicSapphireBright
        EventCategory.VENTURES -> RiskCleared
        else -> InkSecondary
    }
    val friendlyDate = remember(event.dateIso) { formatFriendlyIsoDate(event.dateIso) }
    val hasOverlap = summary.totalNearbyItems > 0

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { expanded = !expanded }
            .testTag("event_card_${event.id}"),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (event.category == EventCategory.PARDONS) {
                RiskHigh.copy(alpha = 0.42f)
            } else {
                OutlineSubtle
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Card header: category pill + friendly date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = categoryColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = event.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = categoryColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = friendlyDate,
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // STEP 1 — What Happened
            StoryStepRow(
                stepNumber = "1",
                stepAccent = categoryColor,
                showConnectorBelow = true
            ) {
                Text(
                    text = "WHAT HAPPENED",
                    style = MaterialTheme.typography.labelSmall,
                    color = categoryColor,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${event.personLabel} · Source: ${event.attributionSource}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = event.factualSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }

            // STEP 2 — Nearby Money Moves (±2 weeks)
            StoryStepRow(
                stepNumber = "2",
                stepAccent = if (hasOverlap) CivicSapphireBright else InkMuted,
                showConnectorBelow = true
            ) {
                Text(
                    text = "NEARBY MONEY MOVES (2-WEEK WINDOW)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasOverlap) CivicSapphireBright else InkMuted,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (hasOverlap) CivicSapphire.copy(alpha = 0.38f) else OutlineSubtle
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val matchText = if (hasOverlap) {
                            buildString {
                                if (summary.nearbyTxCount > 0) {
                                    append("${summary.nearbyTxCount} wallet transfer${if (summary.nearbyTxCount == 1) "" else "s"}")
                                }
                                if (summary.nearbyTxCount > 0 && summary.nearbyFilingCount > 0) {
                                    append(" & ")
                                }
                                if (summary.nearbyFilingCount > 0) {
                                    append("${summary.nearbyFilingCount} stock filing${if (summary.nearbyFilingCount == 1) "" else "s"}")
                                }
                                if (summary.nearbyUsdVolume >= 1_000.0) {
                                    append(" · ${Formatters.formatUsdCompact(summary.nearbyUsdVolume)}")
                                }
                            }
                        } else {
                            "No cached transfers or stock filings in that 2-week window."
                        }
                        Text(
                            text = matchText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (hasOverlap) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (hasOverlap) MaterialTheme.colorScheme.onSurface else InkSecondary
                        )
                        Text(
                            text = if (hasOverlap) {
                                "Happened within 14 days before or after $friendlyDate. Timing overlap does not prove intent."
                            } else {
                                "Only cached live wallet transfers and SEC filings are checked here."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                }
            }

            // STEP 3 — Both Sides (expandable)
            StoryStepRow(
                stepNumber = "3",
                stepAccent = RiskElevated,
                showConnectorBelow = false,
                bottomSpacing = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { expanded = !expanded }
                        .testTag("event_expand_${event.id}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BOTH SIDES",
                            style = MaterialTheme.typography.labelSmall,
                            color = RiskElevated,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (expanded) {
                                "Showing critics' view & official response"
                            } else {
                                "Tap to read what critics & officials say"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Hide both sides" else "Read both sides",
                        tint = InkSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(color = OutlineSubtle)

                        PerspectiveBlock(
                            label = "WHAT CRITICS POINT OUT",
                            body = event.criticsPerspective,
                            accent = RiskElevated
                        )
                        PerspectiveBlock(
                            label = "OFFICIAL RESPONSE",
                            body = event.responsePerspective,
                            accent = CivicSapphireBright
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (event.linkedWalletAddress != null) {
                                OutlinedButton(
                                    onClick = { onInspectWallet(event.linkedWalletAddress) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("event_wallet_${event.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccountBalanceWallet,
                                        contentDescription = "View wallet",
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("View Wallet")
                                }
                            }
                            if (event.linkedTicker != null) {
                                OutlinedButton(
                                    onClick = { onInspectTicker(event.linkedTicker) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("event_ticker_${event.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ShowChart,
                                        contentDescription = "View stock",
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(event.linkedTicker)
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            TextButton(
                                onClick = onOpenSource,
                                modifier = Modifier.testTag("event_source_${event.id}")
                            ) {
                                Text("Read Source")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Outlined.OpenInNew,
                                    contentDescription = "Open source link",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryStepRow(
    stepNumber: String,
    stepAccent: Color,
    showConnectorBelow: Boolean,
    bottomSpacing: androidx.compose.ui.unit.Dp = 14.dp,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            modifier = Modifier
                .width(28.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(stepAccent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stepNumber,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = stepAccent
                )
            }
            if (showConnectorBelow) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .padding(vertical = 4.dp)
                        .background(OutlineSubtle)
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = bottomSpacing)
        ) {
            content()
        }
    }
}

@Composable
private fun PerspectiveBlock(
    label: String,
    body: String,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(accent.copy(alpha = 0.75f))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
        }
    }
}
