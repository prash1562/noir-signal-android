package com.aioutofbox.radar.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.aioutofbox.radar.presentation.theme.NoirRadius
import com.aioutofbox.radar.presentation.theme.NoirRefreshTokens
import com.aioutofbox.radar.presentation.theme.NoirSpacing
import com.aioutofbox.radar.presentation.theme.NoirStroke
import com.aioutofbox.radar.presentation.theme.NoirTheme
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import com.aioutofbox.radar.presentation.theme.NoirIcons

/**
 * Custom NOIR SIGNAL Fluid Pull-to-Refresh container.
 *
 * Replaces generic Material spinning refresh circles with the authentic NOIR SIGNAL
 * geometric square + 4-point star emblem inside an orbital ring, supporting all 6
 * interaction stages, theme-specific semantic tokens, subtle haptics, error retry,
 * reduced motion, and strict nested-scroll/horizontal-pager safety.
 */
@Composable
fun NoirPullToRefreshContainer(
    refreshState: RefreshUiState,
    onRefresh: () -> Unit,
    onDismissStatus: () -> Unit,
    modifier: Modifier = Modifier,
    refreshLabel: String = "Syncing",
    content: @Composable () -> Unit,
) {
    val palette = NoirTheme.palette
    val tokens = palette.refreshTokens
    val reducedMotion = NoirTheme.reducedMotion
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val thresholdPx = with(density) { 80.dp.toPx() }
    val refreshingHoldPx = with(density) { 64.dp.toPx() }

    val indicatorOffset = remember { Animatable(0f) }
    var dragPhase by remember { mutableStateOf(RefreshPhase.IDLE) }
    var hapticFired by remember { mutableStateOf(false) }
    var dragRotationSeed by remember { mutableFloatStateOf(0f) }

    val effectivePhase = when {
        refreshState.phase == RefreshPhase.REFRESHING -> RefreshPhase.REFRESHING
        refreshState.phase == RefreshPhase.SUCCESS -> RefreshPhase.SUCCESS
        refreshState.phase == RefreshPhase.ERROR -> RefreshPhase.ERROR
        else -> dragPhase
    }

    // Drive smooth spring settling for each lifecycle phase
    LaunchedEffect(refreshState.phase) {
        when (refreshState.phase) {
            RefreshPhase.REFRESHING -> {
                dragPhase = RefreshPhase.IDLE
                hapticFired = false
                indicatorOffset.animateTo(
                    targetValue = refreshingHoldPx,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                )
            }
            RefreshPhase.SUCCESS -> {
                indicatorOffset.animateTo(
                    targetValue = refreshingHoldPx * 0.92f,
                    animationSpec = tween(durationMillis = if (reducedMotion) 0 else 180, easing = FastOutSlowInEasing),
                )
            }
            RefreshPhase.ERROR -> {
                indicatorOffset.animateTo(
                    targetValue = refreshingHoldPx * 0.95f,
                    animationSpec = tween(durationMillis = if (reducedMotion) 0 else 200, easing = FastOutSlowInEasing),
                )
            }
            RefreshPhase.IDLE -> {
                dragPhase = RefreshPhase.IDLE
                hapticFired = false
                indicatorOffset.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow),
                )
            }
            else -> Unit
        }
    }

    val nestedScrollConnection = remember(thresholdPx, refreshState.phase) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (refreshState.phase == RefreshPhase.REFRESHING) return Offset.Zero
                // If user scrolls back up while pulling, collapse pull offset first without jumping content
                if (available.y < 0f && indicatorOffset.value > 0f && dragPhase != RefreshPhase.IDLE) {
                    val next = NoirRefreshPhysics.applyPullDelta(indicatorOffset.value, available.y, thresholdPx)
                    val consumedY = next - indicatorOffset.value
                    scope.launch { indicatorOffset.snapTo(next) }
                    dragPhase = NoirRefreshPhysics.dragPhase(next, thresholdPx)
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (refreshState.phase == RefreshPhase.REFRESHING) return Offset.Zero
                // Guard against horizontal pager / LazyRow gestures
                if (abs(available.x) > abs(available.y)) return Offset.Zero
                if (available.y > 0f) {
                    if (refreshState.phase == RefreshPhase.ERROR || refreshState.phase == RefreshPhase.SUCCESS) {
                        onDismissStatus()
                    }
                    val next = NoirRefreshPhysics.applyPullDelta(indicatorOffset.value, available.y, thresholdPx)
                    scope.launch { indicatorOffset.snapTo(next) }
                    val nextPhase = NoirRefreshPhysics.dragPhase(next, thresholdPx)
                    if (nextPhase == RefreshPhase.READY && !hapticFired) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        hapticFired = true
                    } else if (nextPhase != RefreshPhase.READY) {
                        hapticFired = false
                    }
                    dragPhase = nextPhase
                    dragRotationSeed = NoirRefreshPhysics.progress(next, thresholdPx) * 165f
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                if (dragPhase == RefreshPhase.IDLE) return androidx.compose.ui.unit.Velocity.Zero
                val shouldRefresh = NoirRefreshPhysics.shouldTriggerOnRelease(
                    offsetPx = indicatorOffset.value,
                    thresholdPx = thresholdPx,
                    alreadyRefreshing = refreshState.isRefreshing,
                )
                hapticFired = false
                if (shouldRefresh) {
                    dragPhase = RefreshPhase.IDLE
                    onRefresh()
                    indicatorOffset.animateTo(
                        targetValue = refreshingHoldPx,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                    )
                } else {
                    dragPhase = RefreshPhase.IDLE
                    indicatorOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium),
                    )
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }

    val pullProgress = NoirRefreshPhysics.progress(indicatorOffset.value, thresholdPx)
    val showIndicator = effectivePhase != RefreshPhase.IDLE || indicatorOffset.value > 2f

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection),
    ) {
        // Content smoothly translates downward proportional to pull / active hold
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(0, (indicatorOffset.value * 0.82f).roundToInt()) },
        ) {
            content()
        }

        // Custom NOIR SIGNAL Orbital Emblem Indicator
        if (showIndicator) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = NoirSpacing.xs)
                    .offset {
                        val yOffset = ((indicatorOffset.value - refreshingHoldPx) * 0.45f)
                            .coerceAtLeast(-28f)
                        IntOffset(0, yOffset.roundToInt())
                    }
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = when (effectivePhase) {
                            RefreshPhase.READY -> "Release to refresh"
                            RefreshPhase.REFRESHING -> "$refreshLabel in progress"
                            RefreshPhase.SUCCESS -> "Refresh complete"
                            RefreshPhase.ERROR -> "Refresh failed. Tap retry."
                            else -> "Pull down to refresh"
                        }
                    },
                contentAlignment = Alignment.TopCenter,
            ) {
                NoirEmblemRefreshPill(
                    phase = effectivePhase,
                    progress = pullProgress,
                    dragRotationDeg = dragRotationSeed,
                    label = refreshState.message ?: refreshLabel,
                    tokens = tokens,
                    reducedMotion = reducedMotion,
                    onRetry = onRefresh,
                )
            }
        }
    }
}

@Composable
private fun NoirEmblemRefreshPill(
    phase: RefreshPhase,
    progress: Float,
    dragRotationDeg: Float,
    label: String,
    tokens: NoirRefreshTokens,
    reducedMotion: Boolean,
    onRetry: () -> Unit,
) {
    val palette = NoirTheme.palette
    val indicatorAlpha = when (phase) {
        RefreshPhase.IDLE -> 0f
        RefreshPhase.PULLING -> (progress * 1.18f).coerceIn(0f, 1f)
        else -> 1f
    }
    val indicatorScale = when (phase) {
        RefreshPhase.PULLING -> 0.68f + (0.32f * progress)
        RefreshPhase.READY -> 1.04f
        RefreshPhase.SUCCESS -> 1.0f
        else -> 1f
    }

    // Only instantiate infinite animation loop when actively refreshing AND motion enabled
    val orbitalRotation = if (phase == RefreshPhase.REFRESHING && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "noir_orbital_spin")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1550, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orbit_angle",
        )
        angle
    } else {
        0f
    }

    val breatheGlow = if (phase == RefreshPhase.REFRESHING && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "noir_glow_breathe")
        val g by transition.animateFloat(
            initialValue = 0.50f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "glow_alpha",
        )
        g
    } else {
        if (phase == RefreshPhase.READY) 0.92f else progress * 0.65f
    }

    Surface(
        modifier = Modifier
            .alpha(indicatorAlpha)
            .scale(indicatorScale)
            .then(if (phase == RefreshPhase.ERROR) Modifier.clickable(onClick = onRetry) else Modifier),
        shape = RoundedCornerShape(NoirRadius.pill),
        color = tokens.surfaceColor.copy(alpha = 0.96f),
        border = BorderStroke(
            NoirStroke.hairline,
            when (phase) {
                RefreshPhase.ERROR -> palette.semanticCrimson.copy(alpha = 0.6f)
                RefreshPhase.SUCCESS -> palette.semanticGreen.copy(alpha = 0.55f)
                RefreshPhase.READY, RefreshPhase.REFRESHING -> tokens.accentColor.copy(alpha = 0.45f)
                else -> palette.borderSubtle
            },
        ),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(
                start = NoirSpacing.xs,
                end = if (phase == RefreshPhase.REFRESHING || phase == RefreshPhase.SUCCESS || phase == RefreshPhase.ERROR || phase == RefreshPhase.READY) NoirSpacing.sm else NoirSpacing.xs,
                top = 6.dp,
                bottom = 6.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NoirSpacing.xs),
        ) {
            Box(
                modifier = Modifier.size(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                NoirOrbitalEmblemCanvas(
                    phase = phase,
                    progress = progress,
                    dragRotationDeg = dragRotationDeg,
                    orbitalRotationDeg = orbitalRotation,
                    glowIntensity = breatheGlow,
                    tokens = tokens,
                    errorColor = palette.semanticCrimson,
                    successColor = palette.semanticGreen,
                )
            }

            AnimatedVisibility(
                visible = phase == RefreshPhase.READY || phase == RefreshPhase.REFRESHING || phase == RefreshPhase.SUCCESS || phase == RefreshPhase.ERROR,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(120)),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    when (phase) {
                        RefreshPhase.READY -> Text(
                            "Release",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.accentColor,
                        )
                        RefreshPhase.REFRESHING -> Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary,
                        )
                        RefreshPhase.SUCCESS -> {
                            Icon(
                                NoirIcons.Check,
                                contentDescription = null,
                                tint = palette.semanticGreen,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.semanticGreen,
                            )
                        }
                        RefreshPhase.ERROR -> {
                            Icon(
                                NoirIcons.AlertCircle,
                                contentDescription = null,
                                tint = palette.semanticCrimson,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                "Retry",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.semanticCrimson,
                            )
                            Icon(
                                NoirIcons.Refresh,
                                contentDescription = "Retry refresh",
                                tint = palette.semanticCrimson,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

/**
 * Custom Canvas rendering the authentic NOIR SIGNAL emblem (square frame + 4-point star)
 * inside a precision orbital track with theme-aware metallic/chromatic arc illumination.
 */
@Composable
private fun NoirOrbitalEmblemCanvas(
    phase: RefreshPhase,
    progress: Float,
    dragRotationDeg: Float,
    orbitalRotationDeg: Float,
    glowIntensity: Float,
    tokens: NoirRefreshTokens,
    errorColor: Color,
    successColor: Color,
) {
    Canvas(modifier = Modifier.size(32.dp)) {
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h / 2f)
        val radius = w * 0.44f
        val strokePx = 2.dp.toPx()

        // Subtle radial illumination behind emblem
        val glowColor = when (phase) {
            RefreshPhase.ERROR -> errorColor.copy(alpha = 0.20f)
            RefreshPhase.SUCCESS -> successColor.copy(alpha = 0.22f)
            else -> tokens.glowColor.copy(alpha = tokens.glowColor.alpha * glowIntensity)
        }
        if (glowColor.alpha > 0.01f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = center,
                    radius = w * 0.52f,
                ),
                radius = w * 0.52f,
                center = center,
            )
        }

        // Base orbital track ring
        drawCircle(
            color = tokens.ringTrackColor,
            radius = radius,
            center = center,
            style = Stroke(width = strokePx),
        )

        // Active orbital arc
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2f, radius * 2f)
        when (phase) {
            RefreshPhase.PULLING, RefreshPhase.READY -> {
                val sweep = (progress * 310f).coerceIn(12f, 310f)
                drawArc(
                    brush = Brush.sweepGradient(tokens.orbitColors),
                    startAngle = -90f + dragRotationDeg * 0.4f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
            RefreshPhase.REFRESHING -> {
                drawArc(
                    brush = Brush.sweepGradient(tokens.orbitColors),
                    startAngle = -90f + orbitalRotationDeg,
                    sweepAngle = 215f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
                // Secondary precision counter-blip
                drawArc(
                    color = tokens.accentColor.copy(alpha = 0.55f),
                    startAngle = 155f + orbitalRotationDeg * 1.15f,
                    sweepAngle = 32f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 0.85f, cap = StrokeCap.Round),
                )
            }
            RefreshPhase.SUCCESS -> {
                drawCircle(
                    color = successColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokePx),
                )
            }
            RefreshPhase.ERROR -> {
                drawCircle(
                    color = errorColor.copy(alpha = 0.85f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokePx),
                )
            }
            RefreshPhase.IDLE -> Unit
        }

        // Authentic NOIR SIGNAL geometric emblem (outer square frame + 4-point star)
        val emblemRotation = when (phase) {
            RefreshPhase.PULLING -> dragRotationDeg * 0.35f
            RefreshPhase.READY -> 45f
            RefreshPhase.REFRESHING -> (dragRotationDeg * 0.35f) + (orbitalRotationDeg * 0.25f)
            else -> 0f
        }
        val emblemTint = when (phase) {
            RefreshPhase.SUCCESS -> successColor
            RefreshPhase.ERROR -> errorColor
            else -> tokens.emblemColor
        }
        val frameSide = w * 0.42f
        val frameTopLeft = Offset(center.x - frameSide / 2f, center.y - frameSide / 2f)

        rotate(degrees = emblemRotation, pivot = center) {
            drawRect(
                color = emblemTint,
                topLeft = frameTopLeft,
                size = Size(frameSide, frameSide),
                style = Stroke(width = 1.4.dp.toPx()),
            )
            val starOuter = w * 0.16f
            val starCtrl = w * 0.02f
            val starPath = Path().apply {
                moveTo(center.x, center.y - starOuter)
                quadraticTo(center.x + starCtrl, center.y - starCtrl, center.x + starOuter, center.y)
                quadraticTo(center.x + starCtrl, center.y + starCtrl, center.x, center.y + starOuter)
                quadraticTo(center.x - starCtrl, center.y + starCtrl, center.x - starOuter, center.y)
                quadraticTo(center.x - starCtrl, center.y - starCtrl, center.x, center.y - starOuter)
                close()
            }
            drawPath(
                path = starPath,
                color = if (phase == RefreshPhase.REFRESHING || phase == RefreshPhase.READY) tokens.accentColor else emblemTint,
            )
        }
    }
}
