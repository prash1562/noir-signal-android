package com.aioutofbox.radar.presentation.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aioutofbox.radar.domain.model.RankedModel
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.platform.util.PlatformUtils
import com.aioutofbox.radar.presentation.components.EditorialEmptyState
import com.aioutofbox.radar.presentation.components.EditorialLoadingSkeleton
import com.aioutofbox.radar.presentation.components.EditorialSignalFeedCard
import com.aioutofbox.radar.presentation.components.FeaturedIntelligenceCard
import com.aioutofbox.radar.presentation.components.MinimalStoryRow
import com.aioutofbox.radar.presentation.components.NightOwlGreetingCard
import com.aioutofbox.radar.presentation.components.NoirBrandEmblem
import com.aioutofbox.radar.presentation.components.NoirFilterPill
import com.aioutofbox.radar.presentation.components.NoirPullToRefreshContainer
import com.aioutofbox.radar.presentation.components.RefreshUiState
import com.aioutofbox.radar.presentation.components.SectionHeader
import com.aioutofbox.radar.presentation.components.isNightOwlHour
import com.aioutofbox.radar.presentation.theme.NoirLayout
import com.aioutofbox.radar.presentation.theme.NoirRadius
import com.aioutofbox.radar.presentation.theme.NoirSpacing
import com.aioutofbox.radar.presentation.theme.NoirStroke
import com.aioutofbox.radar.presentation.theme.NoirTheme
import com.aioutofbox.radar.presentation.viewmodel.FeedPaginationHelper
import com.aioutofbox.radar.presentation.viewmodel.FeedPaginationState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.aioutofbox.radar.presentation.theme.NoirIcons

@Composable
fun HomeScreen(
    stories: List<Story>,
    topModels: List<RankedModel>,
    activeFilter: String,
    lastSyncLabel: String,
    pagination: FeedPaginationState = FeedPaginationState(),
    refreshState: RefreshUiState = RefreshUiState(),
    refreshScrollToken: Int = 0,
    listState: LazyListState = rememberLazyListState(),
    bottomClearance: androidx.compose.ui.unit.Dp = NoirSpacing.dockBottomClearance,
    onRefresh: () -> Unit = {},
    onDismissRefresh: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    onSelectFilter: (String) -> Unit,
    onOpenStory: (Story) -> Unit,
    onToggleSave: (Story) -> Unit,
    onOpenRankings: () -> Unit,
    onOpenBriefing: () -> Unit,
    onStoriesSeen: (Collection<String>) -> Unit = {},
) {
    val palette = NoirTheme.palette
    val isMinimal = NoirTheme.isMinimal
    val context = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(refreshScrollToken) {
        if (refreshScrollToken > 0) listState.animateScrollToItem(0)
    }

    // Quietly persist story IDs as the user views/scrolls past them (snapshot rotates on next refresh/open)
    androidx.compose.runtime.LaunchedEffect(listState, stories) {
        val validIds = stories.map { it.id }.toHashSet()
        val recordedInPass = HashSet<String>()
        androidx.compose.runtime.snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.mapNotNull { info ->
                val rawKey = info.key as? String ?: return@mapNotNull null
                val clean = if (rawKey.startsWith("lead-")) rawKey.removePrefix("lead-") else rawKey
                if (clean in validIds) clean else null
            }
        }.collect { visibleIds ->
            val freshSeen = visibleIds.filter { recordedInPass.add(it) }
            if (freshSeen.isNotEmpty()) {
                onStoriesSeen(freshSeen)
            }
        }
    }

    val todayLabel = remember {
        SimpleDateFormat("EEEE, MMMM d", Locale.US).format(Date())
    }
    val todayFullLabel = remember {
        SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US).format(Date())
    }
    val isLateNight = remember {
        isNightOwlHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    }
    val nightOwlPreview = remember { androidx.compose.runtime.mutableStateOf(false) }
    val nightOwlDismissed = remember { androidx.compose.runtime.mutableStateOf(false) }
    val dateTapCount = remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val lastDateTapMs = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    val showNightOwl = (isLateNight && !nightOwlDismissed.value) || nightOwlPreview.value

    val onMastheadDateTap = {
        val now = System.currentTimeMillis()
        if (now - lastDateTapMs.longValue > 1_200L) {
            dateTapCount.intValue = 1
        } else {
            dateTapCount.intValue += 1
        }
        lastDateTapMs.longValue = now
        if (dateTapCount.intValue >= 3) {
            dateTapCount.intValue = 0
            nightOwlDismissed.value = false
            nightOwlPreview.value = !nightOwlPreview.value
        }
    }

    val newCount = remember(stories) { stories.count { it.status == "NEW" } }
    val sigCount = remember(stories) { stories.count { it.hotScore >= 90 } }
    val updCount = remember(stories) { stories.count { it.status == "UPDATED" } }
    val brkCount = remember(stories) { stories.count { it.breaking || it.status == "BREAKING" } }

    val totalMatching = remember(stories, activeFilter) {
        FeedPaginationHelper.countUniqueMatching(stories, activeFilter)
    }

    // Strictly unique paginated Signal feed: initial batch up to 20 stories, zero duplicates
    val pagedStories = remember(stories, activeFilter, pagination.visibleLimit) {
        FeedPaginationHelper.takeUniquePage(stories, activeFilter, pagination.visibleLimit)
    }

    val hero = pagedStories.firstOrNull()
    val feedRest = remember(pagedStories) {
        if (pagedStories.size > 1) pagedStories.drop(1) else emptyList()
    }

    val filters = remember {
        listOf(
            "all" to "All",
            "unread" to "Unread",
            "launch" to "Launches",
            "huggingface" to "Models",
            "github" to "GitHub",
            "papers" to "Papers",
            "news" to "Industry",
        )
    }

    val canLoadMore = !pagination.endReached || pagedStories.size < totalMatching

    NoirPullToRefreshContainer(
        refreshState = refreshState,
        onRefresh = onRefresh,
        onDismissStatus = onDismissRefresh,
        refreshLabel = "Syncing brief",
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = NoirLayout.maxFeedWidth),
                contentPadding = PaddingValues(
                    start = if (isMinimal) NoirSpacing.minimalHorizontal else NoirSpacing.pageHorizontal,
                    end = if (isMinimal) NoirSpacing.minimalHorizontal else NoirSpacing.pageHorizontal,
                    top = if (isMinimal) NoirSpacing.lg else NoirSpacing.md,
                    bottom = bottomClearance,
                ),
                verticalArrangement = Arrangement.spacedBy(if (isMinimal) NoirSpacing.xs else NoirSpacing.md),
            ) {
                // 01 · Editorial Masthead (Minimal vs classic Editorial)
                item(key = "masthead", contentType = "masthead") {
                    if (isMinimal) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (palette.isChromatic) {
                                Text(
                                    "NIGHT DRIVE · EDITION",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                    color = palette.joyrideViolet,
                                )
                            }
                            Text(
                                text = todayLabel,
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp, lineHeight = 35.sp),
                                color = palette.textPrimary,
                                modifier = Modifier.clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null,
                                    onClick = onMastheadDateTap,
                                ),
                            )
                            Text(
                                text = "$totalMatching signals · $brkCount breaking · $newCount new",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                            )
                            Spacer(Modifier.height(NoirSpacing.xxs))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    if (palette.isChromatic) "NIGHT DRIVE · INTELLIGENCE BRIEF" else "YOUR INTELLIGENCE BRIEF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentPrimary,
                                )
                                Text(
                                    lastSyncLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                            Text(
                                text = todayFullLabel,
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 27.sp, lineHeight = 32.sp),
                                color = palette.textPrimary,
                                modifier = Modifier.clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null,
                                    onClick = onMastheadDateTap,
                                ),
                            )
                            Text(
                                text = "Curated launches, open-weight models, repositories, and verified research.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                            )
                            Spacer(Modifier.height(NoirSpacing.xxs))
                            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = NoirSpacing.xs),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                MastheadCounter("New", newCount, palette.semanticCyan)
                                MastheadCounter("Significant", sigCount, palette.semanticGold)
                                MastheadCounter("Updated", updCount, palette.semanticSilver)
                                MastheadCounter("Breaking", brkCount, palette.semanticCrimson)
                            }
                        }
                    }
                }

                // Easter Egg #6 · Hello Nightowl (auto 00:00–03:59 AM or 3 rapid taps on date)
                if (showNightOwl) {
                    item(key = "nightowl-greeting", contentType = "nightowl") {
                        NightOwlGreetingCard(
                            onDismiss = {
                                nightOwlPreview.value = false
                                nightOwlDismissed.value = true
                            },
                        )
                    }
                }

                // Compact Source Filter Strip
                item(key = "filters", contentType = "filters") {
                    if (isMinimal) {
                        Column {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(NoirSpacing.md)) {
                                items(filters, key = { it.first }) { (key, label) ->
                                    val selected = activeFilter == key
                                    Column(
                                        modifier = Modifier
                                            .clickable { onSelectFilter(key) }
                                            .padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            ),
                                            color = if (selected) palette.textPrimary else palette.textSecondary,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(if (selected) 18.dp else 0.dp)
                                                .height(1.5.dp)
                                                .background(if (selected) palette.accentPrimary else Color.Transparent),
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider.copy(alpha = 0.55f))
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
                            items(filters, key = { it.first }) { (key, label) ->
                                NoirFilterPill(
                                    label = label,
                                    selected = activeFilter == key,
                                    onClick = { onSelectFilter(key) },
                                )
                            }
                        }
                    }
                }

                if (stories.isEmpty()) {
                    item(key = "skeleton", contentType = "skeleton") { EditorialLoadingSkeleton() }
                } else if (pagedStories.isEmpty()) {
                    item(key = "empty", contentType = "empty") {
                        EditorialEmptyState(
                            title = "No matching signals",
                            subtitle = "Switch filters or pull down to fetch the latest intelligence batch.",
                            actionLabel = "Show All Sources",
                            onAction = { onSelectFilter("all") },
                        )
                    }
                } else {
                    // 02 · Featured Lead Intelligence Story
                    if (hero != null) {
                        item(key = "lead-${hero.id}", contentType = if (isMinimal) "min_lead" else "lead") {
                            if (isMinimal) {
                                MinimalStoryRow(
                                    story = hero,
                                    isLead = true,
                                    onOpen = { onOpenStory(hero) },
                                    onToggleSave = { onToggleSave(hero) },
                                )
                            } else {
                                FeaturedIntelligenceCard(
                                    story = hero,
                                    onOpen = { onOpenStory(hero) },
                                    onToggleSave = { onToggleSave(hero) },
                                    onShare = { PlatformUtils.shareText(context, hero.title, "${hero.title}\n${hero.url}") },
                                )
                            }
                        }
                    }

                    // Compact Power Index Snapshot (Editorial mode only; hidden in calm Minimal mode)
                    if (!isMinimal && topModels.isNotEmpty() && activeFilter == "all") {
                        item(key = "power-index-snapshot", contentType = "power_index") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenRankings),
                                shape = RoundedCornerShape(NoirRadius.card),
                                color = palette.bgSurface,
                                border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                            ) {
                                Column(modifier = Modifier.padding(NoirSpacing.md), verticalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "POWER INDEX LEADERS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accentPrimary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(
                                            onClick = onOpenRankings,
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                        ) {
                                            Text("Full Index", style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                                            Spacer(Modifier.width(3.dp))
                                            Icon(NoirIcons.ArrowForward, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                    topModels.take(3).forEachIndexed { idx, m ->
                                        if (idx > 0) HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                "0${idx + 1}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (idx == 0) palette.accentPrimary else palette.textSecondary,
                                                modifier = Modifier.width(28.dp),
                                            )
                                            Text(
                                                m.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.textPrimary,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                "%.0f".format(m.primaryMetric),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = palette.accentPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 03 · Paginated Signal Feed (Up to 20 unique stories initially)
                    if (feedRest.isNotEmpty()) {
                        if (!isMinimal) {
                            item(key = "signal-header", contentType = "section_header") {
                                SectionHeader(
                                    eyebrow = "Signal Feed · Batch ${pagination.remotePageLoaded}",
                                    title = "The Signal",
                                    trailing = {
                                        Text(
                                            "${pagedStories.size} of $totalMatching",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                        )
                                    },
                                )
                            }
                        }

                        itemsIndexed(
                            items = feedRest,
                            key = { _, story -> story.id },
                            contentType = { _, story -> if (isMinimal) "min_row" else story.source },
                        ) { _, story ->
                            if (isMinimal) {
                                MinimalStoryRow(
                                    story = story,
                                    isLead = false,
                                    onOpen = { onOpenStory(story) },
                                    onToggleSave = { onToggleSave(story) },
                                )
                            } else {
                                EditorialSignalFeedCard(
                                    story = story,
                                    isLead = false,
                                    onOpen = { onOpenStory(story) },
                                    onToggleSave = { onToggleSave(story) },
                                    onShare = { PlatformUtils.shareText(context, story.title, "${story.title}\n${story.url}") },
                                    onReadOriginal = { PlatformUtils.openExternalUrl(context, story.url) },
                                )
                            }
                        }
                    }

                    // 04 · Paginated Load More Footer (Progress + Loading + Error/Retry + End-of-Feed)
                    item(key = "load-more-footer", contentType = "footer") {
                        LoadMoreFooter(
                            shownCount = pagedStories.size,
                            totalCached = totalMatching,
                            isLoadingMore = pagination.isLoadingMore,
                            errorMessage = pagination.loadMoreError,
                            canLoadMore = canLoadMore,
                            onLoadMore = onLoadMore,
                        )
                    }

                    // Theme-aware Audio Briefing Card (Editorial mode only for cleaner Minimal scroll)
                    if (!isMinimal) {
                        item(key = "audio-briefing-card", contentType = "briefing_promo") {
                        val cardBorder = if (palette.isChromatic) {
                            BorderStroke(
                                NoirStroke.thin,
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(palette.joyrideViolet.copy(alpha = 0.72f), palette.joyrideCyan.copy(alpha = 0.55f)),
                                ),
                            )
                        } else {
                            BorderStroke(NoirStroke.hairline, palette.accentPrimary.copy(alpha = 0.40f))
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenBriefing),
                            shape = RoundedCornerShape(NoirRadius.card),
                            color = if (palette.isLight) palette.bgSurface else palette.bgElevated,
                            border = cardBorder,
                        ) {
                            Row(
                                modifier = Modifier.padding(NoirSpacing.lg),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "AUDIO INTELLIGENCE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accentPrimary,
                                    )
                                    Text(
                                        "Executive Briefing",
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        "2, 5, or 10-minute edition via native Media3 audio.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                    )
                                }
                                Spacer(Modifier.width(NoirSpacing.sm))
                                Button(
                                    onClick = onOpenBriefing,
                                    shape = RoundedCornerShape(NoirRadius.control),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary, contentColor = palette.accentFg),
                                ) {
                                    Icon(NoirIcons.Play, contentDescription = "Open Briefing", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadMoreFooter(
    shownCount: Int,
    totalCached: Int,
    isLoadingMore: Boolean,
    errorMessage: String?,
    canLoadMore: Boolean,
    onLoadMore: () -> Unit,
) {
    val palette = NoirTheme.palette
    val progress = if (totalCached > 0) (shownCount.toFloat() / totalCached.toFloat()).coerceIn(0f, 1f) else 1f

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NoirRadius.card),
        color = palette.bgSurface,
        border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(NoirSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NoirSpacing.xs),
        ) {
            Text(
                text = "SHOWING $shownCount OF $totalCached UNIQUE SIGNALS",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(NoirRadius.pill)),
                color = palette.accentPrimary,
                trackColor = palette.bgSurface2,
            )
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.semanticCrimson,
                )
            }
            when {
                isLoadingMore -> {
                    Row(
                        modifier = Modifier.padding(top = NoirSpacing.xxs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        NoirIncomingWaveIndicator()
                        Text(
                            "Fetching next intelligence batch…",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                        )
                    }
                }
                errorMessage != null -> {
                    OutlinedButton(
                        onClick = onLoadMore,
                        shape = RoundedCornerShape(NoirRadius.control),
                        border = BorderStroke(NoirStroke.hairline, palette.semanticCrimson.copy(alpha = 0.6f)),
                    ) {
                        Icon(NoirIcons.Refresh, contentDescription = null, modifier = Modifier.size(15.dp), tint = palette.semanticCrimson)
                        Spacer(Modifier.width(6.dp))
                        Text("Retry Load More", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                    }
                }
                canLoadMore -> {
                    OutlinedButton(
                        onClick = onLoadMore,
                        shape = RoundedCornerShape(NoirRadius.control),
                        border = BorderStroke(NoirStroke.thin, palette.accentPrimary.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(NoirIcons.ChevronDown, contentDescription = null, modifier = Modifier.size(17.dp), tint = palette.accentPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Load More Stories",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.accentPrimary,
                        )
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.padding(top = NoirSpacing.xxs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        NoirBrandEmblem(color = palette.textSecondary.copy(alpha = 0.5f), modifier = Modifier.size(12.dp))
                        Text("End of verified feed — pull down to refresh", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun MastheadCounter(
    label: String,
    count: Int,
    accent: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = count.toString().padStart(2, '0'),
            style = MaterialTheme.typography.headlineMedium,
            color = if (count > 0) accent else NoirTheme.palette.textSecondary,
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = NoirTheme.palette.textSecondary)
    }
}

/**
 * Editorial Load-More typing indicator: 3 compact geometric diamonds pulsing sequentially
 * in a restrained horizontal wave (accent leading, muted silver trailing). Honors reduced motion.
 */
@Composable
private fun NoirIncomingWaveIndicator() {
    val palette = NoirTheme.palette
    val reducedMotion = NoirTheme.reducedMotion
    val phase = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "noir_load_more_wave")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "wave_phase",
        )
        value
    }

    Row(
        modifier = Modifier.semantics { contentDescription = "Loading more stories" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        repeat(3) { index ->
            val distance = kotlin.math.abs(phase - index).let { d -> minOf(d, 3f - d) }
            val energy = if (reducedMotion) (if (index == 0) 0.9f else 0.45f) else (1f - (distance / 1.15f)).coerceIn(0f, 1f)
            val color = if (energy > 0.55f) palette.accentPrimary else palette.textMuted
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .graphicsLayer {
                        rotationZ = 45f
                        val scale = 0.78f + (0.38f * energy)
                        scaleX = scale
                        scaleY = scale
                        alpha = 0.35f + (0.65f * energy)
                        translationY = -2.2f * energy
                    }
                    .background(color, RoundedCornerShape(1.dp)),
            )
        }
    }
}
