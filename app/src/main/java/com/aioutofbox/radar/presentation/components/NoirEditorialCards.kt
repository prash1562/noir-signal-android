package com.aioutofbox.radar.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.aioutofbox.radar.domain.engine.SourceAuthenticityEngine
import com.aioutofbox.radar.domain.engine.SourceAuthenticityStatus
import com.aioutofbox.radar.domain.engine.StoryDeduplicator
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.presentation.theme.NoirMotion
import com.aioutofbox.radar.presentation.theme.NoirRadius
import com.aioutofbox.radar.presentation.theme.NoirSpacing
import com.aioutofbox.radar.presentation.theme.NoirStroke
import com.aioutofbox.radar.presentation.theme.NoirTheme
import com.aioutofbox.radar.presentation.theme.NoirIcons

/**
 * Classifies a story into its natural editorial card family based purely on real metadata.
 * Breaking styling is reserved strictly for genuine breaking stories.
 */
enum class EditorialCardFamily {
    BREAKING,
    FEATURED,
    RESEARCH,
    GITHUB,
    MODEL,
    STANDARD,
}

fun classifyEditorialCardFamily(story: Story, isLead: Boolean = false): EditorialCardFamily = when {
    isLead -> EditorialCardFamily.FEATURED
    story.breaking || story.status == "BREAKING" -> EditorialCardFamily.BREAKING
    story.source == "papers" -> EditorialCardFamily.RESEARCH
    story.source == "github" -> EditorialCardFamily.GITHUB
    story.source == "huggingface" || story.source == "launch" -> EditorialCardFamily.MODEL
    else -> EditorialCardFamily.STANDARD
}

data class CompactStatPair(
    val primaryLabel: String,
    val primaryKind: String,
    val secondaryLabel: String,
    val secondaryKind: String,
)

private fun compactNumber(raw: String): String {
    val clean = raw.replace(",", "").trim()
    val num = clean.toLongOrNull() ?: return raw
    return when {
        num >= 1_000_000L -> "${"%.1f".format(num / 1_000_000.0).removeSuffix(".0")}M"
        num >= 1_000L -> "${"%.1f".format(num / 1_000.0).removeSuffix(".0")}k"
        else -> num.toString()
    }
}

private fun extractIntAfter(text: String, regex: Regex): String? =
    regex.find(text)?.groupValues?.getOrNull(1)?.let(::compactNumber)

private val REGEX_DIGITS = Regex("""(\d+)""")
private val REGEX_STARS = Regex("""★\s*([\d,]+)""")
private val REGEX_FORKS = Regex("""Forks\s*([\d,]+)""", RegexOption.IGNORE_CASE)
private val REGEX_UPVOTES = Regex("""▲\s*([\d,]+)""")
private val REGEX_LIKES = Regex("""♥\s*([\d,]+)""")
private val REGEX_DOWNLOADS = Regex("""DL\s*([\d,]+)""", RegexOption.IGNORE_CASE)
private val REGEX_COMMENTS = Regex("""([\d,]+)\s*(?:comments|replies)""", RegexOption.IGNORE_CASE)

private fun compactReadTime(readTime: String): String =
    REGEX_DIGITS.find(readTime)?.groupValues?.getOrNull(1)?.let { "${it}m" } ?: readTime

/**
 * Extracts two real, compact icon+metric pairs directly from source metadata (zero invented values).
 * Uses precompiled regexes to avoid allocation overhead while scrolling LazyColumns.
 */
fun extractCardMetrics(story: Story): CompactStatPair {
    val meta = "${story.publisher} ${story.metaStat}"
    return when (story.source) {
        "github" -> {
            val stars = extractIntAfter(meta, REGEX_STARS) ?: story.hotScore.toString()
            val forks = extractIntAfter(meta, REGEX_FORKS) ?: compactReadTime(story.readTime)
            val secKind = if (meta.contains("Forks", ignoreCase = true)) "forks" else "time"
            CompactStatPair(stars, "stars", forks, secKind)
        }
        "papers" -> {
            val up = extractIntAfter(meta, REGEX_UPVOTES) ?: story.hotScore.toString()
            CompactStatPair(up, "upvotes", compactReadTime(story.readTime), "time")
        }
        "huggingface", "launch" -> {
            val likes = extractIntAfter(meta, REGEX_LIKES) ?: story.hotScore.toString()
            val dl = extractIntAfter(meta, REGEX_DOWNLOADS)
            if (dl != null) {
                CompactStatPair(likes, "likes", dl, "downloads")
            } else {
                CompactStatPair(likes, "score", compactReadTime(story.readTime), "time")
            }
        }
        else -> {
            val up = extractIntAfter(meta, REGEX_UPVOTES)
            val comments = extractIntAfter(meta, REGEX_COMMENTS)
            val reactions = extractIntAfter(meta, REGEX_LIKES)
            when {
                up != null && comments != null -> CompactStatPair(up, "upvotes", comments, "comments")
                reactions != null -> CompactStatPair(reactions, "likes", compactReadTime(story.readTime), "time")
                else -> CompactStatPair(story.hotScore.toString(), "score", compactReadTime(story.readTime), "time")
            }
        }
    }
}

private fun iconForMetric(kind: String): ImageVector = when (kind) {
    "stars" -> NoirIcons.Star
    "forks" -> NoirIcons.GitBranch
    "upvotes" -> NoirIcons.ArrowUp
    "likes" -> NoirIcons.Heart
    "downloads" -> NoirIcons.Download
    "comments" -> NoirIcons.MessageCircle
    "time" -> NoirIcons.Clock
    else -> NoirIcons.TrendingUp
}

/**
 * Pure-JVM helpers ensuring thumbnail-free article cards display a meaningful 4–5 line brief
 * instead of looking bare or headline-only.
 */
object EditorialCardSummaryHelper {
    fun maxSummaryLines(
        hasThumbnail: Boolean,
        withImageLines: Int = 2,
        withoutImageLines: Int = 5,
    ): Int = if (hasThumbnail) withImageLines else withoutImageLines

    fun resolveSummary(story: Story): String {
        val raw = story.summary.trim()
        if (raw.isNotBlank() && !raw.equals(story.title.trim(), ignoreCase = true)) {
            return raw
        }
        val why = story.whyItMatters.trim()
        if (why.isNotBlank() && !why.startsWith("Authors:") && !why.equals(story.title.trim(), ignoreCase = true)) {
            return why
        }
        return ""
    }
}

/**
 * Dispatches any story to its distinct editorial card layout built on the reference card frame:
 * concentric rounded outer shell, 16:9 / original-ratio inset thumbnail, title + inline verified seal,
 * concise description, two compact icon metrics, and soft `Save +` / `Saved` pill CTA.
 */
@Composable
fun EditorialSignalFeedCard(
    story: Story,
    isLead: Boolean = false,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit = {},
    onReadOriginal: () -> Unit = {},
) {
    val family = androidx.compose.runtime.remember(story.id, story.breaking, story.status, story.source, isLead) {
        classifyEditorialCardFamily(story, isLead)
    }
    when (family) {
        EditorialCardFamily.FEATURED -> FeaturedIntelligenceCard(
            story = story,
            onOpen = onOpen,
            onToggleSave = onToggleSave,
            onShare = onShare,
        )
        EditorialCardFamily.BREAKING -> BreakingUpdateCard(
            story = story,
            onOpen = onOpen,
            onReadOriginal = onReadOriginal,
            onToggleSave = onToggleSave,
        )
        EditorialCardFamily.RESEARCH -> ResearchPaperCard(
            story = story,
            onOpen = onOpen,
            onToggleSave = onToggleSave,
        )
        EditorialCardFamily.GITHUB -> GitHubRepoCard(
            story = story,
            onOpen = onOpen,
            onToggleSave = onToggleSave,
        )
        EditorialCardFamily.MODEL -> ModelLaunchCard(
            story = story,
            onOpen = onOpen,
            onToggleSave = onToggleSave,
        )
        EditorialCardFamily.STANDARD -> StandardSignalCard(
            story = story,
            onOpen = onOpen,
            onToggleSave = onToggleSave,
        )
    }
}

/**
 * Reusable concentric frame matching the reference card aesthetic across all NOIR SIGNAL themes.
 */
@Composable
private fun NoirRoundedCardShell(
    onClick: () -> Unit,
    borderBrush: Brush? = null,
    borderColor: Color = NoirTheme.palette.borderSubtle,
    containerColor: Color = NoirTheme.palette.bgSurface,
    hasElevation: Boolean = true,
    content: @Composable () -> Unit,
) {
    val palette = NoirTheme.palette
    val shape = RoundedCornerShape(NoirRadius.editorialCard)
    val border = if (borderBrush != null) {
        BorderStroke(NoirStroke.thin, borderBrush)
    } else {
        BorderStroke(NoirStroke.thin, borderColor)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = containerColor,
        border = border,
    ) {
        content()
    }
}

/**
 * Displays the story **source / publisher** with an authentic source badge:
 * - Authentic official/community HTTPS sources show the secure verified tick beside the **source name** (never the article title).
 * - Sponsored / promotional articles NEVER show a verified tick; instead they show a circular `i` icon
 *   with an interactive tooltip reading `"Sponsored article"`.
 */
@Composable
fun NoirSourceAttribution(
    story: Story,
    textColor: Color,
    modifier: Modifier = Modifier,
    displayNameOverride: String? = null,
    uppercase: Boolean = false,
    prefix: String = "",
    letterSpacingSp: Float? = null,
) {
    val palette = NoirTheme.palette
    val auth = remember(story.id, story.url, story.publisher, story.title, story.summary, story.tags, story.verificationStatus) {
        SourceAuthenticityEngine.evaluate(story)
    }
    var showSponsoredTip by remember(story.id) { mutableStateOf(false) }

    val rawLabel = displayNameOverride?.takeIf(String::isNotBlank)
        ?: story.publisher.substringBefore('·').trim().ifBlank { story.source.replaceFirstChar(Char::uppercase) }
    val formattedLabel = (prefix + rawLabel).let { if (uppercase) it.uppercase() else it }
    val textStyle = if (letterSpacingSp != null) {
        MaterialTheme.typography.labelSmall.copy(letterSpacing = letterSpacingSp.sp)
    } else {
        MaterialTheme.typography.labelSmall
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = formattedLabel,
            style = textStyle,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        when {
            auth.isSponsored -> {
                Box {
                    Icon(
                        imageVector = NoirIcons.Info,
                        contentDescription = "Sponsored article — tap for info",
                        tint = palette.semanticGold,
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .clickable { showSponsoredTip = !showSponsoredTip },
                    )
                    if (showSponsoredTip) {
                        Popup(
                            alignment = Alignment.TopStart,
                            offset = IntOffset(0, -110),
                            onDismissRequest = { showSponsoredTip = false },
                            properties = PopupProperties(focusable = true),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(NoirRadius.control),
                                color = palette.bgElevated,
                                border = BorderStroke(NoirStroke.thin, palette.semanticGold.copy(alpha = 0.55f)),
                                shadowElevation = 6.dp,
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "Sponsored article",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.semanticGold,
                                    )
                                    Text(
                                        text = auth.reason,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = palette.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            auth.isVerifiedSource -> {
                val sealColor = when (auth.status) {
                    SourceAuthenticityStatus.VERIFIED_OFFICIAL ->
                        if (story.source == "papers") palette.semanticCyan else palette.semanticGreen
                    SourceAuthenticityStatus.VERIFIED_COMMUNITY -> palette.accentPrimary
                    else -> palette.semanticGreen
                }
                Icon(
                    imageVector = NoirIcons.Verified,
                    contentDescription = auth.badgeLabel,
                    tint = sealColor,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

/**
 * Editorial headline rendered cleanly WITHOUT any verified seal on the article title.
 * Verification belongs exclusively to the source attribution via [NoirSourceAttribution].
 */
@Composable
private fun HeadlineWithSeal(
    story: Story,
    fontSizeSp: Float = 21f,
    lineHeightSp: Float = 26f,
    maxLines: Int = 2,
) {
    val palette = NoirTheme.palette
    Text(
        text = story.title,
        style = MaterialTheme.typography.headlineMedium.copy(
            fontSize = fontSizeSp.sp,
            lineHeight = lineHeightSp.sp,
        ),
        color = if (story.isRead) palette.textMuted else palette.textPrimary,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Signature reference footer: two compact icon+metric stats left, soft pill `Save +` / `Saved` button right.
 */
@Composable
private fun ReferenceCardFooter(
    story: Story,
    onToggleSave: () -> Unit,
    extraAction: (@Composable () -> Unit)? = null,
) {
    val palette = NoirTheme.palette
    val metrics = androidx.compose.runtime.remember(story.id, story.publisher, story.metaStat, story.readTime) {
        extractCardMetrics(story)
    }
    val pillBg by animateColorAsState(
        targetValue = if (story.isSaved) palette.activeBg else palette.bgSurface2,
        animationSpec = tween(NoirMotion.fastMs),
        label = "save_pill_bg",
    )
    val pillContent by animateColorAsState(
        targetValue = if (story.isSaved) palette.accentPrimary else palette.textPrimary,
        animationSpec = tween(NoirMotion.fastMs),
        label = "save_pill_fg",
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Metric 1
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = iconForMetric(metrics.primaryKind),
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = metrics.primaryLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.textPrimary,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(NoirSpacing.md))
        // Metric 2
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = iconForMetric(metrics.secondaryKind),
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = metrics.secondaryLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.textPrimary,
                maxLines = 1,
            )
        }

        Spacer(Modifier.weight(1f))

        extraAction?.invoke()

        // Signature soft pill Save + / Saved button
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(NoirRadius.pill))
                .clickable(onClick = onToggleSave),
            shape = RoundedCornerShape(NoirRadius.pill),
            color = pillBg,
            border = BorderStroke(
                NoirStroke.hairline,
                if (story.isSaved) palette.accentPrimary.copy(alpha = 0.55f) else palette.borderSubtle,
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (story.isSaved) "Saved" else "Save",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = pillContent,
                )
                Icon(
                    imageVector = if (story.isSaved) NoirIcons.Check else NoirIcons.Plus,
                    contentDescription = if (story.isSaved) "Remove bookmark" else "Save story",
                    tint = pillContent,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

/**
 * Small frosted badge tucked cleanly into the inset image corner without cluttering the visual.
 */
@Composable
private fun CornerFrostedPill(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(NoirRadius.pill),
        color = Color(0xCC101114),
        border = BorderStroke(NoirStroke.hairline, accent.copy(alpha = 0.55f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp),
            color = Color(0xFFF3F0E9),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/**
 * A. Featured Intelligence Card — Reference concentric layout at full editorial lead scale.
 */
@Composable
fun FeaturedIntelligenceCard(
    story: Story,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
) {
    val palette = NoirTheme.palette
    val borderBrush = if (palette.isChromatic) {
        Brush.linearGradient(
            listOf(
                palette.joyrideViolet.copy(alpha = 0.85f),
                palette.joyrideCyan.copy(alpha = 0.65f),
                palette.joyrideCoral.copy(alpha = 0.62f),
            ),
        )
    } else {
        Brush.linearGradient(listOf(palette.accentPrimary.copy(alpha = 0.50f), palette.borderSubtle))
    }

    NoirRoundedCardShell(
        onClick = onOpen,
        borderBrush = borderBrush,
    ) {
        Column(modifier = Modifier.padding(NoirRadius.editorialInset)) {
            if (story.poster.startsWith("https://")) {
                AdaptiveStoryThumbnail(
                    story = story,
                    shape = RoundedCornerShape(NoirRadius.editorialMedia),
                    defaultAspectRatio = 16f / 9f,
                    overlayContent = {
                        CornerFrostedPill(
                            label = if (story.breaking || story.status == "BREAKING") "BREAKING" else "LEAD BRIEF",
                            accent = if (story.breaking || story.status == "BREAKING") palette.semanticCrimson else palette.accentPrimary,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                        )
                    },
                )
            }
            Column(
                modifier = Modifier.padding(
                    start = NoirSpacing.md - NoirRadius.editorialInset,
                    end = NoirSpacing.md - NoirRadius.editorialInset,
                    top = NoirSpacing.md,
                    bottom = NoirSpacing.sm,
                ),
                verticalArrangement = Arrangement.spacedBy(NoirSpacing.xs),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    NoirSourceAttribution(
                        story = story,
                        textColor = palette.accentPrimary,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (story.date.isNotBlank()) {
                        Text("· ${story.date}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }
                HeadlineWithSeal(story = story, fontSizeSp = 24f, lineHeightSp = 29f, maxLines = 3)
                val featSummary = EditorialCardSummaryHelper.resolveSummary(story)
                if (featSummary.isNotBlank()) {
                    Text(
                        text = featSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                        maxLines = EditorialCardSummaryHelper.maxSummaryLines(story.poster.startsWith("https://"), withImageLines = 3, withoutImageLines = 5),
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(NoirSpacing.xxs))
                ReferenceCardFooter(
                    story = story,
                    onToggleSave = onToggleSave,
                    extraAction = {
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                NoirIcons.Share,
                                contentDescription = "Share story",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
fun LeadIntelligenceCard(
    story: Story,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
) = FeaturedIntelligenceCard(story, onOpen, onToggleSave, onShare)

/**
 * B. Standard Signal Card — Reference rounded card with 16:9/original-ratio inset image & pill Save CTA.
 */
@Composable
fun StandardSignalCard(
    story: Story,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = NoirTheme.palette

    Box(modifier = modifier) {
        NoirRoundedCardShell(onClick = onOpen) {
            Column(modifier = Modifier.padding(NoirRadius.editorialInset)) {
                if (story.poster.startsWith("https://")) {
                    AdaptiveStoryThumbnail(
                        story = story,
                        shape = RoundedCornerShape(NoirRadius.editorialMedia),
                        defaultAspectRatio = 16f / 9f,
                    )
                }
                Column(
                    modifier = Modifier.padding(
                        start = NoirSpacing.md - NoirRadius.editorialInset,
                        end = NoirSpacing.md - NoirRadius.editorialInset,
                        top = NoirSpacing.sm + 2.dp,
                        bottom = NoirSpacing.sm,
                    ),
                    verticalArrangement = Arrangement.spacedBy(NoirSpacing.xxs + 2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        NoirSourceAttribution(
                            story = story,
                            textColor = palette.accentPrimary,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (story.date.isNotBlank()) {
                            Text("· ${story.date}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }
                    HeadlineWithSeal(story = story, fontSizeSp = 20f, lineHeightSp = 25f, maxLines = 2)
                    val stdSummary = EditorialCardSummaryHelper.resolveSummary(story)
                    if (stdSummary.isNotBlank()) {
                        Text(
                            text = stdSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                            maxLines = EditorialCardSummaryHelper.maxSummaryLines(story.poster.startsWith("https://"), withImageLines = 2, withoutImageLines = 5),
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(NoirSpacing.xxs))
                    ReferenceCardFooter(story = story, onToggleSave = onToggleSave)
                }
            }
        }
    }
}

/**
 * C. Research / Paper Card — Reference frame with subtle cyan border, 16:9/original image, authors & arXiv tag.
 */
@Composable
fun ResearchPaperCard(
    story: Story,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
) {
    val palette = NoirTheme.palette
    val authorsLine = story.whyItMatters.takeIf { it.startsWith("Authors:") }
        ?.removePrefix("Authors:")?.trim().orEmpty()

    NoirRoundedCardShell(
        onClick = onOpen,
        borderColor = palette.semanticCyan.copy(alpha = 0.34f),
    ) {
        Column(modifier = Modifier.padding(NoirRadius.editorialInset)) {
            if (story.poster.startsWith("https://")) {
                AdaptiveStoryThumbnail(
                    story = story,
                    shape = RoundedCornerShape(NoirRadius.editorialMedia),
                    defaultAspectRatio = 16f / 9f,
                    overlayContent = {
                        CornerFrostedPill(
                            label = "RESEARCH",
                            accent = palette.semanticCyan,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                        )
                    },
                )
            }
            Column(
                modifier = Modifier.padding(
                    start = NoirSpacing.md - NoirRadius.editorialInset,
                    end = NoirSpacing.md - NoirRadius.editorialInset,
                    top = NoirSpacing.sm + 2.dp,
                    bottom = NoirSpacing.sm,
                ),
                verticalArrangement = Arrangement.spacedBy(NoirSpacing.xxs + 2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(NoirIcons.Flask, contentDescription = null, tint = palette.semanticCyan, modifier = Modifier.size(14.dp))
                    NoirSourceAttribution(
                        story = story,
                        textColor = palette.semanticCyan,
                        displayNameOverride = story.metaStat.substringBefore('·').trim().ifBlank { story.publisher.substringBefore('·').trim() },
                        modifier = Modifier.weight(1f),
                    )
                    if (story.date.isNotBlank()) {
                        Text(story.date, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }
                HeadlineWithSeal(story = story, fontSizeSp = 20f, lineHeightSp = 25f, maxLines = 3)
                if (authorsLine.isNotBlank()) {
                    Text(
                        authorsLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val paperSummary = EditorialCardSummaryHelper.resolveSummary(story)
                if (paperSummary.isNotBlank()) {
                    Text(
                        paperSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                        maxLines = EditorialCardSummaryHelper.maxSummaryLines(story.poster.startsWith("https://"), withImageLines = 2, withoutImageLines = 5),
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(NoirSpacing.xxs))
                ReferenceCardFooter(story = story, onToggleSave = onToggleSave)
            }
        }
    }
}

/**
 * D. GitHub / Open-Source Card — Reference rounded shell with OpenGraph original ratio banner, repo slug & tags.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GitHubRepoCard(
    story: Story,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
) {
    val palette = NoirTheme.palette
    val displayTags = story.tags.filterNot { it.equals("GitHub", ignoreCase = true) }.take(3)

    NoirRoundedCardShell(onClick = onOpen) {
        Column(modifier = Modifier.padding(NoirRadius.editorialInset)) {
            if (story.poster.startsWith("https://")) {
                AdaptiveStoryThumbnail(
                    story = story,
                    shape = RoundedCornerShape(NoirRadius.editorialMedia),
                    defaultAspectRatio = 16f / 9f,
                    maxAspectRatio = 2.05f,
                )
            }
            Column(
                modifier = Modifier.padding(
                    start = NoirSpacing.md - NoirRadius.editorialInset,
                    end = NoirSpacing.md - NoirRadius.editorialInset,
                    top = NoirSpacing.sm + 2.dp,
                    bottom = NoirSpacing.sm,
                ),
                verticalArrangement = Arrangement.spacedBy(NoirSpacing.xxs + 2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(NoirIcons.Code, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(14.dp))
                    NoirSourceAttribution(
                        story = story,
                        textColor = palette.accentPrimary,
                        displayNameOverride = "GitHub",
                        modifier = Modifier.weight(1f),
                    )
                    if (story.date.isNotBlank()) {
                        Text(story.date, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }
                HeadlineWithSeal(story = story, fontSizeSp = 19f, lineHeightSp = 24f, maxLines = 2)
                val ghSummary = EditorialCardSummaryHelper.resolveSummary(story)
                if (ghSummary.isNotBlank()) {
                    Text(
                        ghSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                        maxLines = EditorialCardSummaryHelper.maxSummaryLines(story.poster.startsWith("https://"), withImageLines = 2, withoutImageLines = 5),
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (displayTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        displayTags.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(NoirRadius.pill),
                                color = palette.bgSurface2,
                                border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                            ) {
                                Text(
                                    tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(NoirSpacing.xxs))
                ReferenceCardFooter(story = story, onToggleSave = onToggleSave)
            }
        }
    }
}

@Composable
fun RepositoryCard(
    story: Story,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
) = GitHubRepoCard(story, onOpen, onToggleSave)

/**
 * E. Model Launch Card — Reference frame with elevated surface, 16:9/original thumbnail & model capability pills.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModelLaunchCard(
    story: Story,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
) {
    val palette = NoirTheme.palette
    val provider = story.title.substringBefore('/').takeIf { story.title.contains('/') }
        ?: story.publisher.substringBefore('·').trim()
    val modelTags = story.tags.filterNot { it.equals("Hugging Face", ignoreCase = true) }.take(3)

    NoirRoundedCardShell(
        onClick = onOpen,
        containerColor = palette.bgElevated,
        borderColor = palette.accentPrimary.copy(alpha = 0.34f),
    ) {
        Column(modifier = Modifier.padding(NoirRadius.editorialInset)) {
            if (story.poster.startsWith("https://")) {
                AdaptiveStoryThumbnail(
                    story = story,
                    shape = RoundedCornerShape(NoirRadius.editorialMedia),
                    defaultAspectRatio = 16f / 9f,
                    overlayContent = {
                        CornerFrostedPill(
                            label = "MODEL",
                            accent = palette.accentPrimary,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                        )
                    },
                )
            }
            Column(
                modifier = Modifier.padding(
                    start = NoirSpacing.md - NoirRadius.editorialInset,
                    end = NoirSpacing.md - NoirRadius.editorialInset,
                    top = NoirSpacing.sm + 2.dp,
                    bottom = NoirSpacing.sm,
                ),
                verticalArrangement = Arrangement.spacedBy(NoirSpacing.xxs + 2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(NoirIcons.Sparkles, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(14.dp))
                    NoirSourceAttribution(
                        story = story,
                        textColor = palette.accentPrimary,
                        displayNameOverride = provider,
                        uppercase = true,
                        modifier = Modifier.weight(1f),
                    )
                    if (story.date.isNotBlank()) {
                        Text(story.date, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }
                HeadlineWithSeal(story = story, fontSizeSp = 20f, lineHeightSp = 25f, maxLines = 2)
                val modelSummary = EditorialCardSummaryHelper.resolveSummary(story)
                if (modelSummary.isNotBlank()) {
                    Text(
                        modelSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                        maxLines = EditorialCardSummaryHelper.maxSummaryLines(story.poster.startsWith("https://"), withImageLines = 2, withoutImageLines = 5),
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (modelTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        modelTags.forEach { tag ->
                            StatusPill(tag, palette.activeBg, palette.accentPrimary)
                        }
                    }
                }
                Spacer(Modifier.height(NoirSpacing.xxs))
                ReferenceCardFooter(story = story, onToggleSave = onToggleSave)
            }
        }
    }
}

/**
 * Compact horizontal carousel variant of Model Watch Card (16:9 thumbnail).
 */
@Composable
fun ModelWatchCard(
    story: Story,
    onOpen: () -> Unit,
) {
    val palette = NoirTheme.palette
    val shape = RoundedCornerShape(NoirRadius.editorialCard)
    Surface(
        modifier = Modifier
            .width(248.dp)
            .clip(shape)
            .clickable(onClick = onOpen),
        shape = shape,
        color = palette.bgSurface,
        border = BorderStroke(NoirStroke.thin, palette.borderSubtle),
    ) {
        Column(modifier = Modifier.padding(NoirRadius.editorialInset)) {
            AdaptiveStoryThumbnail(
                story = story,
                shape = RoundedCornerShape(NoirRadius.editorialMedia),
                defaultAspectRatio = 16f / 9f,
            )
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                NoirSourceAttribution(
                    story = story,
                    textColor = palette.accentPrimary,
                )
                HeadlineWithSeal(story = story, fontSizeSp = 16f, lineHeightSp = 20f, maxLines = 2)
                if (story.metaStat.isNotBlank()) {
                    Text(
                        story.metaStat,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * F. Breaking / Important Update Card — Reference rounded frame with crimson border & frosted BREAKING pill.
 * Reserved strictly for genuine breaking stories.
 */
@Composable
fun BreakingUpdateCard(
    story: Story,
    onOpen: () -> Unit,
    onReadOriginal: () -> Unit,
    onToggleSave: () -> Unit,
) {
    val palette = NoirTheme.palette

    NoirRoundedCardShell(
        onClick = onOpen,
        borderColor = palette.semanticCrimson.copy(alpha = 0.65f),
    ) {
        Column(modifier = Modifier.padding(NoirRadius.editorialInset)) {
            if (story.poster.startsWith("https://")) {
                AdaptiveStoryThumbnail(
                    story = story,
                    shape = RoundedCornerShape(NoirRadius.editorialMedia),
                    defaultAspectRatio = 16f / 9f,
                    overlayContent = {
                        CornerFrostedPill(
                            label = "BREAKING",
                            accent = palette.semanticCrimson,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                        )
                    },
                )
            }
            Column(
                modifier = Modifier.padding(
                    start = NoirSpacing.md - NoirRadius.editorialInset,
                    end = NoirSpacing.md - NoirRadius.editorialInset,
                    top = NoirSpacing.sm + 2.dp,
                    bottom = NoirSpacing.sm,
                ),
                verticalArrangement = Arrangement.spacedBy(NoirSpacing.xxs + 2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NoirSpacing.xs),
                ) {
                    if (!story.poster.startsWith("https://")) {
                        StoryStatusTag(story)
                    }
                    NoirSourceAttribution(
                        story = story,
                        textColor = palette.semanticCrimson,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.weight(1f))
                    if (story.date.isNotBlank()) {
                        Text(story.date, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }
                HeadlineWithSeal(story = story, fontSizeSp = 21f, lineHeightSp = 26f, maxLines = 3)
                val brkSummary = EditorialCardSummaryHelper.resolveSummary(story)
                if (brkSummary.isNotBlank()) {
                    Text(
                        brkSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                        maxLines = EditorialCardSummaryHelper.maxSummaryLines(story.poster.startsWith("https://"), withImageLines = 3, withoutImageLines = 5),
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(NoirSpacing.xxs))
                ReferenceCardFooter(
                    story = story,
                    onToggleSave = onToggleSave,
                    extraAction = if (story.url.startsWith("http")) {
                        {
                            IconButton(onClick = onReadOriginal, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    NoirIcons.ExternalLink,
                                    contentDescription = "Open original source",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    } else null,
                )
            }
        }
    }
}

/**
 * Chronological Timeline Row for Live Wire with a continuous, interactive wire spine:
 * - Crisp monospaced relative age (`NOW`, `14m`, `5h`, `3d`, `Dec 24`)
 * - Read vs unread node distinction (filled semantic node = unread, crimson halo = breaking unread,
 *   hollow ring = already read)
 * - Unbroken hairline connector running cleanly across cards via `IntrinsicSize.Min`
 * - Tapping the spine expands/collapses the inline brief
 */
@Composable
fun TimelineStoryRow(
    story: Story,
    expanded: Boolean,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    enriched: com.aioutofbox.radar.domain.model.EnrichedIntel? = null,
    isEnriching: Boolean = false,
    onToggleExpand: () -> Unit,
    onOpenFull: () -> Unit,
    onReadOriginal: () -> Unit,
    onToggleSave: () -> Unit,
) {
    val palette = NoirTheme.palette
    val isBreakingUnread = !story.isRead && (story.breaking || story.status == "BREAKING")
    val nodeColor = when {
        story.isRead -> palette.textMuted.copy(alpha = 0.6f)
        story.breaking || story.status == "BREAKING" -> palette.semanticCrimson
        story.status == "UPDATED" -> palette.semanticGold
        story.verificationStatus == "Confirmed" -> palette.semanticGreen
        else -> palette.semanticCyan
    }
    val relativeAge = remember(story.id, story.date, story.firstDetectedAt, story.lastUpdatedAt) {
        StoryDeduplicator.formatWireRelativeTime(story)
    }
    val ageColor = when {
        story.isRead -> palette.textMuted
        isBreakingUnread -> palette.semanticCrimson
        relativeAge == "NOW" || relativeAge.endsWith("m") -> palette.accentPrimary
        else -> palette.textSecondary
    }
    val spineLineColor = palette.divider
    val statusLabel = when {
        story.breaking || story.status == "BREAKING" -> "Breaking"
        story.status == "UPDATED" -> "Updated"
        story.verificationStatus == "Confirmed" -> "Confirmed"
        else -> story.status.lowercase().replaceFirstChar { it.uppercase() }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .animateContentSize(),
    ) {
        // Continuous Chronological Wire Spine (interactive: tap to expand/collapse brief)
        Column(
            modifier = Modifier
                .width(42.dp)
                .fillMaxHeight()
                .semantics(mergeDescendants = true) {
                    contentDescription = "$relativeAge, $statusLabel, ${if (story.isRead) "read" else "unread"}. ${if (expanded) "Collapse" else "Expand"} brief."
                }
                .clickable(onClick = onToggleExpand),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top connecting segment from previous card (hidden on first row)
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(10.dp)
                    .background(if (isFirst) Color.Transparent else spineLineColor),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = relativeAge,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    fontWeight = if (isBreakingUnread || relativeAge == "NOW") FontWeight.SemiBold else FontWeight.Medium,
                    letterSpacing = 0.2.sp,
                ),
                color = ageColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            Spacer(Modifier.height(5.dp))
            Box(
                modifier = Modifier.size(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isBreakingUnread -> {
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(palette.semanticCrimson.copy(alpha = 0.22f)),
                        )
                        Box(
                            modifier = Modifier
                                .size(6.5.dp)
                                .clip(CircleShape)
                                .background(palette.semanticCrimson),
                        )
                    }
                    story.isRead -> {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, nodeColor, CircleShape),
                        )
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(nodeColor),
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            // Continuous bottom segment linking directly to the next card's top segment
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (isLast) Color.Transparent else spineLineColor),
            )
        }
        Spacer(Modifier.width(NoirSpacing.xs))

        Surface(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else NoirSpacing.sm)
                .clickable(onClick = onOpenFull),
            shape = RoundedCornerShape(NoirRadius.modal),
            color = palette.bgSurface,
            border = BorderStroke(
                NoirStroke.hairline,
                when {
                    isBreakingUnread -> palette.semanticCrimson.copy(alpha = 0.45f)
                    story.isRead -> palette.borderSubtle.copy(alpha = 0.6f)
                    else -> palette.borderSubtle
                },
            ),
        ) {
            Column(modifier = Modifier.padding(NoirSpacing.sm), verticalArrangement = Arrangement.spacedBy(NoirSpacing.xxs)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NoirSpacing.xs),
                ) {
                    StoryStatusTag(story)
                    Spacer(Modifier.weight(1f))
                    Text(story.date, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                NoirSourceAttribution(
                    story = story,
                    textColor = palette.accentPrimary,
                )
                Text(
                    story.title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 17.sp, lineHeight = 22.sp),
                    color = if (story.isRead) palette.textMuted else palette.textPrimary,
                )
                if (story.summary.isNotBlank()) {
                    Text(
                        story.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = if (expanded) 10 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (expanded) {
                    Spacer(Modifier.height(NoirSpacing.xxs))
                    HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                    Spacer(Modifier.height(NoirSpacing.xxs))
                    if (isEnriching && enriched == null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.5.dp,
                                color = palette.accentPrimary,
                            )
                            Text(
                                "Loading extended details…",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                            )
                        }
                    } else if (enriched != null) {
                        Text(
                            enriched.subjectType.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.accentPrimary,
                        )
                        val distinctIntro = enriched.intro.trim().takeIf {
                            it.isNotBlank() && com.aioutofbox.radar.data.remote.ArticleExtractor.isDistinctFromSummary(it, story.summary)
                        }
                        if (distinctIntro != null) {
                            Text(
                                distinctIntro.replace("\n\n", "\n"),
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = palette.textPrimary,
                                maxLines = 12,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (enriched.highlights.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            enriched.highlights.take(4).forEach { hl ->
                                Text(
                                    "• $hl",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                    color = palette.textMuted,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (enriched.latestDev.isNotBlank()) {
                            Text(
                                enriched.latestDev,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        if (story.whyItMatters.isNotBlank()) {
                            Text(story.whyItMatters, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                        }
                        if (story.metaStat.isNotBlank()) {
                            Text(story.metaStat, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onToggleExpand) {
                        Icon(
                            if (expanded) NoirIcons.ChevronUp else NoirIcons.ChevronDown,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(if (expanded) "Collapse" else "Expand Brief", style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (expanded) {
                            TextButton(onClick = onOpenFull) {
                                Text("Full Brief", style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                            }
                        }
                        if (story.url.startsWith("http")) {
                            TextButton(onClick = onReadOriginal) {
                                Text("Original", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                Spacer(Modifier.width(3.dp))
                                Icon(NoirIcons.ExternalLink, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(13.dp))
                            }
                        }
                        IconButton(onClick = onToggleSave, modifier = Modifier.size(34.dp)) {
                            Icon(
                                if (story.isSaved) NoirIcons.BookmarkFilled else NoirIcons.Bookmark,
                                contentDescription = "Save",
                                tint = if (story.isSaved) palette.accentPrimary else palette.textSecondary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Alternate airy Minimal design row (`DensityMode.MINIMAL`):
 * Borderless Swiss-editorial typography, generous vertical breathing room, single quiet metadata line,
 * optional clean 16:9 lead/thumbnail visual, and a whisper-thin bottom rule — zero card clutter.
 */
@Composable
fun MinimalStoryRow(
    story: Story,
    isLead: Boolean = false,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
) {
    val palette = NoirTheme.palette
    val isBreaking = story.breaking || story.status == "BREAKING"
    val publisherClean = androidx.compose.runtime.remember(story.publisher) {
        story.publisher.substringBefore('·').trim()
    }
    val readTimeShort = androidx.compose.runtime.remember(story.readTime) {
        compactReadTime(story.readTime)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = if (isLead) NoirSpacing.sm else NoirSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(if (isLead) 12.dp else 8.dp),
    ) {
        if (isLead && story.poster.isNotBlank()) {
            AdaptiveStoryThumbnail(
                story = story,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(NoirRadius.card),
                maxAspectRatio = 2.0f,
                minAspectRatio = 1.45f,
            )
            Spacer(Modifier.height(2.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isBreaking) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(palette.semanticCrimson),
                )
            }
            NoirSourceAttribution(
                story = story,
                textColor = if (isBreaking) palette.semanticCrimson else palette.textSecondary,
                displayNameOverride = publisherClean,
                prefix = if (isBreaking) "BREAKING · " else "",
                uppercase = !isBreaking,
                letterSpacingSp = 0.8f,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = readTimeShort,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary.copy(alpha = 0.78f),
                maxLines = 1,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = story.title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = if (isLead) 24.sp else 19.sp,
                        lineHeight = if (isLead) 30.sp else 25.sp,
                    ),
                    color = if (story.isRead) palette.textMuted else palette.textPrimary,
                    maxLines = if (isLead) 3 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val summaryLine = EditorialCardSummaryHelper.resolveSummary(story)
                if (summaryLine.isNotEmpty()) {
                    Text(
                        text = summaryLine,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = palette.textSecondary,
                        maxLines = EditorialCardSummaryHelper.maxSummaryLines(
                            hasThumbnail = story.poster.startsWith("https://"),
                            withImageLines = 2,
                            withoutImageLines = 4,
                        ),
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (!isLead && story.poster.isNotBlank()) {
                AdaptiveStoryThumbnail(
                    story = story,
                    modifier = Modifier.width(86.dp),
                    shape = RoundedCornerShape(10.dp),
                    minAspectRatio = 1.0f,
                    maxAspectRatio = 1.35f,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = story.date,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary.copy(alpha = 0.72f),
            )
            IconButton(
                onClick = onToggleSave,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = if (story.isSaved) NoirIcons.BookmarkFilled else NoirIcons.Bookmark,
                    contentDescription = if (story.isSaved) "Remove bookmark" else "Save story",
                    tint = if (story.isSaved) palette.accentPrimary else palette.textSecondary.copy(alpha = 0.7f),
                    modifier = Modifier.size(17.dp),
                )
            }
        }

        Spacer(Modifier.height(2.dp))
        if (palette.isChromatic) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(NoirStroke.hairline)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                palette.joyrideViolet.copy(alpha = 0.35f),
                                palette.joyrideCyan.copy(alpha = 0.25f),
                                palette.joyrideCoral.copy(alpha = 0.18f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        } else {
            HorizontalDivider(
                thickness = NoirStroke.hairline,
                color = palette.divider.copy(alpha = 0.55f),
            )
        }
    }
}
