package com.aioutofbox.radar.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.presentation.navigation.DockDestination
import com.aioutofbox.radar.presentation.navigation.DrawerDestination
import com.aioutofbox.radar.presentation.theme.DensityMode
import com.aioutofbox.radar.presentation.theme.DockStyle
import com.aioutofbox.radar.presentation.theme.NoirLayout
import com.aioutofbox.radar.presentation.theme.NoirMotion
import com.aioutofbox.radar.presentation.theme.NoirRadius
import com.aioutofbox.radar.presentation.theme.NoirSpacing
import com.aioutofbox.radar.presentation.theme.NoirStroke
import com.aioutofbox.radar.presentation.theme.NoirTheme
import com.aioutofbox.radar.presentation.theme.NoirIcons

/**
 * Authentic NOIR SIGNAL geometric mark matching the v2.15 adaptive icon vector.
 */
@Composable
fun NoirBrandEmblem(
    color: Color,
    modifier: Modifier = Modifier.size(16.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = w * 0.08f
        drawRect(
            color = color,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2, h - pad * 2),
            style = Stroke(width = w * 0.11f),
        )
        val cx = w / 2f
        val cy = h / 2f
        val outer = w * 0.34f
        val ctrl = w * 0.042f
        val path = Path().apply {
            moveTo(cx, cy - outer)
            quadraticTo(cx + ctrl, cy - ctrl, cx + outer, cy)
            quadraticTo(cx + ctrl, cy + ctrl, cx, cy + outer)
            quadraticTo(cx - ctrl, cy + ctrl, cx - outer, cy)
            quadraticTo(cx - ctrl, cy - ctrl, cx, cy - outer)
            close()
        }
        drawPath(path, color = color)
    }
}

/**
 * Mathematically centered global header (Editorial Intelligence 2.0).
 * Keeps the NOIR SIGNAL emblem & wordmark dead-center regardless of side-button widths.
 */
@Composable
fun NoirTopBar(
    unreadAlerts: Int,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAlerts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = NoirTheme.palette
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.bgApp.copy(alpha = 0.96f))
            .statusBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(NoirLayout.headerHeight)
                .padding(horizontal = NoirSpacing.xs),
        ) {
            // Left control
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(NoirSpacing.minTouchTarget),
            ) {
                Icon(
                    imageVector = NoirIcons.Menu,
                    contentDescription = "Open Control Panel",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(21.dp),
                )
            }

            // Dead-center brand mark + wordmark
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NoirBrandEmblem(color = palette.accentPrimary, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(NoirSpacing.xs))
                Text(
                    text = "NOIR SIGNAL",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 18.sp,
                        letterSpacing = 1.4.sp,
                    ),
                    color = palette.textPrimary,
                    maxLines = 1,
                )
            }

            // Right utility controls
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = NoirIcons.Search,
                        contentDescription = "Search Intelligence",
                        tint = palette.textMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Box {
                    IconButton(
                        onClick = onOpenAlerts,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = NoirIcons.Bell,
                            contentDescription = "Alerts, $unreadAlerts unread",
                            tint = if (unreadAlerts > 0) palette.accentPrimary else palette.textMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = unreadAlerts > 0,
                        enter = androidx.compose.animation.fadeIn(tween(180)) +
                            androidx.compose.animation.scaleIn(tween(200), initialScale = 0.6f),
                        exit = androidx.compose.animation.fadeOut(tween(150)) +
                            androidx.compose.animation.scaleOut(tween(150), targetScale = 0.6f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-3).dp, y = 4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(palette.bgApp)
                                .padding(1.dp)
                                .semantics { contentDescription = "$unreadAlerts unread notifications" },
                            contentAlignment = Alignment.Center,
                        ) {
                            NoirBrandEmblem(
                                color = palette.semanticGold,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }
        }
        if (palette.isChromatic) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                palette.joyrideViolet.copy(alpha = 0.72f),
                                palette.joyrideCyan.copy(alpha = 0.62f),
                                palette.joyrideCoral.copy(alpha = 0.58f),
                                palette.joyrideAmber.copy(alpha = 0.35f),
                            ),
                        ),
                    ),
            )
        } else {
            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
        }
    }
}

/**
 * Computes the horizontal center of the active circular indicator for [position] in `[0, itemCount - 1]`.
 */
fun computeDockCircleX(
    firstCenterX: Float,
    slotSpacingPx: Float,
    position: Float,
    itemCount: Int = 4,
): Float {
    val maxIdx = (itemCount - 1).coerceAtLeast(0).toFloat()
    return firstCenterX + position.coerceIn(0f, maxIdx) * slotSpacingPx
}

/**
 * Optimized Universal 4-Circle Glass Floating Navigation Bar (v4.1.0):
 * - Zero strong bottom box shadow or murky bottom glow spill.
 * - All gradients and strokes cached via `drawWithCache` (zero per-frame Brush allocations).
 * - Single crisp 160ms GPU-translated orb glide on tap, 1:1 tracking on manual swipe.
 * - Zero recomposition during glide; single unified NoirIcons vector per slot.
 */
@Composable
fun NoirFloatingDock(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pagerProgress: () -> Float = { selectedIndex.toFloat() },
    cipherPulseTrigger: Int = 0,
    onTabTapForCipher: (Int) -> Unit = {},
    onReselect: (Int) -> Unit = {},
    dockStyle: DockStyle = DockStyle.LIQUID_GLASS,
) {
    val palette = NoirTheme.palette
    val tokens = remember(palette.themeId, palette.isLight) { palette.dockTokens }
    val reducedMotion = NoirTheme.reducedMotion
    val haptic = LocalHapticFeedback.current
    val destinations = remember { DockDestination.entries }
    val isLightStyle = tokens.isLightStyle
    val isChromatic = palette.isChromatic
    val isLiquidGlass = dockStyle == DockStyle.LIQUID_GLASS

    // On-demand single pulse sweep when Dock Cipher unlocks (zero idle cost)
    val cipherPulse = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(cipherPulseTrigger) {
        if (cipherPulseTrigger > 0 && !reducedMotion) {
            cipherPulse.snapTo(0f)
            cipherPulse.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 650, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            )
            cipherPulse.snapTo(0f)
        }
    }

    // Restrained one-shot glow-ball bloom & icon settle micro-animation on section change (zero idle loops)
    val transitionBloom = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(selectedIndex) {
        if (isLiquidGlass && !reducedMotion) {
            transitionBloom.snapTo(1f)
            transitionBloom.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 260, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            )
        } else {
            transitionBloom.snapTo(0f)
        }
    }

    val targetPos = selectedIndex.toFloat()
    val animatedPos by if (reducedMotion) {
        remember(targetPos) { androidx.compose.runtime.mutableFloatStateOf(targetPos) }
    } else {
        animateFloatAsState(
            targetValue = targetPos,
            animationSpec = tween(
                durationMillis = if (isLiquidGlass) 190 else 160,
                easing = androidx.compose.animation.core.FastOutSlowInEasing,
            ),
            label = "dock_pos",
        )
    }

    // Theme-adaptive bright active button gradient (zero white glow ball, zero low shadow halo)
    val activeBtnColors = remember(palette.themeId, palette.isLight) {
        when {
            isChromatic -> palette.joyrideViolet to palette.joyrideCyan
            palette.themeId == com.aioutofbox.radar.presentation.theme.NoirThemeId.NOIR_OBSIDIAN ->
                if (isLightStyle) Color(0xFFE6B84C) to Color(0xFFBF861F)
                else Color(0xFFECC86E) to Color(0xFFC99635)
            palette.themeId == com.aioutofbox.radar.presentation.theme.NoirThemeId.MIDNIGHT_BLUE ->
                Color(0xFF5CB3FF) to Color(0xFF2B6EF2)
            else -> palette.accentPrimary to palette.accentSecondary
        }
    }
    val activeBtnIconTint = remember(activeBtnColors) {
        val (a, b) = activeBtnColors
        val midLum = ((a.red + b.red) * 0.5f) * 0.299f +
            ((a.green + b.green) * 0.5f) * 0.587f +
            ((a.blue + b.blue) * 0.5f) * 0.114f
        if (midLum > 0.56f) Color(0xFF101114) else Color.White
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = NoirSpacing.md, vertical = NoirSpacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        // Substantial dock (68dp tall, 56dp buttons, 24dp icons) with tight ~8dp button spacing
        val dockHeight = if (isLiquidGlass) 68.dp else 64.dp
        val dockMaxWidth = if (isLiquidGlass) 260.dp else 304.dp
        val innerPad = if (isLiquidGlass) 6.dp else 9.dp
        val maxWellRadius = if (isLiquidGlass) 28.dp else 23.dp
        val iconSize = if (isLiquidGlass) 24.dp else 22.dp

        Box(
            modifier = Modifier
                .widthIn(max = dockMaxWidth)
                .fillMaxWidth()
                .height(dockHeight)
                .drawWithCache {
                    val h = size.height
                    val w = size.width
                    val outerRadius = CornerRadius(h / 2f, h / 2f)
                    val padPx = innerPad.toPx()
                    val count = destinations.size
                    val wellRadius = ((h - padPx * 2f) / 2f).coerceAtMost(maxWellRadius.toPx())
                    val usableSpan = (w - padPx * 2f - wellRadius * 2f).coerceAtLeast(1f)
                    val spacing = if (count > 1) usableSpan / (count - 1) else 0f
                    val firstCx = padPx + wellRadius
                    val cy = h / 2f

                    val wellCentersX = FloatArray(count) { i -> firstCx + i * spacing }
                    val capsulePath = Path().apply {
                        addRoundRect(
                            androidx.compose.ui.geometry.RoundRect(
                                left = 0f,
                                top = 0f,
                                right = w,
                                bottom = h,
                                cornerRadius = outerRadius,
                            ),
                        )
                    }

                    // Clean borderless translucent glass capsule (zero golden border, zero low shadow)
                    val liquidGlassBg = if (isLightStyle) {
                        Color(0xD8FAF8F4)
                    } else if (isChromatic) {
                        Color(0xD016142A)
                    } else {
                        Color(0xCC17191E)
                    }
                    val liquidSheen = Brush.verticalGradient(
                        colors = if (isLightStyle) {
                            listOf(Color.White.copy(alpha = 0.50f), Color.White.copy(alpha = 0.06f), Color.Transparent)
                        } else {
                            listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.02f), Color.Transparent)
                        },
                        startY = 0f,
                        endY = h * 0.50f,
                    )
                    val liquidEdgeWhisper = if (isLightStyle) {
                        Color.White.copy(alpha = 0.45f)
                    } else {
                        Color.White.copy(alpha = 0.10f)
                    }

                    // Crisp bright theme-adaptive gradient active button (NO white glow ball, NO shadow halo)
                    val activeButtonBrush = Brush.linearGradient(
                        colors = listOf(activeBtnColors.first, activeBtnColors.second),
                        start = Offset(firstCx - wellRadius * 0.7f, cy - wellRadius),
                        end = Offset(firstCx + wellRadius * 0.7f, cy + wellRadius),
                    )
                    val activeButtonSheen = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.04f),
                            Color.Transparent,
                        ),
                        startY = cy - wellRadius,
                        endY = cy + wellRadius * 0.15f,
                    )

                    // Classic dock cached brushes (100% preserved for instant 1-tap reversal)
                    val shellSheen = Brush.verticalGradient(
                        colors = if (isLightStyle) {
                            listOf(Color.White.copy(alpha = 0.42f), Color.Transparent)
                        } else if (isChromatic) {
                            listOf(palette.joyrideViolet.copy(alpha = 0.14f), Color.Transparent)
                        } else {
                            listOf(Color.White.copy(alpha = 0.06f), Color.Transparent)
                        },
                        startY = 0f,
                        endY = h * 0.46f,
                    )
                    val shellRimBrush = if (isChromatic) {
                        Brush.horizontalGradient(
                            listOf(
                                palette.joyrideViolet.copy(alpha = 0.72f),
                                palette.joyrideCyan.copy(alpha = 0.65f),
                                palette.joyrideCoral.copy(alpha = 0.62f),
                            ),
                        )
                    } else {
                        null
                    }
                    val shellRimStroke = Stroke(width = 0.9.dp.toPx())
                    val wellRimStroke = Stroke(width = 0.85.dp.toPx())
                    val orbRimStroke = Stroke(width = 1.dp.toPx())
                    val orbBrush = Brush.linearGradient(
                        colors = tokens.dropletColors,
                        start = Offset(firstCx - wellRadius, cy - wellRadius),
                        end = Offset(firstCx + wellRadius, cy + wellRadius),
                    )
                    val orbHighlight = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = if (isLightStyle) 0.42f else 0.22f), Color.Transparent),
                        center = Offset(firstCx - wellRadius * 0.24f, cy - wellRadius * 0.28f),
                        radius = wellRadius * 0.68f,
                    )
                    val orbRimBrush = Brush.linearGradient(
                        colors = listOf(
                            tokens.dropletRim,
                            tokens.dropletRim.copy(alpha = 0.30f),
                            tokens.dropletRim.copy(alpha = 0.78f),
                        ),
                        start = Offset(firstCx - wellRadius, cy - wellRadius),
                        end = Offset(firstCx + wellRadius, cy + wellRadius),
                    )
                    val pulseColor = if (isChromatic) palette.joyrideCyan else palette.semanticGold

                    onDrawBehind {
                        val livePager = pagerProgress().coerceIn(0f, (count - 1).toFloat())
                        val activePos = if (!reducedMotion && kotlin.math.abs(livePager - targetPos) > 0.02f) {
                            livePager
                        } else {
                            animatedPos
                        }
                        val cxActive = computeDockCircleX(firstCx, spacing, activePos, count)
                        val deltaX = cxActive - firstCx

                        if (isLiquidGlass) {
                            val bloom = transitionBloom.value
                            val btnScale = 1f + kotlin.math.sin(bloom * Math.PI).toFloat() * 0.04f

                            // 1. Borderless Liquid Glass translucent capsule (zero solid gold border, zero bottom shadow)
                            drawRoundRect(color = liquidGlassBg, cornerRadius = outerRadius)
                            drawRoundRect(brush = liquidSheen, cornerRadius = outerRadius)

                            // 2. Clean bright gradient active button (zero outer halo / low shadow!)
                            clipPath(capsulePath) {
                                translate(left = deltaX) {
                                    drawCircle(
                                        brush = activeButtonBrush,
                                        radius = wellRadius * btnScale,
                                        center = Offset(firstCx, cy),
                                    )
                                    drawCircle(
                                        brush = activeButtonSheen,
                                        radius = wellRadius * btnScale,
                                        center = Offset(firstCx, cy),
                                    )
                                }
                            }

                            // 3. Whisper-soft translucent glass rim (NOT a solid golden border)
                            drawRoundRect(
                                color = liquidEdgeWhisper,
                                topLeft = Offset(0.4.dp.toPx(), 0.4.dp.toPx()),
                                size = Size(w - 0.8.dp.toPx(), h - 0.8.dp.toPx()),
                                cornerRadius = outerRadius,
                                style = Stroke(width = 0.6.dp.toPx()),
                            )
                        } else {
                            // Classic dock (100% preserved for reversible switching)
                            drawRoundRect(color = tokens.shellBg, cornerRadius = outerRadius)
                            drawRoundRect(brush = shellSheen, cornerRadius = outerRadius)

                            for (i in 0 until count) {
                                val cx = wellCentersX[i]
                                drawCircle(color = tokens.wellBg, radius = wellRadius, center = Offset(cx, cy))
                                drawCircle(
                                    color = tokens.wellBorder,
                                    radius = wellRadius - 0.5.dp.toPx(),
                                    center = Offset(cx, cy),
                                    style = wellRimStroke,
                                )
                            }

                            translate(left = deltaX) {
                                drawCircle(brush = orbBrush, radius = wellRadius, center = Offset(firstCx, cy))
                                drawCircle(
                                    brush = orbHighlight,
                                    radius = wellRadius * 0.68f,
                                    center = Offset(firstCx - wellRadius * 0.24f, cy - wellRadius * 0.28f),
                                )
                                drawCircle(
                                    brush = orbRimBrush,
                                    radius = wellRadius - 0.5.dp.toPx(),
                                    center = Offset(firstCx, cy),
                                    style = orbRimStroke,
                                )
                            }

                            val rimTopLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx())
                            val rimSize = Size(w - 1.dp.toPx(), h - 1.dp.toPx())
                            if (shellRimBrush != null) {
                                drawRoundRect(
                                    brush = shellRimBrush,
                                    topLeft = rimTopLeft,
                                    size = rimSize,
                                    cornerRadius = outerRadius,
                                    style = shellRimStroke,
                                )
                            } else {
                                drawRoundRect(
                                    color = tokens.shellBorder,
                                    topLeft = rimTopLeft,
                                    size = rimSize,
                                    cornerRadius = outerRadius,
                                    style = shellRimStroke,
                                )
                            }
                        }

                        // One-shot Dock Cipher unlock pulse (runs only when Easter egg triggers)
                        val p = cipherPulse.value
                        if (p > 0.001f && p < 0.999f) {
                            val pulseAlpha = kotlin.math.sin(p * Math.PI).toFloat() * 0.9f
                            drawRoundRect(
                                color = pulseColor.copy(alpha = pulseAlpha),
                                topLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx()),
                                size = Size(w - 1.dp.toPx(), h - 1.dp.toPx()),
                                cornerRadius = outerRadius,
                                style = Stroke(width = (1.2f + 1.4f * pulseAlpha).dp.toPx()),
                            )
                        }
                    }
                },
        ) {
            Layout(
                content = {
                    destinations.forEachIndexed { idx, dest ->
                        val isSelected = idx == selectedIndex
                        val iconScale by animateFloatAsState(
                            targetValue = if (isLiquidGlass && isSelected && !reducedMotion) 1.07f else 1f,
                            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                            label = "dock_icon_scale_$idx",
                        )
                        val targetTint = if (isLiquidGlass) {
                            if (isSelected) activeBtnIconTint
                            else if (isLightStyle) Color(0xFF4F4E54)
                            else Color(0xFFB7BCC4)
                        } else {
                            if (isSelected) tokens.activeFg else tokens.inactiveFg
                        }
                        val iconTint by animateColorAsState(
                            targetValue = targetTint,
                            animationSpec = tween(durationMillis = 150),
                            label = "dock_icon_tint_$idx",
                        )

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .semantics {
                                    contentDescription = dest.label
                                    selected = isSelected
                                }
                                .clickable(
                                    role = Role.Tab,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    onTabTapForCipher(idx)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (!isSelected) {
                                        onSelect(idx)
                                    } else {
                                        onReselect(idx)
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            NoirIconlyDockGlyph(
                                destination = dest,
                                color = iconTint,
                                modifier = Modifier
                                    .size(iconSize)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    },
                            )
                        }
                    }
                },
            ) { measurables, constraints ->
                val h = constraints.maxHeight
                val w = constraints.maxWidth.toFloat()
                val padPx = innerPad.toPx()
                val count = measurables.size
                val wellRadius = ((h - padPx * 2f) / 2f).coerceAtMost(maxWellRadius.toPx())
                val usableSpan = (w - padPx * 2f - wellRadius * 2f).coerceAtLeast(1f)
                val spacing = if (count > 1) usableSpan / (count - 1) else 0f
                val firstCx = padPx + wellRadius
                val hitSize = (wellRadius * 2f + 4.dp.toPx()).toInt().coerceAtMost(h)
                val fixed = Constraints.fixed(hitSize, hitSize)
                val placeables = measurables.map { it.measure(fixed) }
                layout(constraints.maxWidth, h) {
                    placeables.forEachIndexed { idx, p ->
                        val cx = firstCx + idx * spacing
                        p.placeRelative((cx - p.width / 2f).toInt(), (h - p.height) / 2)
                    }
                }
            }
        }
    }
}
@Composable
private fun NoirIconlyDockGlyph(
    destination: DockDestination,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val icon = when (destination) {
        DockDestination.HOME -> NoirIcons.Home
        DockDestination.LIVE -> NoirIcons.Live
        DockDestination.RANKINGS -> NoirIcons.Ranking
        DockDestination.SAVED -> NoirIcons.Bookmark
    }
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = color,
        modifier = modifier,
    )
}

@Composable
fun NoirControlDrawerContent(
    activeRoute: String,
    unreadAlerts: Int,
    lastSyncLabel: String,
    storyCount: Int,
    isSyncing: Boolean,
    onNavigate: (String) -> Unit,
    onSyncNow: () -> Unit,
    onClose: () -> Unit,
    densityMode: String = DensityMode.EDITORIAL.id,
    onSelectDensity: (String) -> Unit = {},
    signalKeeperUnlocked: Boolean = false,
) {
    val palette = NoirTheme.palette
    Column(
        modifier = Modifier
            .width(296.dp)
            .background(palette.bgSidebar)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = NoirSpacing.lg, vertical = NoirSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NoirBrandEmblem(color = palette.accentPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(NoirSpacing.xs))
                Column {
                    Text("NOIR SIGNAL", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                    Text(
                        if (palette.isChromatic) "Night Drive · Chromatic" else "Editorial Terminal",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (palette.isChromatic) palette.joyrideViolet else palette.textSecondary,
                    )
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.size(NoirSpacing.minTouchTarget)) {
                Icon(NoirIcons.Close, contentDescription = "Close drawer", tint = palette.textMuted)
            }
        }

        Spacer(Modifier.height(NoirSpacing.md))
        HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
        Spacer(Modifier.height(NoirSpacing.md))

        Text("LAYOUT VERSION", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        Spacer(Modifier.height(NoirSpacing.xs))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(NoirRadius.control))
                .background(palette.bgSurface)
                .border(NoirStroke.hairline, palette.borderSubtle, RoundedCornerShape(NoirRadius.control))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(DensityMode.EDITORIAL, DensityMode.MINIMAL).forEach { mode ->
                val active = densityMode == mode.id
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(NoirRadius.sharp))
                        .background(if (active) palette.accentPrimary else Color.Transparent)
                        .clickable { onSelectDensity(mode.id) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = if (active) palette.accentFg else palette.textMuted,
                    )
                }
            }
        }

        Spacer(Modifier.height(NoirSpacing.md))
        Text("SECTIONS", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        Spacer(Modifier.height(NoirSpacing.xs))

        DrawerDestination.entries.forEach { dest ->
            val selected = activeRoute == dest.route
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(NoirRadius.control))
                    .background(if (selected) palette.activeBg else Color.Transparent)
                    .clickable {
                        onNavigate(dest.route)
                        onClose()
                    }
                    .padding(horizontal = NoirSpacing.sm, vertical = NoirSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = dest.icon,
                    contentDescription = null,
                    tint = if (selected) palette.accentPrimary else palette.textMuted,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(NoirSpacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(dest.label, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Text(dest.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 1)
                }
                if (dest == DrawerDestination.ALERTS && unreadAlerts > 0) {
                    StatusPill(label = "$unreadAlerts", container = palette.semanticCrimson, content = Color.White)
                }
            }
            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider.copy(alpha = 0.5f))
        }

        Spacer(Modifier.weight(1f))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(NoirRadius.card),
            color = palette.bgSurface,
            border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
        ) {
            Row(
                modifier = Modifier.padding(NoirSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(lastSyncLabel, style = MaterialTheme.typography.labelLarge, color = palette.accentPrimary)
                    Text("$storyCount stories cached offline", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
                IconButton(onClick = onSyncNow, enabled = !isSyncing) {
                    Icon(NoirIcons.Refresh, contentDescription = "Sync now", tint = palette.accentPrimary)
                }
            }
        }
        if (signalKeeperUnlocked) {
            Spacer(Modifier.height(NoirSpacing.xs))
            SignalKeeperBadge()
        }
        Spacer(Modifier.height(NoirSpacing.xs))
        Text("v4.3.0 · Native Kotlin & Compose", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
    }
}

/**
 * Semantic status tag combining color AND icon glyph so status is never communicated by color alone.
 */
@Composable
fun StatusPill(
    label: String,
    container: Color,
    content: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(NoirRadius.sharp))
            .background(container)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = content, modifier = Modifier.size(11.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp),
            color = content,
            maxLines = 1,
        )
    }
}

@Composable
fun StoryStatusTag(story: Story, modifier: Modifier = Modifier) {
    val palette = NoirTheme.palette
    when {
        story.breaking || story.status == "BREAKING" ->
            StatusPill("BREAKING", palette.notifBreaking, palette.notifBreakingFg, NoirIcons.PriorityHigh, modifier)
        story.status == "UPDATED" ->
            StatusPill("UPDATED", palette.semanticGold.copy(alpha = 0.16f), palette.semanticGold, NoirIcons.Update, modifier)
        story.verificationStatus == "Confirmed" ->
            StatusPill("CONFIRMED", palette.semanticGreen.copy(alpha = 0.14f), palette.semanticGreen, NoirIcons.CheckCircle, modifier)
        story.verificationStatus == "Unverified" ->
            StatusPill("UNVERIFIED", palette.semanticSilver.copy(alpha = 0.16f), palette.semanticSilver, NoirIcons.AlertCircle, modifier)
        else ->
            StatusPill("NEW", palette.semanticCyan.copy(alpha = 0.14f), palette.semanticCyan, null, modifier)
    }
}

@Composable
fun SectionHeader(
    eyebrow: String,
    title: String,
    trailing: (@Composable () -> Unit)? = null,
) {
    val palette = NoirTheme.palette
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(eyebrow.uppercase(), style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                Spacer(Modifier.height(2.dp))
                Text(title, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
            }
            trailing?.invoke()
        }
        Spacer(Modifier.height(NoirSpacing.xs))
        HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
    }
}

@Composable
fun EditorialPoster(
    story: Story,
    modifier: Modifier = Modifier,
) {
    val palette = NoirTheme.palette
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(NoirRadius.control))
            .background(
                Brush.linearGradient(
                    listOf(palette.bgSurface2, palette.bgElevated),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = story.source.uppercase().take(2),
            style = MaterialTheme.typography.headlineLarge,
            color = palette.textSecondary.copy(alpha = 0.35f),
        )
        if (story.poster.startsWith("https://")) {
            AsyncImage(
                model = story.poster,
                contentDescription = story.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

/**
 * Computes the display aspect ratio for a story thumbnail:
 * uses the image's natural width/height when valid (clamped cleanly to avoid extreme towers/slits),
 * falling back to [fallback] (16:9) while loading or when dimensions are unavailable.
 */
fun resolveThumbnailAspectRatio(
    intrinsicWidth: Float,
    intrinsicHeight: Float,
    fallback: Float = 16f / 9f,
    minRatio: Float = 0.85f,
    maxRatio: Float = 2.1f,
): Float {
    if (!intrinsicWidth.isFinite() || !intrinsicHeight.isFinite() || intrinsicWidth <= 0f || intrinsicHeight <= 0f) {
        return fallback
    }
    return (intrinsicWidth / intrinsicHeight).coerceIn(minRatio, maxRatio)
}

/**
 * Adaptive thumbnail that preserves the original image aspect ratio or defaults to 16:9.
 * Uses [ContentScale.Crop] with matched container aspect ratio so real images are neither stretched nor letterboxed.
 */
@Composable
fun AdaptiveStoryThumbnail(
    story: Story,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(NoirRadius.editorialMedia),
    defaultAspectRatio: Float = 16f / 9f,
    minAspectRatio: Float = 0.85f,
    maxAspectRatio: Float = 2.1f,
    overlayContent: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
) {
    val palette = NoirTheme.palette
    val reducedMotion = NoirTheme.reducedMotion
    val targetRatio = remember(story.poster) { androidx.compose.runtime.mutableFloatStateOf(defaultAspectRatio) }
    val loadedState = remember(story.poster) { androidx.compose.runtime.mutableStateOf(false) }

    val animatedRatio by if (reducedMotion) {
        targetRatio
    } else {
        animateFloatAsState(
            targetValue = targetRatio.floatValue,
            animationSpec = tween(NoirMotion.standardMs),
            label = "thumb_ratio",
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(animatedRatio)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(palette.bgSurface2, palette.bgElevated),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (!loadedState.value) {
            NoirBrandEmblem(
                color = palette.textSecondary.copy(alpha = 0.25f),
                modifier = Modifier.size(28.dp),
            )
        }
        if (story.poster.startsWith("https://")) {
            AsyncImage(
                model = story.poster,
                contentDescription = story.title,
                contentScale = ContentScale.Crop,
                onSuccess = { state ->
                    val size = state.painter.intrinsicSize
                    targetRatio.floatValue = resolveThumbnailAspectRatio(
                        intrinsicWidth = size.width,
                        intrinsicHeight = size.height,
                        fallback = defaultAspectRatio,
                        minRatio = minAspectRatio,
                        maxRatio = maxAspectRatio,
                    )
                    loadedState.value = true
                },
                onError = {
                    loadedState.value = false
                },
                modifier = Modifier.matchParentSize(),
            )
        }
        overlayContent?.invoke(this)
    }
}

@Composable
fun EditorialStoryCard(
    story: Story,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = NoirTheme.palette
    val compact = NoirTheme.density == DensityMode.COMPACT

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(NoirRadius.card),
        color = palette.bgSurface,
        border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
    ) {
        Row(
            modifier = Modifier.padding(if (compact) NoirSpacing.sm else NoirSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(NoirSpacing.sm),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
                    Text(
                        text = story.publisher.substringBefore('·').trim(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text("·", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Text(story.date, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                Spacer(Modifier.height(NoirSpacing.xxs))
                Text(
                    text = story.title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = if (compact) 16.sp else 18.sp,
                        lineHeight = if (compact) 21.sp else 23.sp,
                    ),
                    color = if (story.isRead) palette.textMuted else palette.textPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!compact && story.summary.isNotBlank()) {
                    Spacer(Modifier.height(NoirSpacing.xxs))
                    Text(
                        text = story.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(NoirSpacing.xs))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = story.readTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onToggleSave, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = if (story.isSaved) NoirIcons.BookmarkFilled else NoirIcons.Bookmark,
                            contentDescription = if (story.isSaved) "Remove bookmark" else "Save story",
                            tint = if (story.isSaved) palette.accentPrimary else palette.textSecondary,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
            if (story.poster.startsWith("https://")) {
                EditorialPoster(
                    story = story,
                    modifier = Modifier.size(width = 84.dp, height = 84.dp),
                )
            }
        }
    }
}

@Composable
fun EditorialEmptyState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val palette = NoirTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NoirRadius.card),
        color = palette.bgSurface,
        border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(NoirSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NoirSpacing.xs),
        ) {
            NoirBrandEmblem(color = palette.textSecondary.copy(alpha = 0.5f), modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(NoirSpacing.xxs))
            Text(title, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(NoirSpacing.xs))
                Surface(
                    shape = RoundedCornerShape(NoirRadius.control),
                    color = palette.activeBg,
                    border = BorderStroke(NoirStroke.hairline, palette.accentPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier.clickable(onClick = onAction),
                ) {
                    Text(
                        actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentPrimary,
                        modifier = Modifier.padding(horizontal = NoirSpacing.md, vertical = NoirSpacing.xs),
                    )
                }
            }
        }
    }
}

@Composable
fun EditorialLoadingSkeleton(modifier: Modifier = Modifier) {
    val palette = NoirTheme.palette
    val reducedMotion = NoirTheme.reducedMotion
    val alpha = if (reducedMotion) {
        0.55f
    } else {
        val inf = rememberInfiniteTransition(label = "skeleton")
        inf.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.72f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
            label = "skel_alpha",
        ).value
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(NoirSpacing.sm)) {
        repeat(3) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(NoirRadius.card),
                color = palette.bgSurface,
                border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
            ) {
                Column(modifier = Modifier.padding(NoirSpacing.md), verticalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
                    Box(Modifier.width(96.dp).height(10.dp).clip(RoundedCornerShape(2.dp)).background(palette.bgSurface2.copy(alpha = alpha)))
                    Box(Modifier.fillMaxWidth(0.92f).height(18.dp).clip(RoundedCornerShape(2.dp)).background(palette.bgSurface2.copy(alpha = alpha)))
                    Box(Modifier.fillMaxWidth(0.68f).height(14.dp).clip(RoundedCornerShape(2.dp)).background(palette.bgSurface2.copy(alpha = alpha)))
                }
            }
        }
    }
}

@Composable
fun NoirSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = NoirTheme.palette
    val thumbOffset by animateDpAsState(targetValue = if (checked) 18.dp else 2.dp, label = "sw_offset")
    val trackColor by animateColorAsState(targetValue = if (checked) palette.accentPrimary else palette.bgSurface2, label = "sw_track")

    Box(
        modifier = modifier
            .size(width = 42.dp, height = 24.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(NoirStroke.thin, if (checked) palette.accentPrimary else palette.borderSubtle, CircleShape)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(18.dp)
                .clip(CircleShape)
                .background(if (checked) palette.accentFg else palette.textMuted),
        )
    }
}

/**
 * Formats milliseconds into `M:SS` for audio playback indicators.
 */
fun formatAudioTimeMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

/**
 * Shared sub-screen top bar ensuring identical 56dp height, back hit target,
 * typography, and JOYRIDE chromatic hairline separator across every secondary screen.
 */
@Composable
fun NoirSubScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    val palette = NoirTheme.palette
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(NoirLayout.headerHeight)
                .padding(horizontal = NoirSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(NoirSpacing.minTouchTarget),
            ) {
                Icon(NoirIcons.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accentPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            trailing()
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
            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
        }
    }
}

/**
 * Unified filter pill replacing raw Material 3 FilterChip defaults across all screens.
 * Adapts consistently across all 6 themes, JOYRIDE Night Drive, and Minimal mode.
 */
@Composable
fun NoirFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = NoirTheme.palette
    val isMinimal = NoirTheme.isMinimal
    val shape = RoundedCornerShape(if (isMinimal) NoirRadius.pill else NoirRadius.control)
    val bg = when {
        selected -> palette.accentPrimary
        isMinimal -> Color.Transparent
        else -> palette.bgSurface
    }
    val fg = when {
        selected -> palette.accentFg
        else -> palette.textMuted
    }
    val borderColor = when {
        selected -> palette.accentPrimary
        isMinimal -> palette.divider
        else -> palette.borderSubtle
    }
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = bg,
        border = BorderStroke(NoirStroke.hairline, borderColor),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

/**
 * Sleek persistent 48dp mini audio bar floating cleanly above the dock whenever
 * Briefing or Article audio is actively loaded.
 */
@Composable
fun NoirMiniAudioBar(
    title: String,
    isPlaying: Boolean,
    isSynthesizing: Boolean,
    progress: Float,
    onTogglePlayPause: () -> Unit,
    onOpenBriefing: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = NoirTheme.palette
    val shape = RoundedCornerShape(NoirRadius.card)
    val borderColor = if (palette.isChromatic) palette.joyrideCyan.copy(alpha = 0.55f) else palette.accentPrimary.copy(alpha = 0.45f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .padding(horizontal = NoirSpacing.lg)
            .clip(shape)
            .clickable(onClick = onOpenBriefing),
        shape = shape,
        color = palette.bgElevated.copy(alpha = 0.96f),
        border = BorderStroke(NoirStroke.hairline, borderColor),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = NoirIcons.AudioWave,
                    contentDescription = null,
                    tint = palette.accentPrimary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (isSynthesizing) "Preparing audio…" else title,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = if (isPlaying) NoirIcons.Pause else NoirIcons.Play,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = NoirIcons.Close,
                        contentDescription = "Close audio player",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(palette.bgSurface2),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(2.dp)
                        .background(
                            if (palette.isChromatic) {
                                Brush.horizontalGradient(listOf(palette.joyrideViolet, palette.joyrideCyan))
                            } else {
                                Brush.horizontalGradient(listOf(palette.accentPrimary, palette.accentPrimary))
                            },
                        ),
                )
            }
        }
    }
}
