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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aioutofbox.radar.domain.engine.BriefingSection
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.platform.audio.BriefingAudioState
import com.aioutofbox.radar.platform.audio.KittenVoiceState
import com.aioutofbox.radar.platform.util.PlatformUtils
import com.aioutofbox.radar.presentation.components.KittenVoiceCard
import com.aioutofbox.radar.presentation.components.StatusPill
import com.aioutofbox.radar.presentation.theme.NoirTheme
import com.aioutofbox.radar.presentation.theme.NoirIcons

@Composable
fun BriefingScreen(
    sections: List<BriefingSection>,
    durationMinutes: Int,
    audioState: BriefingAudioState,
    onSelectDuration: (Int) -> Unit,
    onPlayQueue: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Float) -> Unit,
    onCycleSpeed: () -> Unit,
    onPlayStory: (Story) -> Unit,
    onOpenStory: (Story) -> Unit,
    onBack: () -> Unit,
    voiceState: KittenVoiceState = KittenVoiceState(),
    activeVoiceEngine: String = "kitten",
    selectedVoiceKey: String = "eleanor",
    onDownloadVoice: () -> Unit = {},
    onCancelVoiceDownload: () -> Unit = {},
    onDeleteVoice: () -> Unit = {},
    onSelectKittenVoice: (String) -> Unit = {},
    onSelectSystemVoice: () -> Unit = {},
) {
    val palette = NoirTheme.palette
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        com.aioutofbox.radar.presentation.components.NoirSubScreenTopBar(
            title = "NOIR BRIEFING",
            subtitle = "$durationMinutes-minute audio edition",
            onBack = onBack,
            trailing = {
                IconButton(onClick = {
                    val summary = sections.joinToString("\n\n") { sec ->
                        "${sec.number}. ${sec.title}\n" + sec.stories.joinToString("\n") { "• ${it.title}" }
                    }
                    PlatformUtils.shareText(context, "NOIR Briefing ($durationMinutes-min)", summary)
                }) {
                    Icon(NoirIcons.Share, contentDescription = "Share briefing", tint = palette.textMuted)
                }
            },
        )

        val isMinimal = NoirTheme.isMinimal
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
            verticalArrangement = Arrangement.spacedBy(if (isMinimal) 20.dp else 16.dp),
        ) {
            // Theme-aware Editorial Cover (no hardcoded cream block in dark / JOYRIDE modes)
            item {
                val coverBorder = if (palette.isChromatic) {
                    BorderStroke(
                        1.dp,
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(palette.joyrideViolet.copy(alpha = 0.78f), palette.joyrideCyan.copy(alpha = 0.6f), palette.joyrideCoral.copy(alpha = 0.55f)),
                        ),
                    )
                } else {
                    BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.42f))
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(com.aioutofbox.radar.presentation.theme.NoirRadius.modal),
                    color = if (palette.isLight) Color(0xFFF3F0E9) else palette.bgElevated,
                    border = coverBorder,
                ) {
                    Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (palette.isChromatic) "NIGHT DRIVE · BRIEFING EDITION" else "NOIR BRIEFING — YOUR WORLD INTELLIGENCE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accentPrimary,
                        )
                        HorizontalDivider(color = palette.divider)
                        Text("Executive Intelligence Edition", style = MaterialTheme.typography.displayMedium, color = palette.textPrimary)
                        Text("Everything important. Grounded in real sources.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 5, 10).forEach { mins ->
                                com.aioutofbox.radar.presentation.components.NoirFilterPill(
                                    label = "$mins-Min",
                                    selected = durationMinutes == mins,
                                    onClick = { onSelectDuration(mins) },
                                )
                            }
                        }
                    }
                }
            }

            // On-demand Kitten TTS 2 Pico (Eleanor) voice control card
            item {
                KittenVoiceCard(
                    voiceState = voiceState,
                    activeEngine = activeVoiceEngine,
                    selectedVoiceKey = selectedVoiceKey,
                    onDownload = onDownloadVoice,
                    onCancelDownload = onCancelVoiceDownload,
                    onDelete = onDeleteVoice,
                    onSelectKittenVoice = onSelectKittenVoice,
                    onSelectSystemVoice = onSelectSystemVoice,
                    compact = true,
                )
            }

            // Native Media3 Audio Player Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(com.aioutofbox.radar.presentation.theme.NoirRadius.surface),
                    color = palette.bgSurface,
                    border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.4f)),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "MEDIA3 · ${audioState.activeVoiceLabel.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    audioState.currentTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = palette.bgSurface2,
                                modifier = Modifier.clickable(onClick = onCycleSpeed),
                            ) {
                                Text(
                                    "${audioState.speed}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }

                        if (audioState.error != null) {
                            Text(audioState.error, style = MaterialTheme.typography.bodySmall, color = palette.error)
                        }

                        Column {
                            Slider(
                                value = audioState.progress,
                                onValueChange = onSeek,
                                colors = SliderDefaults.colors(
                                    thumbColor = palette.accentPrimary,
                                    activeTrackColor = palette.accentPrimary,
                                    inactiveTrackColor = palette.bgSurface2,
                                ),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    com.aioutofbox.radar.presentation.components.formatAudioTimeMs(audioState.positionMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                                Text(
                                    com.aioutofbox.radar.presentation.components.formatAudioTimeMs(audioState.durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = onPrev) {
                                Icon(NoirIcons.SkipPrev, contentDescription = "Previous story", tint = palette.textMuted)
                            }
                            Button(
                                onClick = {
                                    if (audioState.queueSize == 0) onPlayQueue() else onTogglePlayPause()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary, contentColor = palette.accentFg),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                if (audioState.isSynthesizing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.accentFg)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Preparing", style = MaterialTheme.typography.labelMedium)
                                } else {
                                    Icon(
                                        if (audioState.isPlaying) NoirIcons.Pause else NoirIcons.Play,
                                        contentDescription = if (audioState.isPlaying) "Pause" else "Play",
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (audioState.isPlaying) "Pause" else "Play", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            IconButton(onClick = onNext) {
                                Icon(NoirIcons.SkipNext, contentDescription = "Next story", tint = palette.textMuted)
                            }
                        }
                    }
                }
            }

            // 7 Editorial Briefing Sections
            items(sections, key = { it.number }) { sec ->
                if (isMinimal) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(sec.number, style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                            Text(sec.title, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                        }
                        Text(sec.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        sec.stories.forEach { st ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenStory(st) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(st.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 2)
                                    Text(st.publisher.substringBefore('·').trim(), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                }
                                IconButton(onClick = { onPlayStory(st) }) {
                                    Icon(NoirIcons.Play, contentDescription = "Listen to story", tint = palette.accentPrimary)
                                }
                            }
                        }
                        HorizontalDivider(color = palette.divider.copy(alpha = 0.55f))
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(com.aioutofbox.radar.presentation.theme.NoirRadius.surface),
                        color = palette.bgSurface,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(sec.number, palette.activeBg, palette.accentPrimary)
                                Text(sec.title, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                            }
                            Text(sec.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            HorizontalDivider(color = palette.divider)
                            sec.stories.forEach { st ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenStory(st) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(st.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 2)
                                        Text(st.publisher.substringBefore('·').trim(), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    }
                                    IconButton(onClick = { onPlayStory(st) }) {
                                        Icon(NoirIcons.Play, contentDescription = "Listen to story", tint = palette.accentPrimary)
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
}
