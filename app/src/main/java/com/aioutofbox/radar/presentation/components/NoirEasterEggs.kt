package com.aioutofbox.radar.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aioutofbox.radar.presentation.theme.NoirIcons
import com.aioutofbox.radar.presentation.theme.NoirRadius
import com.aioutofbox.radar.presentation.theme.NoirSpacing
import com.aioutofbox.radar.presentation.theme.NoirStroke
import com.aioutofbox.radar.presentation.theme.NoirTheme

/**
 * Pure, unit-testable state machine for Easter Egg #5 (Dock Cipher).
 * Sequence: Saved (3) -> Live (1) -> Rankings (2) -> Home (0) within [windowMs].
 */
class DockCipherTracker(
    private val sequence: List<Int> = DEFAULT_SEQUENCE,
    private val windowMs: Long = 4_000L,
) {
    private var progress = 0
    private var firstTapMs = 0L

    fun onTabTap(index: Int, nowMs: Long): Boolean {
        if (progress > 0 && nowMs - firstTapMs > windowMs) {
            progress = 0
            firstTapMs = 0L
        }
        return if (index == sequence[progress]) {
            if (progress == 0) firstTapMs = nowMs
            progress++
            if (progress == sequence.size) {
                progress = 0
                firstTapMs = 0L
                true
            } else {
                false
            }
        } else {
            if (index == sequence[0]) {
                progress = 1
                firstTapMs = nowMs
            } else {
                progress = 0
                firstTapMs = 0L
            }
            false
        }
    }

    fun reset() {
        progress = 0
        firstTapMs = 0L
    }

    companion object {
        val DEFAULT_SEQUENCE = listOf(3, 1, 2, 0)
    }
}

/**
 * Returns true during late-night hours (00:00 through 03:59 local time) for Easter Egg #6.
 */
fun isNightOwlHour(hourOfDay: Int): Boolean = hourOfDay in 0..3

/**
 * Bespoke vector illustration of a cute owl wearing round reading glasses.
 * Adapts seamlessly to light, dark, and JOYRIDE themes with zero external bitmap assets.
 */
@Composable
fun CuteOwlReadingIllustration(
    modifier: Modifier = Modifier,
) {
    val palette = NoirTheme.palette
    val isLight = palette.isLight
    val isChromatic = palette.isChromatic

    val featherDark = when {
        isChromatic -> Color(0xFF2B2246)
        isLight -> Color(0xFF453D37)
        else -> Color(0xFF2E2A27)
    }
    val featherMid = when {
        isChromatic -> Color(0xFF463872)
        isLight -> Color(0xFF6B5D52)
        else -> Color(0xFF4A433C)
    }
    val bellyCream = when {
        isChromatic -> Color(0xFFEDE6FF)
        isLight -> Color(0xFFF6F1E6)
        else -> Color(0xFFEAE2D3)
    }
    val beakGold = if (isChromatic) Color(0xFFFFA961) else Color(0xFFE0A458)
    val frameGold = when {
        isChromatic -> Color(0xFF4EE7E2)
        isLight -> Color(0xFF231F1B)
        else -> Color(0xFFD5B16A)
    }
    val lensTint = when {
        isChromatic -> Color(0x448B6BFF)
        isLight -> Color(0x3379A2F5)
        else -> Color(0x33C6A15B)
    }
    val eyeInk = Color(0xFF15121B)
    val branchColor = if (isLight) Color(0xFF8C7765) else Color(0xFF5D534B)
    val cheekColor = if (isChromatic) Color(0x66FF5CA8) else Color(0x44E39582)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Cozy perch branch
        drawLine(
            color = branchColor,
            start = Offset(w * 0.14f, h * 0.89f),
            end = Offset(w * 0.86f, h * 0.86f),
            strokeWidth = w * 0.055f,
            cap = StrokeCap.Round,
        )
        // Tiny leaf sprig on the right
        val leaf = Path().apply {
            moveTo(w * 0.78f, h * 0.86f)
            quadraticTo(w * 0.86f, h * 0.76f, w * 0.90f, h * 0.79f)
            quadraticTo(w * 0.88f, h * 0.87f, w * 0.78f, h * 0.86f)
            close()
        }
        drawPath(leaf, color = if (isChromatic) palette.joyrideCyan.copy(alpha = 0.75f) else Color(0xFF6B8E6E))

        // Ear tufts
        val leftTuft = Path().apply {
            moveTo(w * 0.25f, h * 0.30f)
            lineTo(w * 0.21f, h * 0.10f)
            lineTo(w * 0.38f, h * 0.21f)
            close()
        }
        val rightTuft = Path().apply {
            moveTo(w * 0.75f, h * 0.30f)
            lineTo(w * 0.79f, h * 0.10f)
            lineTo(w * 0.62f, h * 0.21f)
            close()
        }
        drawPath(leftTuft, color = featherDark)
        drawPath(rightTuft, color = featherDark)

        // Plump rounded owl body
        drawRoundRect(
            color = featherDark,
            topLeft = Offset(w * 0.20f, h * 0.19f),
            size = Size(w * 0.60f, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.30f, w * 0.30f),
        )

        // Soft folded wings on sides
        drawOval(
            color = featherMid,
            topLeft = Offset(w * 0.16f, h * 0.45f),
            size = Size(w * 0.18f, h * 0.34f),
        )
        drawOval(
            color = featherMid,
            topLeft = Offset(w * 0.66f, h * 0.45f),
            size = Size(w * 0.18f, h * 0.34f),
        )

        // Soft cream belly oval
        drawOval(
            color = bellyCream,
            topLeft = Offset(w * 0.31f, h * 0.50f),
            size = Size(w * 0.38f, h * 0.33f),
        )

        // Tiny feather scallops on belly
        val scallopStroke = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
        val scallopColor = featherMid.copy(alpha = 0.42f)
        for (x in listOf(0.42f, 0.50f, 0.58f)) {
            drawArc(
                color = scallopColor,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * (x - 0.045f), h * 0.61f),
                size = Size(w * 0.09f, h * 0.06f),
                style = scallopStroke,
            )
        }
        for (x in listOf(0.46f, 0.54f)) {
            drawArc(
                color = scallopColor,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * (x - 0.045f), h * 0.69f),
                size = Size(w * 0.09f, h * 0.06f),
                style = scallopStroke,
            )
        }

        // Cream facial disc circles behind eyes
        drawCircle(color = bellyCream, radius = w * 0.165f, center = Offset(w * 0.37f, h * 0.38f))
        drawCircle(color = bellyCream, radius = w * 0.165f, center = Offset(w * 0.63f, h * 0.38f))

        // Rosy sleepy cheeks
        drawOval(color = cheekColor, topLeft = Offset(w * 0.24f, h * 0.44f), size = Size(w * 0.09f, h * 0.05f))
        drawOval(color = cheekColor, topLeft = Offset(w * 0.67f, h * 0.44f), size = Size(w * 0.09f, h * 0.05f))

        // Warm curious eyes
        val eyeR = w * 0.068f
        val leftEye = Offset(w * 0.38f, h * 0.385f)
        val rightEye = Offset(w * 0.62f, h * 0.385f)
        drawCircle(color = eyeInk, radius = eyeR, center = leftEye)
        drawCircle(color = eyeInk, radius = eyeR, center = rightEye)
        // Cute sparkle highlights
        drawCircle(color = Color.White, radius = eyeR * 0.36f, center = Offset(leftEye.x - eyeR * 0.30f, leftEye.y - eyeR * 0.30f))
        drawCircle(color = Color.White, radius = eyeR * 0.36f, center = Offset(rightEye.x - eyeR * 0.30f, rightEye.y - eyeR * 0.30f))
        drawCircle(color = Color.White.copy(alpha = 0.7f), radius = eyeR * 0.16f, center = Offset(leftEye.x + eyeR * 0.28f, leftEye.y + eyeR * 0.22f))
        drawCircle(color = Color.White.copy(alpha = 0.7f), radius = eyeR * 0.16f, center = Offset(rightEye.x + eyeR * 0.28f, rightEye.y + eyeR * 0.22f))

        // Cute tiny diamond beak
        val beak = Path().apply {
            moveTo(w * 0.455f, h * 0.44f)
            lineTo(w * 0.545f, h * 0.44f)
            lineTo(w * 0.50f, h * 0.535f)
            close()
        }
        drawPath(beak, color = beakGold)

        // Round reading glasses lenses + frames + bridge + temples
        val lensR = w * 0.135f
        val gStroke = Stroke(width = w * 0.030f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(color = lensTint, radius = lensR, center = leftEye)
        drawCircle(color = lensTint, radius = lensR, center = rightEye)
        // Subtle specular lens sheen
        drawLine(
            color = Color.White.copy(alpha = 0.45f),
            start = Offset(leftEye.x - lensR * 0.50f, leftEye.y - lensR * 0.15f),
            end = Offset(leftEye.x - lensR * 0.10f, leftEye.y - lensR * 0.55f),
            strokeWidth = w * 0.022f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White.copy(alpha = 0.45f),
            start = Offset(rightEye.x - lensR * 0.50f, rightEye.y - lensR * 0.15f),
            end = Offset(rightEye.x - lensR * 0.10f, rightEye.y - lensR * 0.55f),
            strokeWidth = w * 0.022f,
            cap = StrokeCap.Round,
        )
        drawCircle(color = frameGold, radius = lensR, center = leftEye, style = gStroke)
        drawCircle(color = frameGold, radius = lensR, center = rightEye, style = gStroke)
        // Bridge arch
        drawArc(
            color = frameGold,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.455f, h * 0.345f),
            size = Size(w * 0.09f, h * 0.06f),
            style = gStroke,
        )
        // Tiny side arms
        drawLine(frameGold, Offset(leftEye.x - lensR, leftEye.y - h * 0.01f), Offset(w * 0.18f, h * 0.35f), strokeWidth = w * 0.024f, cap = StrokeCap.Round)
        drawLine(frameGold, Offset(rightEye.x + lensR, rightEye.y - h * 0.01f), Offset(w * 0.82f, h * 0.35f), strokeWidth = w * 0.024f, cap = StrokeCap.Round)

        // Little cute talons clutching the perch
        val footStroke = Stroke(width = w * 0.028f, cap = StrokeCap.Round)
        drawLine(beakGold, Offset(w * 0.39f, h * 0.84f), Offset(w * 0.37f, h * 0.90f), strokeWidth = footStroke.width, cap = StrokeCap.Round)
        drawLine(beakGold, Offset(w * 0.43f, h * 0.84f), Offset(w * 0.43f, h * 0.90f), strokeWidth = footStroke.width, cap = StrokeCap.Round)
        drawLine(beakGold, Offset(w * 0.57f, h * 0.84f), Offset(w * 0.57f, h * 0.90f), strokeWidth = footStroke.width, cap = StrokeCap.Round)
        drawLine(beakGold, Offset(w * 0.61f, h * 0.84f), Offset(w * 0.63f, h * 0.90f), strokeWidth = footStroke.width, cap = StrokeCap.Round)
    }
}

/**
 * Easter Egg #6 — Cozy after-hours editorial card ("Hello Nightowl") with the cute reading owl.
 * Shows automatically from 00:00–03:59 local time or via tapping the Home date masthead 3 times.
 */
@Composable
fun NightOwlGreetingCard(
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = NoirTheme.palette
    val border = if (palette.isChromatic) {
        BorderStroke(
            NoirStroke.thin,
            Brush.linearGradient(listOf(palette.joyrideViolet.copy(alpha = 0.7f), palette.joyrideCyan.copy(alpha = 0.55f), palette.joyrideCoral.copy(alpha = 0.5f))),
        )
    } else {
        BorderStroke(NoirStroke.hairline, palette.accentPrimary.copy(alpha = 0.45f))
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NoirRadius.modal),
        color = palette.bgSurface,
        border = border,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NoirSpacing.md, vertical = NoirSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NoirSpacing.sm),
        ) {
            CuteOwlReadingIllustration(modifier = Modifier.size(64.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = "LATE EDITION · 00:00–04:00",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp, fontSize = 10.sp),
                    color = palette.accentPrimary,
                )
                Text(
                    text = "Hello Nightowl",
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                    color = palette.textPrimary,
                )
                Text(
                    text = "Quiet hours. The models don't sleep either.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
            if (onDismiss != null) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(
                        NoirIcons.Close,
                        contentDescription = "Dismiss Nightowl greeting",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

/**
 * Quiet badge displayed inside the Control Drawer once Easter Egg #5 (Dock Cipher) is unlocked.
 */
@Composable
fun SignalKeeperBadge(
    modifier: Modifier = Modifier,
) {
    val palette = NoirTheme.palette
    val borderColor = if (palette.isChromatic) palette.joyrideViolet.copy(alpha = 0.65f) else palette.semanticGold.copy(alpha = 0.55f)
    val accent = if (palette.isChromatic) palette.joyrideCyan else palette.semanticGold

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NoirRadius.control),
        color = if (palette.isChromatic) palette.joyrideViolet.copy(alpha = 0.14f) else palette.semanticGold.copy(alpha = 0.10f),
        border = BorderStroke(NoirStroke.hairline, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NoirBrandEmblem(color = accent, modifier = Modifier.size(12.dp))
            Text(
                text = "SIGNAL KEEPER",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp),
                color = accent,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "CIPHER 05",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.textSecondary,
            )
        }
    }
}
