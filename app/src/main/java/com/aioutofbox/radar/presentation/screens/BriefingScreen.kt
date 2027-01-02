package com.aioutofbox.radar.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aioutofbox.radar.domain.engine.BriefingSection
import com.aioutofbox.radar.domain.engine.EditorialEngines
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.platform.audio.BriefingAudioState
import com.aioutofbox.radar.platform.audio.KittenVoiceState
import com.aioutofbox.radar.platform.util.PlatformUtils
import com.aioutofbox.radar.presentation.components.EditorialEmptyState
import com.aioutofbox.radar.presentation.components.KittenVoiceCard
import com.aioutofbox.radar.presentation.components.NoirAudioActivityGlyph
import com.aioutofbox.radar.presentation.components.NoirAudioUiHelper
import com.aioutofbox.radar.presentation.components.NoirFilterPill
import com.aioutofbox.radar.presentation.components.NoirSubScreenTopBar
import com.aioutofbox.radar.presentation.components.StatusPill
import com.aioutofbox.radar.presentation.components.formatAudioTimeMs
import com.aioutofbox.radar.presentation.theme.NoirIcons
import com.aioutofbox.radar.presentation.theme.NoirLayout
import com.aioutofbox.radar.presentation.theme.NoirRadius
import com.aioutofbox.radar.presentation.theme.NoirSpacing
import com.aioutofbox.radar.presentation.theme.NoirTheme

@OptIn(ExperimentalLayoutApi::class)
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
    unreadOnly: Boolean = false,
    onToggleUnreadOnly: (Boolean) -> Unit = {},
    onPlaySection: (BriefingSection) -> Unit = {},
) {
    val palette = NoirTheme.palette
    val context = LocalContext.current

    val uniqueStories = remember(sections) { sections.flatMap { it.stories }.distinctBy { it.id } }
    val estDurationLabel = remember(sections) { EditorialEngines.formatBriefingDuration(sections) }
    val unreadCount = remember(uniqueStories) { uniqueStories.count { !it.isRead } }
    val shortVoice = NoirAudioUiHelper.formatVoiceShortName(audioState.activeVoiceLabel).uppercase()
    val playerEyebrow = buildString {
        append("MEDIA3 · ")
        append(shortVoice)
        if (audioState.chunkCount > 1) {
            append(" · PART ${audioState.chunkIndex + 1}/${audioState.chunkCount}")
        }
        if (audioState.queueSize > 1) {
            append(" · ${audioState.queueIndex + 1}/${audioState.queueSize}")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        NoirSubScreenTopBar(
            title = "NOIR BRIEFING",
            subtitle = "${uniqueStories.size} stories · ~$estDurationLabel listen",
            onBack = onBack,
            trailing = {
                IconButton(onClick = {
                    val shareBody = EditorialEngines.buildShareableBriefingText(sections, durationMinutes)
                    PlatformUtils.shareText(context, "NOIR Briefing ($durationMinutes-min)", shareBody)
                }) {
                    Icon(NoirIcons.Share, contentDescription = "Share briefing with links", tint = palette.textMuted)
                }
            },
        )

        val isMinimal = NoirTheme.isMinimal
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = NoirLayout.maxFeedWidth),
                contentPadding = PaddingValues(
                    start = if (isMinimal) NoirSpacing.minimalHorizontal else 16.dp,
                    end = if (isMinimal) NoirSpacing.minimalHorizontal else 16.dp,
                    top = 16.dp,
                    bottom = 32.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(if (isMinimal) 20.dp else 16.dp),
            ) {
                // Theme-aware Editorial Cover with REAL stats, Unread Only filter & direct Play Briefing button
                item {
                    val coverBorder = if (palette.isChromatic) {
                        BorderStroke(
                            1.dp,
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(
                                    palette.joyrideViolet.copy(alpha = 0.78f),
                                    palette.joyrideCyan.copy(alpha = 0.6f),
                                    palette.joyrideCoral.copy(alpha = 0.55f),
                                ),
                            ),
                        )
                    } else {
                        BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.42f))
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(NoirRadius.modal),
                        color = if (palette.isLight) Color(0xFFF3F0E9) else palette.bgElevated,
                        border = coverBorder,
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                if (palette.isChromatic) "NIGHT DRIVE · BRIEFING EDITION" else "NOIR BRIEFING — YOUR WORLD INTELLIGENCE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentPrimary,
                            )
                            HorizontalDivider(color = palette.divider)
                            Text("Executive Intelligence Edition", style = MaterialTheme.typography.displayMedium, color = palette.textPrimary)
                            Text(
                                "${uniqueStories.size} unique stories · ~$estDurationLabel audio · $unreadCount unread",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(2, 5, 10).forEach { mins ->
                                    NoirFilterPill(
                                        label = "$mins-Min",
                                        selected = durationMinutes == mins,
                                        onClick = { onSelectDuration(mins) },
                                    )
                                }
                                NoirFilterPill(
                                    label = "Unread Only",
                                    selected = unreadOnly,
                                    onClick = { onToggleUnreadOnly(!unreadOnly) },
                                )
                            }
                            if (uniqueStories.isNotEmpty()) {
                                Spacer(Modifier.height(2.dp))
                                Button(
                                    onClick = onPlayQueue,
                                    shape = RoundedCornerShape(NoirRadius.control),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accentPrimary,
                                        contentColor = palette.accentFg,
                                    ),
                                ) {
                                    Icon(NoirIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Play $durationMinutes-Min Edition",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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
                        shape = RoundedCornerShape(NoirRadius.surface),
                        color = palette.bgSurface,
                        border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.4f)),
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        playerEyebrow,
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
                                        formatAudioTimeMs(audioState.positionMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                    )
                                    Text(
                                        formatAudioTimeMs(audioState.durationMs),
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
                                    Icon(NoirIcons.SkipPrev, contentDescription = if (audioState.isSingleArticle) "Rewind 10 seconds" else "Previous story", tint = palette.textMuted)
                                }
                                Button(
                                    onClick = {
                                        if (audioState.currentStoryId == null) onPlayQueue() else onTogglePlayPause()
                                    },
                                    enabled = !audioState.isSynthesizing,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary, contentColor = palette.accentFg),
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    NoirAudioActivityGlyph(
                                        isPlaying = audioState.isPlaying,
                                        isPreparing = audioState.isSynthesizing,
                                        tint = palette.accentFg,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        when {
                                            audioState.isSynthesizing -> "Preparing…"
                                            audioState.isPlaying -> "Pause"
                                            audioState.currentStoryId != null -> "Resume"
                                            else -> "Play"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                                IconButton(onClick = onNext) {
                                    Icon(NoirIcons.SkipNext, contentDescription = if (audioState.isSingleArticle) "Forward 10 seconds" else "Next story", tint = palette.textMuted)
                                }
                            }
                        }
                    }
                }

                if (sections.isEmpty()) {
                    item {
                        EditorialEmptyState(
                            title = if (unreadOnly) "All caught up" else "No stories ready",
                            subtitle = if (unreadOnly) "You've read every story in this Briefing window. Toggle Unread Only off to browse the full edition." else "Pull down on Home or Live to sync fresh stories.",
                            actionLabel = if (unreadOnly) "Show All Stories" else null,
                            onAction = if (unreadOnly) ({ onToggleUnreadOnly(false) }) else null,
                        )
                    }
                } else {
                    // Deduplicated Editorial Briefing Sections with Play-Section + Read/Playing states
                    items(sections, key = { it.number }) { sec ->
                        val secMinutes = remember(sec) {
                            EditorialEngines.formatBriefingDuration(listOf(sec))
                        }
                        if (isMinimal) {
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(sec.number, style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                                        Text(sec.title, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                                    }
                                    Text("~$secMinutes", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                    IconButton(onClick = { onPlaySection(sec) }, modifier = Modifier.size(34.dp)) {
                                        Icon(NoirIcons.Play, contentDescription = "Play ${sec.title}", tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(sec.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                sec.stories.forEach { st ->
                                    BriefingStoryRow(
                                        story = st,
                                        isActive = audioState.currentStoryId == st.id,
                                        isPlaying = audioState.currentStoryId == st.id && audioState.isPlaying,
                                        isPreparing = audioState.currentStoryId == st.id && audioState.isSynthesizing,
                                        onOpen = { onOpenStory(st) },
                                        onPlay = { onPlayStory(st) },
                                    )
                                }
                                HorizontalDivider(color = palette.divider.copy(alpha = 0.55f))
                            }
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(NoirRadius.surface),
                                color = palette.bgSurface,
                                border = BorderStroke(1.dp, palette.borderSubtle),
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            StatusPill(sec.number, palette.activeBg, palette.accentPrimary)
                                            Text(sec.title, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Text("~$secMinutes", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                        IconButton(onClick = { onPlaySection(sec) }, modifier = Modifier.size(34.dp)) {
                                            Icon(NoirIcons.Play, contentDescription = "Play ${sec.title}", tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text(sec.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                    HorizontalDivider(color = palette.divider)
                                    sec.stories.forEach { st ->
                                        BriefingStoryRow(
                                            story = st,
                                            isActive = audioState.currentStoryId == st.id,
                                            isPlaying = audioState.currentStoryId == st.id && audioState.isPlaying,
                                            isPreparing = audioState.currentStoryId == st.id && audioState.isSynthesizing,
                                            onOpen = { onOpenStory(st) },
                                            onPlay = { onPlayStory(st) },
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

@Composable
private fun BriefingStoryRow(
    story: Story,
    isActive: Boolean,
    isPlaying: Boolean,
    isPreparing: Boolean,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
) {
    val palette = NoirTheme.palette
    val publisher = story.publisher.substringBefore('·').trim()
    val estSec = remember(story.id, story.summary, story.whyItMatters) {
        EditorialEngines.estimateListenSeconds(story)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                story.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = when {
                    isActive -> palette.accentPrimary
                    story.isRead -> palette.textMuted
                    else -> palette.textPrimary
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                buildString {
                    append(publisher)
                    append(" · ~${estSec}s")
                    if (isPreparing) append(" · PREPARING")
                    else if (isPlaying) append(" · PLAYING")
                    else if (story.isRead) append(" · READ")
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isActive) palette.accentPrimary else palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onPlay) {
            NoirAudioActivityGlyph(
                isPlaying = isPlaying,
                isPreparing = isPreparing,
                tint = palette.accentPrimary,
            )
        }
    }
}
