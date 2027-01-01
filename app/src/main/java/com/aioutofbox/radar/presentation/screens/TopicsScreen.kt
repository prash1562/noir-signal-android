package com.aioutofbox.radar.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aioutofbox.radar.domain.model.ReporterAgent
import com.aioutofbox.radar.domain.model.Topic
import com.aioutofbox.radar.presentation.components.NoirSwitch
import com.aioutofbox.radar.presentation.components.SectionHeader
import com.aioutofbox.radar.presentation.components.StatusPill
import com.aioutofbox.radar.presentation.theme.NoirTheme
import com.aioutofbox.radar.presentation.theme.NoirIcons

@Composable
fun TopicsScreen(
    topics: List<Topic>,
    reporters: List<ReporterAgent>,
    onToggleTopic: (Topic) -> Unit,
    onBack: () -> Unit,
) {
    val palette = NoirTheme.palette

    val isMinimal = NoirTheme.isMinimal
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        com.aioutofbox.radar.presentation.components.NoirSubScreenTopBar(
            title = "TOPICS & AGENTS",
            subtitle = "Personalization & 9 reporter agents",
            onBack = onBack,
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = com.aioutofbox.radar.presentation.theme.NoirLayout.maxFeedWidth),
                contentPadding = PaddingValues(
                    start = if (isMinimal) com.aioutofbox.radar.presentation.theme.NoirSpacing.minimalHorizontal else 16.dp,
                    end = if (isMinimal) com.aioutofbox.radar.presentation.theme.NoirSpacing.minimalHorizontal else 16.dp,
                    top = 16.dp,
                    bottom = 32.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { SectionHeader("PERSONALIZATION", "Followed Topics") }
                items(topics, key = { it.id }) { topic ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(com.aioutofbox.radar.presentation.theme.NoirRadius.surface),
                        color = palette.bgSurface,
                        border = BorderStroke(1.dp, if (topic.isFollowed) palette.accentPrimary.copy(alpha = 0.45f) else palette.borderSubtle),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(topic.name, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                                Text(topic.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            NoirSwitch(checked = topic.isFollowed, onCheckedChange = { onToggleTopic(topic) })
                        }
                    }
                }

                item { SectionHeader("AUTONOMOUS NEWSROOM", "9 Reporter Agents") }
                items(reporters, key = { it.id }) { agent ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(com.aioutofbox.radar.presentation.theme.NoirRadius.surface),
                        color = palette.bgSurface,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            StatusPill(agent.id, palette.activeBg, palette.accentPrimary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(agent.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text("${agent.scope} · ${agent.schedule}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                            StatusPill(agent.status, palette.success.copy(alpha = 0.2f), palette.success)
                        }
                    }
                }
            }
        }
    }
}
