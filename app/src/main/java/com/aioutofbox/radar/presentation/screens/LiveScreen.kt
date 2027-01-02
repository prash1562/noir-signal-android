package com.aioutofbox.radar.presentation.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aioutofbox.radar.domain.model.SourceHealth
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.platform.util.PlatformUtils
import com.aioutofbox.radar.presentation.components.EditorialEmptyState
import com.aioutofbox.radar.presentation.components.MinimalStoryRow
import com.aioutofbox.radar.presentation.components.NoirFilterPill
import com.aioutofbox.radar.presentation.components.NoirPullToRefreshContainer
import com.aioutofbox.radar.presentation.components.RefreshUiState
import com.aioutofbox.radar.presentation.components.TimelineStoryRow
import com.aioutofbox.radar.presentation.theme.NoirLayout
import com.aioutofbox.radar.presentation.theme.NoirRadius
import com.aioutofbox.radar.presentation.theme.NoirSpacing
import com.aioutofbox.radar.presentation.theme.NoirStroke
import com.aioutofbox.radar.presentation.theme.NoirTheme
import com.aioutofbox.radar.presentation.theme.NoirIcons

@Composable
fun LiveScreen(
    stories: List<Story>,
    sourceHealth: List<SourceHealth>,
    activeFilter: String,
    isSyncing: Boolean,
    refreshState: RefreshUiState = RefreshUiState(),
    refreshScrollToken: Int = 0,
    listState: LazyListState = rememberLazyListState(),
    bottomClearance: androidx.compose.ui.unit.Dp = NoirSpacing.dockBottomClearance,
    onDismissRefresh: () -> Unit = {},
    onSelectFilter: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenStory: (Story) -> Unit,
    onToggleSave: (Story) -> Unit,
    onDismiss: (Story) -> Unit,
    inlineEnrichedMap: Map<String, com.aioutofbox.radar.domain.model.EnrichedIntel> = emptyMap(),
    inlineEnrichingId: String? = null,
    onExpandStory: (Story) -> Unit = {},
) {
    val palette = NoirTheme.palette
    val isMinimal = NoirTheme.isMinimal
    val context = LocalContext.current
    var expandedId by remember { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(refreshScrollToken) {
        if (refreshScrollToken > 0) listState.animateScrollToItem(0)
    }

    val filters = remember {
        listOf(
            "all" to "All",
            "breaking" to "Breaking",
            "new" to "New",
            "updated" to "Updated",
            "papers" to "Research",
            "huggingface" to "Models",
            "github" to "Coding",
            "agents" to "Agents",
        )
    }

    val liveSources = remember(sourceHealth) { sourceHealth.count { it.status == "LIVE" } }
    val breakingCount = remember(stories) { stories.count { it.breaking || it.status == "BREAKING" } }
    val updatedCount = remember(stories) { stories.count { it.status == "UPDATED" } }

    val filtered = remember(stories, activeFilter) {
        when (activeFilter) {
            "all" -> stories
            "breaking" -> stories.filter { it.breaking || it.status == "BREAKING" }
            "new" -> stories.filter { it.status == "NEW" }
            "updated" -> stories.filter { it.status == "UPDATED" }
            "agents" -> stories.filter { it.title.contains("agent", true) || it.summary.contains("agent", true) || it.tags.any { t -> t.contains("agent", true) } }
            else -> stories.filter { it.source == activeFilter }
        }
    }

    NoirPullToRefreshContainer(
        refreshState = refreshState,
        onRefresh = onRefresh,
        onDismissStatus = onDismissRefresh,
        refreshLabel = "Updating wire",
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
                verticalArrangement = if (isMinimal) Arrangement.spacedBy(NoirSpacing.xs) else Arrangement.Top,
            ) {
                // Concise Live Opening
                item(key = "live-header", contentType = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(NoirSpacing.xxs)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (liveSources > 0) palette.semanticGreen else palette.semanticGold),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (isSyncing) "SYNCHRONIZING..." else if (liveSources > 0) "$liveSources/${sourceHealth.size} LIVE" else "CACHED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentPrimary,
                                )
                            }
                            IconButton(onClick = onRefresh, enabled = !isSyncing, modifier = Modifier.size(36.dp)) {
                                Icon(NoirIcons.Refresh, contentDescription = "Refresh live wire", tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            if (isMinimal) "Live Wire" else "LIVE & DEVELOPING",
                            style = MaterialTheme.typography.displayMedium,
                            color = palette.textPrimary,
                        )
                        Text(
                            "$breakingCount breaking · $updatedCount updated",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                        Spacer(Modifier.height(NoirSpacing.xxs))
                        if (!isMinimal) {
                            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                            Spacer(Modifier.height(NoirSpacing.sm))
                        }
                    }
                }

                // Compact Unified Filter Bar
                item(key = "live-filters", contentType = "filters") {
                    Column {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
                            items(filters, key = { it.first }) { (key, label) ->
                                NoirFilterPill(
                                    label = label,
                                    selected = activeFilter == key,
                                    onClick = { onSelectFilter(key) },
                                )
                            }
                        }
                        if (!isMinimal) {
                            Spacer(Modifier.height(NoirSpacing.sm))
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item(key = "live-empty", contentType = "empty") {
                        EditorialEmptyState(
                            title = "No stories in this lane",
                            subtitle = "Pull down to synchronize all live intelligence sources.",
                            actionLabel = "Reset Filter",
                            onAction = { onSelectFilter("all") },
                        )
                    }
                } else {
                    itemsIndexed(
                        items = filtered,
                        key = { _, it -> it.id },
                        contentType = { _, _ -> if (isMinimal) "min_row" else "timeline_row" },
                    ) { index, story ->
                        if (isMinimal) {
                            MinimalStoryRow(
                                story = story,
                                isLead = false,
                                onOpen = { onOpenStory(story) },
                                onToggleSave = { onToggleSave(story) },
                            )
                        } else {
                            TimelineStoryRow(
                                story = story,
                                expanded = expandedId == story.id,
                                isFirst = index == 0,
                                isLast = index == filtered.lastIndex,
                                enriched = inlineEnrichedMap[story.id],
                                isEnriching = inlineEnrichingId == story.id,
                                onToggleExpand = {
                                    val expanding = expandedId != story.id
                                    expandedId = if (expanding) story.id else null
                                    if (expanding) onExpandStory(story)
                                },
                                onOpenFull = { onOpenStory(story) },
                                onReadOriginal = { PlatformUtils.openExternalUrl(context, story.url) },
                                onToggleSave = { onToggleSave(story) },
                            )
                        }
                    }
                }
            }
        }
    }
}
