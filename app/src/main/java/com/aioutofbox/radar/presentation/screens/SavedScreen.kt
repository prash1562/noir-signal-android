package com.aioutofbox.radar.presentation.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.presentation.components.EditorialEmptyState
import com.aioutofbox.radar.presentation.components.NoirFilterPill
import com.aioutofbox.radar.presentation.components.NoirPullToRefreshContainer
import com.aioutofbox.radar.presentation.components.RefreshUiState
import com.aioutofbox.radar.presentation.components.StatusPill
import com.aioutofbox.radar.presentation.theme.NoirLayout
import com.aioutofbox.radar.presentation.theme.NoirRadius
import com.aioutofbox.radar.presentation.theme.NoirSpacing
import com.aioutofbox.radar.presentation.theme.NoirStroke
import com.aioutofbox.radar.presentation.theme.NoirTheme
import com.aioutofbox.radar.presentation.theme.NoirIcons

@Composable
fun SavedScreen(
    savedStories: List<Story>,
    refreshState: RefreshUiState = RefreshUiState(),
    listState: LazyListState = rememberLazyListState(),
    bottomClearance: androidx.compose.ui.unit.Dp = NoirSpacing.dockBottomClearance,
    onRefresh: () -> Unit = {},
    onDismissRefresh: () -> Unit = {},
    onOpenStory: (Story) -> Unit,
    onToggleSave: (Story) -> Unit,
    onUpdateNote: (String, String) -> Unit,
) {
    val palette = NoirTheme.palette
    val isMinimal = NoirTheme.isMinimal
    val categories = remember { listOf("All", "Articles", "Models", "Research", "Repositories") }
    val sorts = remember { listOf("Newest", "Oldest", "Title") }
    val readFilters = remember { listOf("All", "Unread", "Read") }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedSort by remember { mutableStateOf("Newest") }
    var readFilter by remember { mutableStateOf("All") }

    val filtered = remember(savedStories, searchQuery, selectedCategory, selectedSort, readFilter) {
        val byCat = savedStories.filter { st ->
            when (selectedCategory) {
                "Models" -> st.source == "huggingface" || st.source == "launch"
                "Research" -> st.source == "papers"
                "Repositories" -> st.source == "github"
                "Articles" -> st.source == "news"
                else -> true
            }
        }
        val byRead = byCat.filter { st ->
            when (readFilter) {
                "Unread" -> !st.isRead
                "Read" -> st.isRead
                else -> true
            }
        }
        val byQuery = if (searchQuery.isBlank()) byRead else byRead.filter {
            it.title.contains(searchQuery, true) || it.summary.contains(searchQuery, true) || it.savedNote.contains(searchQuery, true)
        }
        when (selectedSort) {
            "Oldest" -> byQuery.sortedBy { it.savedAt }
            "Title" -> byQuery.sortedBy { it.title.lowercase() }
            else -> byQuery.sortedByDescending { it.savedAt }
        }
    }

    NoirPullToRefreshContainer(
        refreshState = refreshState,
        onRefresh = onRefresh,
        onDismissStatus = onDismissRefresh,
        refreshLabel = "Syncing archive",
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
                verticalArrangement = Arrangement.spacedBy(if (isMinimal) NoirSpacing.xs else NoirSpacing.sm),
            ) {
                item(key = "saved-header", contentType = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(NoirSpacing.xxs)) {
                        if (!isMinimal) {
                            Text("PERSONAL ARCHIVE", style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                        }
                        Text(if (isMinimal) "Saved" else "Saved Intelligence", style = MaterialTheme.typography.displayMedium, color = palette.textPrimary)
                        Text("${savedStories.size} bookmarked · stored offline", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        Spacer(Modifier.height(NoirSpacing.xxs))
                        if (!isMinimal) {
                            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                        }
                    }
                }

                // Compact Search + single unified horizontal filter/read/sort strip
                item(key = "saved-controls", contentType = "controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search saved stories & notes...", style = MaterialTheme.typography.bodySmall) },
                            leadingIcon = { Icon(NoirIcons.Search, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(NoirIcons.Close, contentDescription = "Clear search", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(if (isMinimal) NoirRadius.pill else NoirRadius.control),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accentPrimary,
                                unfocusedBorderColor = if (isMinimal) palette.divider else palette.borderSubtle,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary,
                            ),
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            items(categories, key = { "cat_$it" }) { cat ->
                                NoirFilterPill(
                                    label = cat,
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                )
                            }
                            item(key = "read-cycle") {
                                NoirFilterPill(
                                    label = if (readFilter == "All") "Status: All" else readFilter,
                                    selected = readFilter != "All",
                                    onClick = {
                                        val idx = readFilters.indexOf(readFilter)
                                        readFilter = readFilters[(idx + 1) % readFilters.size]
                                    },
                                )
                            }
                            item(key = "sort-cycle") {
                                NoirFilterPill(
                                    label = "Sort: $selectedSort",
                                    selected = selectedSort != "Newest",
                                    onClick = {
                                        val idx = sorts.indexOf(selectedSort)
                                        selectedSort = sorts[(idx + 1) % sorts.size]
                                    },
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item(key = "saved-empty", contentType = "empty") {
                        EditorialEmptyState(
                            title = if (savedStories.isEmpty()) "Your archive is empty" else "No matching saved items",
                            subtitle = if (savedStories.isEmpty()) "Save articles, models, repositories, or papers for offline reference." else "Try adjusting your search query or filters.",
                        )
                    }
                } else {
                    items(filtered, key = { it.id }, contentType = { if (isMinimal) "min_saved" else "saved" }) { story ->
                        var noteDraft by remember(story.id, story.savedNote) { mutableStateOf(story.savedNote) }
                        var showNoteEditor by remember(story.id) { mutableStateOf(story.savedNote.isNotBlank()) }

                        if (isMinimal) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenStory(story) }
                                    .padding(vertical = NoirSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${story.source.uppercase()} · ${if (story.isRead) "READ" else "UNREAD"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accentPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { onToggleSave(story) }, modifier = Modifier.size(30.dp)) {
                                        Icon(NoirIcons.BookmarkRemove, contentDescription = "Remove from archive", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(story.title, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${story.publisher.substringBefore('·').trim()} · ${story.date}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    Text(
                                        if (showNoteEditor) "Hide note" else if (noteDraft.isBlank()) "Add note" else "Note",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accentPrimary,
                                        modifier = Modifier.clickable { showNoteEditor = !showNoteEditor }.padding(vertical = 4.dp),
                                    )
                                }
                                if (showNoteEditor) {
                                    OutlinedTextField(
                                        value = noteDraft,
                                        onValueChange = {
                                            noteDraft = it
                                            onUpdateNote(story.id, it)
                                        },
                                        placeholder = { Text("Write a personal research note…", style = MaterialTheme.typography.bodySmall) },
                                        shape = RoundedCornerShape(NoirRadius.control),
                                        modifier = Modifier.fillMaxWidth(),
                                        textStyle = MaterialTheme.typography.bodySmall,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = palette.accentPrimary,
                                            unfocusedBorderColor = palette.divider,
                                            focusedTextColor = palette.textPrimary,
                                            unfocusedTextColor = palette.textPrimary,
                                        ),
                                        maxLines = 3,
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider.copy(alpha = 0.55f))
                            }
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable { onOpenStory(story) },
                                shape = RoundedCornerShape(NoirRadius.card),
                                color = palette.bgSurface,
                                border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                            ) {
                                Column(modifier = Modifier.padding(NoirSpacing.md), verticalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
                                        StatusPill(story.source.uppercase(), palette.activeBg, palette.accentPrimary)
                                        StatusPill(if (story.isRead) "READ" else "UNREAD", palette.bgSurface2, palette.textMuted)
                                        Spacer(Modifier.weight(1f))
                                        IconButton(onClick = { onToggleSave(story) }, modifier = Modifier.size(32.dp)) {
                                            Icon(NoirIcons.BookmarkRemove, contentDescription = "Remove from archive", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text(story.title, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${story.publisher.substringBefore('·').trim()} · ${story.date}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                        Text(
                                            if (showNoteEditor) "Hide note" else if (noteDraft.isBlank()) "+ Add note" else "Edit note",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accentPrimary,
                                            modifier = Modifier.clickable { showNoteEditor = !showNoteEditor }.padding(horizontal = 4.dp, vertical = 2.dp),
                                        )
                                    }
                                    if (showNoteEditor) {
                                        OutlinedTextField(
                                            value = noteDraft,
                                            onValueChange = {
                                                noteDraft = it
                                                onUpdateNote(story.id, it)
                                            },
                                            label = { Text("Personal research note", style = MaterialTheme.typography.labelSmall) },
                                            shape = RoundedCornerShape(NoirRadius.control),
                                            modifier = Modifier.fillMaxWidth(),
                                            textStyle = MaterialTheme.typography.bodySmall,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = palette.accentPrimary,
                                                unfocusedBorderColor = palette.borderSubtle,
                                                focusedTextColor = palette.textPrimary,
                                                unfocusedTextColor = palette.textPrimary,
                                            ),
                                            maxLines = 3,
                                        )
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
