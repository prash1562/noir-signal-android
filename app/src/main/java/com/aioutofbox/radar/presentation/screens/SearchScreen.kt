package com.aioutofbox.radar.presentation.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.presentation.components.EditorialStoryCard
import com.aioutofbox.radar.presentation.components.MinimalStoryRow
import com.aioutofbox.radar.presentation.theme.NoirIcons
import com.aioutofbox.radar.presentation.theme.NoirLayout
import com.aioutofbox.radar.presentation.theme.NoirStroke
import com.aioutofbox.radar.presentation.theme.NoirTheme

@Composable
fun SearchScreen(
    query: String,
    results: List<Story>,
    searchHistory: List<String> = emptyList(),
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit = {},
    onSelectHistory: (String) -> Unit = onQueryChange,
    onRemoveHistory: (String) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onOpenStory: (Story) -> Unit,
    onToggleSave: (Story) -> Unit,
    onBack: () -> Unit,
) {
    val palette = NoirTheme.palette
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(NoirIcons.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search repos, models, papers, launches...", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(NoirIcons.Search, contentDescription = null, tint = palette.accentPrimary) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(NoirIcons.Close, contentDescription = "Clear search", tint = palette.textMuted)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        onSubmitSearch(query)
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    },
                ),
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accentPrimary,
                    unfocusedBorderColor = palette.borderSubtle,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                ),
            )
        }

        if (palette.isChromatic) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                palette.joyrideViolet.copy(alpha = 0.65f),
                                palette.joyrideCyan.copy(alpha = 0.55f),
                                palette.joyrideCoral.copy(alpha = 0.45f),
                            ),
                        ),
                    ),
            )
        } else {
            HorizontalDivider(
                thickness = NoirStroke.hairline,
                color = palette.divider,
            )
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = NoirLayout.maxFeedWidth),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(if (query.isBlank() && searchHistory.isNotEmpty()) 0.dp else 12.dp),
            ) {
                if (query.isBlank()) {
                    if (searchHistory.isNotEmpty()) {
                        item(key = "history-header", contentType = "history_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "RECENT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                                TextButton(
                                    onClick = onClearHistory,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "Clear",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accentPrimary,
                                    )
                                }
                            }
                        }

                        items(
                            items = searchHistory,
                            key = { "hist-$it" },
                            contentType = { "history_row" },
                        ) { item ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelectHistory(item)
                                            keyboardController?.hide()
                                            focusManager.clearFocus()
                                        }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = NoirIcons.Clock,
                                        contentDescription = null,
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = item,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { onRemoveHistory(item) },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            imageVector = NoirIcons.Close,
                                            contentDescription = "Remove $item from history",
                                            tint = palette.textMuted,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    thickness = NoirStroke.hairline,
                                    color = palette.divider,
                                )
                            }
                        }

                        item(key = "offline-note-after-history", contentType = "note") {
                            Text(
                                text = "Local Room search works offline. Up to 7 recent searches are stored on-device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                                modifier = Modifier.padding(top = 16.dp),
                            )
                        }
                    } else {
                        item(key = "offline-note-empty", contentType = "note") {
                            Text(
                                "Search queries your local Room intelligence database instantly (offline supported).",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                } else if (results.isEmpty()) {
                    item(key = "search-empty", contentType = "empty") {
                        Text(
                            "No cached stories matched \"$query\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                        )
                    }
                } else {
                    items(results, key = { it.id }, contentType = { "search_story" }) { story ->
                        if (NoirTheme.isMinimal) {
                            MinimalStoryRow(
                                story = story,
                                isLead = false,
                                onOpen = { onOpenStory(story) },
                                onToggleSave = { onToggleSave(story) },
                            )
                        } else {
                            EditorialStoryCard(
                                story = story,
                                onOpen = { onOpenStory(story) },
                                onToggleSave = { onToggleSave(story) },
                            )
                        }
                    }
                }
            }
        }
    }
}
