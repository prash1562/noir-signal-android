package com.aioutofbox.radar.presentation.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aioutofbox.radar.domain.model.SourceRef
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.platform.util.PlatformUtils
import com.aioutofbox.radar.presentation.components.AdaptiveStoryThumbnail
import com.aioutofbox.radar.presentation.components.NoirSourceAttribution
import com.aioutofbox.radar.presentation.components.StoryStatusTag
import com.aioutofbox.radar.presentation.theme.NoirLayout
import com.aioutofbox.radar.presentation.theme.NoirRadius
import com.aioutofbox.radar.presentation.theme.NoirSpacing
import com.aioutofbox.radar.presentation.theme.NoirStroke
import com.aioutofbox.radar.presentation.theme.NoirTheme
import com.aioutofbox.radar.presentation.viewmodel.ArticleViewModel
import com.aioutofbox.radar.presentation.theme.NoirIcons

@Composable
fun ArticleDetailScreen(
    onOpenRelated: (Story) -> Unit,
    onBack: () -> Unit,
    onOpenBriefing: () -> Unit = {},
    viewModel: ArticleViewModel = hiltViewModel(),
) {
    val palette = NoirTheme.palette
    val context = LocalContext.current
    val story by viewModel.story.collectAsState()
    val enriched by viewModel.enriched.collectAsState()
    val isEnriching by viewModel.isEnriching.collectAsState()
    val related by viewModel.related.collectAsState()
    val audioState by viewModel.audioState.collectAsState()
    val loadState by viewModel.loadState.collectAsState()

    var showSpecs by remember { mutableStateOf(true) }
    var showSources by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Minimal editorial reader top bar + A-/A+ font-size toggle + reading progress hairline
        val readerListState = androidx.compose.foundation.lazy.rememberLazyListState()
        val fontScales = remember { listOf(0.94f, 1.0f, 1.12f, 1.24f) }
        val fontScaleIdx = remember { androidx.compose.runtime.mutableIntStateOf(1) }
        val textScale = fontScales[fontScaleIdx.intValue]
        val isMinimal = NoirTheme.isMinimal
        val readProgress by remember {
            androidx.compose.runtime.derivedStateOf {
                val layoutInfo = readerListState.layoutInfo
                val total = layoutInfo.totalItemsCount
                if (total <= 1) 0f
                else {
                    val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    ((lastVisible + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)
                }
            }
        }

        com.aioutofbox.radar.presentation.components.NoirSubScreenTopBar(
            title = story?.let { "${it.source.uppercase()} · ${it.publisher.substringBefore('·').trim()}" } ?: "ARTICLE",
            onBack = onBack,
            trailing = {
                TextButton(
                    onClick = { fontScaleIdx.intValue = (fontScaleIdx.intValue + 1) % fontScales.size },
                    modifier = Modifier.padding(end = 2.dp),
                ) {
                    Text(
                        if (textScale >= 1.12f) "A+" else "Aa",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (textScale != 1.0f) palette.accentPrimary else palette.textMuted,
                    )
                }
                story?.let { s ->
                    IconButton(onClick = { viewModel.toggleSave(s) }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            if (s.isSaved) NoirIcons.BookmarkFilled else NoirIcons.Bookmark,
                            contentDescription = if (s.isSaved) "Saved" else "Save",
                            tint = if (s.isSaved) palette.accentPrimary else palette.textMuted,
                        )
                    }
                    IconButton(onClick = { PlatformUtils.shareText(context, s.title, "${s.title}\n${s.summary}\n\n${s.url}") }, modifier = Modifier.size(40.dp)) {
                        Icon(NoirIcons.Share, contentDescription = "Share story", tint = palette.textMuted)
                    }
                }
            },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(palette.bgSurface2.copy(alpha = 0.45f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(readProgress)
                    .height(2.dp)
                    .background(palette.accentPrimary),
            )
        }

        val current = story
        if (loadState is com.aioutofbox.radar.presentation.viewmodel.ArticleLoadState.Unavailable) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(NoirSpacing.lg),
                contentAlignment = Alignment.Center,
            ) {
                com.aioutofbox.radar.presentation.components.EditorialEmptyState(
                    title = "Story Unavailable",
                    subtitle = "This intelligence report has expired, been removed from cache, or could not be found locally.",
                    actionLabel = "Return to Intelligence Feed",
                    onAction = onBack,
                )
            }
            return
        }
        if (current == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.accentPrimary, strokeWidth = 2.dp)
            }
            return
        }

        // Subject-aware framing (Research Paper vs GitHub Repo vs AI Model vs Launch)
        val subjectLabel = enriched?.subjectType ?: when (current.source) {
            "papers" -> "Research Paper"
            "github" -> "Open-Source Repository"
            "huggingface" -> "AI Model Card"
            "launch" -> "Product & Model Launch"
            else -> "Industry Dispatch"
        }

        val confirmedFactRows = buildList {
            add("Source" to current.publisher.substringBefore('·').trim().ifBlank { current.source })
            if (current.date.isNotBlank()) add("Published" to current.date)
            if (current.metaStat.isNotBlank()) add("Metrics" to current.metaStat)
            add("Verification" to current.verificationStatus)
            if (current.sourceRefs.size > 1) add("Corroboration" to "${current.sourceRefs.size} linked sources")
        }

        val effectiveSummary = current.summary.trim().ifBlank { enriched?.intro?.trim().orEmpty() }
        val effectiveWhy = enriched?.whyItMatters?.trim().orEmpty().ifBlank { current.whyItMatters.trim() }
        val effectivePractical = enriched?.practical?.trim().orEmpty()

        val showMiniPlayer = audioState.isPlaying || audioState.isSynthesizing || audioState.currentStoryId != null
        val listenPhase = com.aioutofbox.radar.presentation.components.NoirAudioUiHelper.resolveListenPhase(
            currentStoryId = audioState.currentStoryId,
            storyId = current.id,
            isPlaying = audioState.isPlaying,
            isSynthesizing = audioState.isSynthesizing,
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                state = readerListState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = NoirLayout.maxReadingWidth),
                contentPadding = PaddingValues(
                    start = if (isMinimal) NoirSpacing.minimalHorizontal else NoirSpacing.lg,
                    end = if (isMinimal) NoirSpacing.minimalHorizontal else NoirSpacing.lg,
                    top = NoirSpacing.lg,
                    bottom = if (showMiniPlayer) 108.dp else NoirSpacing.lg,
                ),
                verticalArrangement = Arrangement.spacedBy(if (isMinimal) NoirSpacing.lg else NoirSpacing.md),
            ) {
                // 1–3. Category, source, headline, short intro
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(NoirSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                            StoryStatusTag(current)
                            Text("$subjectLabel · ${current.readTime}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                        Text(
                            current.title,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = (29f * textScale).sp,
                                lineHeight = (35f * textScale).sp,
                            ),
                            color = palette.textPrimary,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            NoirSourceAttribution(
                                story = current,
                                textColor = palette.textSecondary,
                                displayNameOverride = current.publisher.ifBlank { current.source },
                            )
                            if (current.date.isNotBlank()) {
                                Text(
                                    "· ${current.date}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                        if (effectiveSummary.isNotBlank()) {
                            Text(
                                effectiveSummary,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = (15f * textScale).sp,
                                    lineHeight = (25f * textScale).sp,
                                ),
                                color = palette.textMuted,
                            )
                        }
                    }
                }

                // 4. Original source button near the top + Animated 4-state Audio Listen
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(NoirSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (current.url.startsWith("http")) {
                            Button(
                                onClick = { PlatformUtils.openExternalUrl(context, current.url) },
                                shape = RoundedCornerShape(NoirRadius.control),
                                modifier = Modifier.height(40.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary, contentColor = palette.accentFg),
                            ) {
                                Icon(NoirIcons.ExternalLink, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Original Source", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                            }
                        }
                        com.aioutofbox.radar.presentation.components.NoirListenButton(
                            phase = listenPhase,
                            onClick = { viewModel.playAudio(current) },
                        )
                    }
                }

                // 5. Meaningful Hero Visual (16:9 or original image aspect ratio)
                if (current.poster.startsWith("https://")) {
                    item {
                        AdaptiveStoryThumbnail(
                            story = current,
                            shape = RoundedCornerShape(if (isMinimal) NoirRadius.card else NoirRadius.editorialMedia),
                            defaultAspectRatio = 16f / 9f,
                        )
                    }
                }

                // 6. Confirmed Source Facts (right-aligned values for crisp terminal scanning)
                item {
                    ReaderSection("CONFIRMED SOURCE RECORD") {
                        confirmedFactRows.forEachIndexed { idx, (label, value) ->
                            if (idx > 0) HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                Spacer(Modifier.width(NoirSpacing.md))
                                Text(
                                    value,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = palette.textPrimary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // 7–8. Source-Specific Extended Brief (README / Model Card / Abstract / Article / HN)
                if (isEnriching || enriched != null) {
                    val data = enriched
                    val briefHeading = when (data?.subjectType) {
                        "Open-Source Repository" -> "README OVERVIEW"
                        "AI Model Card" -> "MODEL CARD BRIEF"
                        "Research Paper" -> "ABSTRACT & PAPER BRIEF"
                        "Hacker News Discussion" -> "ARTICLE & THREAD BRIEF"
                        "Technical Article" -> "ARTICLE BRIEF"
                        else -> "EXTENDED BRIEF"
                    }
                    val highlightsHeading = when (data?.subjectType) {
                        "Hacker News Discussion" -> "COMMUNITY TAKES"
                        "Open-Source Repository" -> "REPO HIGHLIGHTS"
                        "AI Model Card" -> "MODEL HIGHLIGHTS"
                        "Research Paper" -> "PAPER DETAILS"
                        else -> "KEY HIGHLIGHTS"
                    }
                    val distinctIntro = data?.intro?.trim().orEmpty()
                        .takeIf { it.isNotBlank() && com.aioutofbox.radar.data.remote.ArticleExtractor.isDistinctFromSummary(it, current.summary) }

                    item {
                        ReaderSection(briefHeading) {
                            if (isEnriching) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 1.5.dp, color = palette.accentPrimary)
                                    Text("Fetching extended details from source…", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                }
                            } else if (data != null) {
                                Text(
                                    "Source: ${data.sourceName} · Fetched ${data.fetchedAt}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                                if (distinctIntro != null) {
                                    val paragraphs = distinctIntro.split(Regex("""\n\n+""")).filter { it.isNotBlank() }
                                    paragraphs.forEachIndexed { idx, para ->
                                        Spacer(Modifier.height(if (idx == 0) NoirSpacing.xs else 6.dp))
                                        Text(
                                            para.trim(),
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontSize = (15f * textScale).sp,
                                                lineHeight = (24f * textScale).sp,
                                            ),
                                            color = palette.textPrimary,
                                        )
                                    }
                                }
                                if (data.highlights.isNotEmpty()) {
                                    Spacer(Modifier.height(NoirSpacing.sm))
                                    Text(
                                        highlightsHeading,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accentPrimary,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    data.highlights.forEach { hl ->
                                        Text(
                                            "— $hl",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = (14f * textScale).sp,
                                                lineHeight = (21f * textScale).sp,
                                            ),
                                            color = palette.textPrimary,
                                        )
                                    }
                                }
                                if (data.latestDev.isNotBlank()) {
                                    Spacer(Modifier.height(NoirSpacing.xs))
                                    Text(data.latestDev, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                                }
                            }
                        }
                    }
                }

                // 9. Tailored Technical Details (Expandable)
                if (enriched != null && enriched!!.specs.isNotEmpty()) {
                    item {
                        ExpandableReaderCard(
                            title = "${subjectLabel.uppercase()} SPECIFICATIONS",
                            expanded = showSpecs,
                            onToggle = { showSpecs = !showSpecs },
                        ) {
                            enriched!!.specs.forEachIndexed { idx, spec ->
                                if (idx > 0) HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = NoirSpacing.xs),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Text(spec.label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    Spacer(Modifier.width(NoirSpacing.md))
                                    Text(
                                        spec.value,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }

                // 10. Source-specific context & documentation links ONLY if non-blank (zero boilerplate)
                if (effectiveWhy.isNotBlank() || effectivePractical.isNotBlank()) {
                    item {
                        ReaderSection("CONTEXT & NOTES") {
                            if (effectiveWhy.isNotBlank()) {
                                Text(effectiveWhy, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                            }
                            if (effectivePractical.isNotBlank()) {
                                if (effectiveWhy.isNotBlank()) Spacer(Modifier.height(NoirSpacing.xs))
                                Text(effectivePractical, style = MaterialTheme.typography.bodyMedium, color = palette.accentPrimary)
                            }
                        }
                    }
                }

                // 11. Recorded Update History (only when updates exist)
                if (current.updateHistory.isNotEmpty()) {
                    item {
                        ReaderSection("UPDATE TIMELINE (${current.updateHistory.size})") {
                            current.updateHistory.forEachIndexed { idx, u ->
                                if (idx > 0) HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                                Column(modifier = Modifier.padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(u.atIso, style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                                    Text(u.note, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }

                // 13. Sources and References
                item {
                    val refs = current.sourceRefs.ifEmpty {
                        listOf(SourceRef(current.publisher, current.url, current.date))
                    }
                    ExpandableReaderCard(
                        title = "SOURCES & REFERENCES (${refs.size})",
                        expanded = showSources,
                        onToggle = { showSources = !showSources },
                    ) {
                        refs.forEachIndexed { idx, ref ->
                            if (idx > 0) HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (ref.url.startsWith("http")) PlatformUtils.openExternalUrl(context, ref.url) }
                                    .padding(vertical = NoirSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ref.source, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(ref.url, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
                                }
                                Icon(NoirIcons.ExternalLink, contentDescription = "Open source", tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // 14. Related Intelligence
                if (related.isNotEmpty()) {
                    item {
                        Text("RELATED INTELLIGENCE", style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                        Spacer(Modifier.height(NoirSpacing.xxs))
                        HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                    }
                    items(related, key = { it.id }) { rel ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenRelated(rel) }
                                .padding(vertical = NoirSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rel.publisher.substringBefore('·').trim(), style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                                Text(rel.title, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 17.sp), color = palette.textPrimary)
                            }
                            Text(rel.readTime, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                        HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                    }
                }

                item { Spacer(Modifier.height(NoirSpacing.lg)) }
            }

            val miniEnter = if (NoirTheme.reducedMotion) {
                androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(0))
            } else {
                androidx.compose.animation.slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = androidx.compose.animation.core.tween(220),
                ) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180))
            }
            val miniExit = if (NoirTheme.reducedMotion) {
                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(0))
            } else {
                androidx.compose.animation.slideOutVertically(
                    targetOffsetY = { it / 2 },
                    animationSpec = androidx.compose.animation.core.tween(180),
                ) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140))
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = showMiniPlayer,
                enter = miniEnter,
                exit = miniExit,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
            ) {
                com.aioutofbox.radar.presentation.components.NoirMiniAudioBar(
                    title = audioState.currentTitle,
                    isPlaying = audioState.isPlaying,
                    isSynthesizing = audioState.isSynthesizing,
                    progress = audioState.progress,
                    activeVoiceLabel = audioState.activeVoiceLabel,
                    positionMs = audioState.positionMs,
                    durationMs = audioState.durationMs,
                    posterUrl = audioState.currentPoster,
                    publisher = audioState.currentPublisher,
                    chunkIndex = audioState.chunkIndex,
                    chunkCount = audioState.chunkCount,
                    onPrev = viewModel::prevAudio,
                    onNext = viewModel::nextAudio,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onOpenBriefing = onOpenBriefing,
                    onDismiss = viewModel::dismissAudio,
                )
            }
        }
    }
}

@Composable
private fun ReaderSection(title: String, content: @Composable () -> Unit) {
    val palette = NoirTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
        HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
        Spacer(Modifier.height(2.dp))
        content()
    }
}

@Composable
private fun ExpandableReaderCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = NoirTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NoirRadius.card),
        color = palette.bgSurface,
        border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
    ) {
        Column(modifier = Modifier.padding(NoirSpacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                Icon(
                    if (expanded) NoirIcons.ChevronUp else NoirIcons.ChevronDown,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = palette.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = NoirSpacing.xs)) {
                    content()
                }
            }
        }
    }
}
