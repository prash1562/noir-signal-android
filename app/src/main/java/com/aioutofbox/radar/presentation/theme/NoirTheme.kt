package com.aioutofbox.radar.presentation.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalNoirPalette = staticCompositionLocalOf { NoirObsidianPalette }
val LocalDensityMode = staticCompositionLocalOf { DensityMode.EDITORIAL }
val LocalReducedMotion = staticCompositionLocalOf { false }

object NoirTheme {
    val palette: NoirPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalNoirPalette.current

    val density: DensityMode
        @Composable
        @ReadOnlyComposable
        get() = LocalDensityMode.current

    val isMinimal: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalDensityMode.current == DensityMode.MINIMAL

    val reducedMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReducedMotion.current
}

private fun NoirPalette.toMaterialColorScheme(): ColorScheme = if (isLight) {
    lightColorScheme(
        primary = accentPrimary,
        onPrimary = accentFg,
        secondary = accentSecondary,
        onSecondary = Color.White,
        background = bgApp,
        onBackground = textPrimary,
        surface = bgSurface,
        onSurface = textPrimary,
        surfaceVariant = bgSurface2,
        onSurfaceVariant = textMuted,
        outline = borderSubtle,
        outlineVariant = divider,
        error = error,
        onError = Color.White,
    )
} else {
    darkColorScheme(
        primary = accentPrimary,
        onPrimary = accentFg,
        secondary = accentSecondary,
        onSecondary = textPrimary,
        background = bgApp,
        onBackground = textPrimary,
        surface = bgSurface,
        onSurface = textPrimary,
        surfaceVariant = bgSurface2,
        onSurfaceVariant = textMuted,
        outline = borderSubtle,
        outlineVariant = divider,
        error = error,
        onError = Color.White,
    )
}

@Composable
fun NoirSignalTheme(
    appearanceMode: AppearanceMode = AppearanceMode.DARK,
    selectedThemeId: NoirThemeId = NoirThemeId.NOIR_OBSIDIAN,
    densityMode: DensityMode = DensityMode.EDITORIAL,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isLightMode = resolveIsLightMode(appearanceMode, systemDark)
    val resolvedId = resolveActiveTheme(appearanceMode, selectedThemeId, systemDark)
    val target = paletteForTheme(resolvedId, isLight = isLightMode)

    val animDuration = if (reducedMotion) 0 else NoirMotion.standardMs
    val animSpec = tween<Color>(durationMillis = animDuration, easing = FastOutSlowInEasing)

    val animatedPalette = target.copy(
        bgApp = animateColorAsState(target.bgApp, animSpec, label = "bgApp").value,
        bgSurface = animateColorAsState(target.bgSurface, animSpec, label = "bgSurface").value,
        bgSurface2 = animateColorAsState(target.bgSurface2, animSpec, label = "bgSurface2").value,
        bgElevated = animateColorAsState(target.bgElevated, animSpec, label = "bgElevated").value,
        bgSidebar = animateColorAsState(target.bgSidebar, animSpec, label = "bgSidebar").value,
        textPrimary = animateColorAsState(target.textPrimary, animSpec, label = "textPrimary").value,
        textSecondary = animateColorAsState(target.textSecondary, animSpec, label = "textSecondary").value,
        textMuted = animateColorAsState(target.textMuted, animSpec, label = "textMuted").value,
        accentPrimary = animateColorAsState(target.accentPrimary, animSpec, label = "accentPrimary").value,
        accentSecondary = animateColorAsState(target.accentSecondary, animSpec, label = "accentSecondary").value,
        dockBg = animateColorAsState(target.dockBg, animSpec, label = "dockBg").value,
    )

    CompositionLocalProvider(
        LocalNoirPalette provides animatedPalette,
        LocalDensityMode provides densityMode,
        LocalReducedMotion provides reducedMotion,
    ) {
        MaterialTheme(
            colorScheme = animatedPalette.toMaterialColorScheme(),
            typography = NoirTypography,
            content = content,
        )
    }
}

/**
 * Restrained ambient backdrop. For JOYRIDE (Night Drive Edition), renders a cached
 * 4-point chromatic horizon glow + architectural dot-grid texture + subtle diagonal
 * light beams via drawWithCache (zero per-frame allocations or idle GPU churn).
 */
@Composable
fun NoirBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = NoirTheme.palette
    val isMinimal = NoirTheme.isMinimal

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgApp)
            .then(
                if (palette.isChromatic) {
                    Modifier.drawWithCache {
                        val w = size.width
                        val h = size.height
                        val glowAlphaScale = if (isMinimal) 0.55f else 1.0f

                        // 1. Rich 4-point Night Drive atmospheric horizon
                        val cViolet = Offset(w * 0.08f, h * 0.06f)
                        val cAqua = Offset(w * 0.94f, h * 0.14f)
                        val cMagenta = Offset(w * 0.86f, h * 0.88f)
                        val cAmber = Offset(w * 0.16f, h * 0.94f)

                        val bViolet = Brush.radialGradient(
                            colors = listOf(palette.joyrideViolet.copy(alpha = 0.24f * glowAlphaScale), Color.Transparent),
                            center = cViolet,
                            radius = w * 0.90f,
                        )
                        val bAqua = Brush.radialGradient(
                            colors = listOf(palette.joyrideCyan.copy(alpha = 0.15f * glowAlphaScale), Color.Transparent),
                            center = cAqua,
                            radius = w * 0.72f,
                        )
                        val bMagenta = Brush.radialGradient(
                            colors = listOf(palette.joyrideCoral.copy(alpha = 0.16f * glowAlphaScale), Color.Transparent),
                            center = cMagenta,
                            radius = w * 0.76f,
                        )
                        val bAmber = Brush.radialGradient(
                            colors = listOf(palette.joyrideAmber.copy(alpha = 0.10f * glowAlphaScale), Color.Transparent),
                            center = cAmber,
                            radius = w * 0.60f,
                        )

                        // 2. Subtle architectural dot-grid & soft diagonal synth-horizon lines
                        val dotStep = 28.dp.toPx()
                        val dotRadius = 1.1.dp.toPx()
                        val dotColor = if (palette.isLight) {
                            palette.joyrideViolet.copy(alpha = if (isMinimal) 0.05f else 0.09f)
                        } else {
                            Color(0xFFD5C9FF).copy(alpha = if (isMinimal) 0.04f else 0.075f)
                        }
                        val streakBrush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                palette.joyrideCyan.copy(alpha = if (isMinimal) 0.04f else 0.08f),
                                palette.joyrideViolet.copy(alpha = if (isMinimal) 0.03f else 0.06f),
                                Color.Transparent,
                            ),
                            start = Offset(0f, h * 0.28f),
                            end = Offset(w, h * 0.12f),
                        )
                        val horizonBand = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                palette.joyrideViolet.copy(alpha = if (isMinimal) 0.04f else 0.07f),
                                Color.Transparent,
                            ),
                            startY = h * 0.72f,
                            endY = h,
                        )

                        onDrawBehind {
                            drawCircle(brush = bViolet, radius = w * 0.90f, center = cViolet)
                            drawCircle(brush = bAqua, radius = w * 0.72f, center = cAqua)
                            drawCircle(brush = bMagenta, radius = w * 0.76f, center = cMagenta)
                            drawCircle(brush = bAmber, radius = w * 0.60f, center = cAmber)
                            drawRect(brush = horizonBand)

                            // Subtle diagonal night-drive light sheen
                            drawLine(
                                brush = streakBrush,
                                start = Offset(-w * 0.1f, h * 0.30f),
                                end = Offset(w * 1.1f, h * 0.10f),
                                strokeWidth = 1.2.dp.toPx(),
                            )
                            if (!isMinimal) {
                                // Delicate editorial dot-grid in upper viewport
                                var y = dotStep
                                val maxY = h * 0.56f
                                while (y < maxY) {
                                    var x = dotStep * 0.6f
                                    while (x < w) {
                                        drawCircle(color = dotColor, radius = dotRadius, center = Offset(x, y))
                                        x += dotStep
                                    }
                                    y += dotStep
                                }
                                // Whisper-subtle faint perspective horizon ribs at very bottom
                                val ribBaseY = h * 0.96f
                                for (i in 0..3) {
                                    val ry = ribBaseY - i * 18.dp.toPx()
                                    drawLine(
                                        color = palette.joyrideViolet.copy(alpha = 0.06f - i * 0.012f),
                                        start = Offset(0f, ry),
                                        end = Offset(w, ry),
                                        strokeWidth = 0.75.dp.toPx(),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        content()
    }
}
