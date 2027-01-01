package com.aioutofbox.radar.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aioutofbox.radar.presentation.theme.NoirTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure, offline-safe vector brand marks for every major AI company & lab in NOIR SIGNAL Rankings.
 * Uses crisp geometric Canvas marks and editorial monogram tiles so logos render sharply at any
 * DPI across dark, light, and JOYRIDE themes with zero broken external image requests.
 */
@Composable
fun ProviderLogoBadge(
    provider: String,
    modelName: String = "",
    size: Dp = 32.dp,
    modifier: Modifier = Modifier,
) {
    val palette = NoirTheme.palette
    val key = "${provider.lowercase()} ${modelName.lowercase()}"
    val style = resolveBrandStyle(key)

    val containerBg = if (!palette.isLight) {
        style.accent.copy(alpha = 0.14f)
    } else {
        style.accent.copy(alpha = 0.11f)
    }
    val strokeColor = style.accent.copy(alpha = if (!palette.isLight) 0.34f else 0.28f)
    val iconColor = if (!palette.isLight) style.darkGlyph else style.lightGlyph

    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(size * 0.28f),
        color = containerBg,
        border = BorderStroke(0.75.dp, strokeColor),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (style.glyph != BrandGlyph.MONOGRAM) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(size * 0.22f),
                ) {
                    drawBrandGlyph(style.glyph, iconColor)
                }
            } else {
                Text(
                    text = style.monogram,
                    color = iconColor,
                    fontSize = (size.value * 0.34f).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    maxLines = 1,
                )
            }
        }
    }
}

private enum class BrandGlyph {
    OPENAI, ANTHROPIC, GOOGLE, META, DEEPSEEK, QWEN, MISTRAL, XAI,
    FLUX, MICROSOFT, NVIDIA, AMAZON, ELEVENLABS, COHERE, RUNWAY,
    MINIMAX, MOONSHOT, MIDJOURNEY, HUGGINGFACE, BYTEDANCE, STABILITY,
    MONOGRAM,
}

private data class BrandStyle(
    val glyph: BrandGlyph,
    val accent: Color,
    val darkGlyph: Color,
    val lightGlyph: Color,
    val monogram: String = "",
)

private fun resolveBrandStyle(key: String): BrandStyle = when {
    "openai" in key || "gpt-" in key || "sora" in key || "whisper" in key || key.contains(" o3") || key.contains(" o4") ->
        BrandStyle(BrandGlyph.OPENAI, Color(0xFF10A37F), Color(0xFF34D399), Color(0xFF047857))
    "anthropic" in key || "claude" in key ->
        BrandStyle(BrandGlyph.ANTHROPIC, Color(0xFFD97757), Color(0xFFEFA185), Color(0xFFB45334))
    "google" in key || "deepmind" in key || "gemini" in key || "veo" in key || "imagen" in key || "gemma" in key ->
        BrandStyle(BrandGlyph.GOOGLE, Color(0xFF4285F4), Color(0xFF7CB2FF), Color(0xFF1D4ED8))
    "meta" in key || "llama" in key ->
        BrandStyle(BrandGlyph.META, Color(0xFF0668E1), Color(0xFF60A5FA), Color(0xFF1E40AF))
    "deepseek" in key ->
        BrandStyle(BrandGlyph.DEEPSEEK, Color(0xFF4D6BFE), Color(0xFF8199FF), Color(0xFF3149CC))
    "alibaba" in key || "qwen" in key || "wan " in key || "qwq" in key ->
        BrandStyle(BrandGlyph.QWEN, Color(0xFF7C3AED), Color(0xFFA78BFA), Color(0xFF5B21B6))
    "mistral" in key || "codestral" in key || "devstral" in key || "pixtral" in key || "magistral" in key ->
        BrandStyle(BrandGlyph.MISTRAL, Color(0xFFFF7000), Color(0xFFFF9A45), Color(0xFFC2410C))
    "xai" in key || "grok" in key ->
        BrandStyle(BrandGlyph.XAI, Color(0xFFB9BEC4), Color(0xFFF3F0E9), Color(0xFF1F2937))
    "black forest" in key || "flux" in key ->
        BrandStyle(BrandGlyph.FLUX, Color(0xFFC6A15B), Color(0xFFE5C47F), Color(0xFF8F6B29))
    "microsoft" in key || "phi-" in key || "azure" in key || "trellis" in key || "harrier" in key ->
        BrandStyle(BrandGlyph.MICROSOFT, Color(0xFF00A4EF), Color(0xFF5CC8FF), Color(0xFF0369A1))
    "nvidia" in key || "gr00t" in key ->
        BrandStyle(BrandGlyph.NVIDIA, Color(0xFF76B900), Color(0xFF9BE124), Color(0xFF4D7C0F))
    "amazon" in key || "nova" in key ->
        BrandStyle(BrandGlyph.AMAZON, Color(0xFFFF9900), Color(0xFFFFBE55), Color(0xFFB45309))
    "elevenlabs" in key ->
        BrandStyle(BrandGlyph.ELEVENLABS, Color(0xFFEAE5DA), Color(0xFFF3F0E9), Color(0xFF18181B))
    "cohere" in key ->
        BrandStyle(BrandGlyph.COHERE, Color(0xFF39594D), Color(0xFF6EE7B7), Color(0xFF065F46))
    "runway" in key ->
        BrandStyle(BrandGlyph.RUNWAY, Color(0xFF94A3B8), Color(0xFFE2E8F0), Color(0xFF334155))
    "minimax" in key ->
        BrandStyle(BrandGlyph.MINIMAX, Color(0xFFF43F5E), Color(0xFFFB7185), Color(0xFFBE123C))
    "moonshot" in key || "kimi" in key ->
        BrandStyle(BrandGlyph.MOONSHOT, Color(0xFF38BDF8), Color(0xFF7DD3FC), Color(0xFF0284C7))
    "midjourney" in key ->
        BrandStyle(BrandGlyph.MIDJOURNEY, Color(0xFFC6A15B), Color(0xFFF3E2B8), Color(0xFF785B1E))
    "hugging face" in key || "smol" in key || "lerobot" in key ->
        BrandStyle(BrandGlyph.HUGGINGFACE, Color(0xFFFFD21E), Color(0xFFFDE047), Color(0xFFA16207))
    "bytedance" in key || "seedance" in key || "seedream" in key ->
        BrandStyle(BrandGlyph.BYTEDANCE, Color(0xFF06B6D4), Color(0xFF67E8F9), Color(0xFF0E7490))
    "stability" in key || "stable diffusion" in key || "spar3d" in key ->
        BrandStyle(BrandGlyph.STABILITY, Color(0xFFA855F7), Color(0xFFD8B4FE), Color(0xFF7E22CE))
    "zhipu" in key || "glm" in key || "cogvideo" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFF6366F1), Color(0xFFA5B4FC), Color(0xFF4338CA), "ZP")
    "tencent" in key || "hunyuan" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFF2563EB), Color(0xFF93C5FD), Color(0xFF1D4ED8), "HY")
    "kuaishou" in key || "kling" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFFFB923C), Color(0xFFFDBA74), Color(0xFFC2410C), "KL")
    "ideogram" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFFE879F9), Color(0xFFF0ABFC), Color(0xFFA21CAF), "ID")
    "recraft" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFFE11D48), Color(0xFFFDA4AF), Color(0xFF9F1239), "RC")
    "pika" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFFEC4899), Color(0xFFF9A8D4), Color(0xFFBE185D), "PK")
    "voyage" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFF14B8A6), Color(0xFF5EEAD4), Color(0xFF0F766E), "VY")
    "jina" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFFF43F5E), Color(0xFFFDA4AF), Color(0xFFBE123C), "JN")
    "baai" in key || "bge" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFF3B82F6), Color(0xFF93C5FD), Color(0xFF1D4ED8), "BG")
    "cartesia" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFF10B981), Color(0xFF6EE7B7), Color(0xFF047857), "CT")
    "deepgram" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFF13EF93), Color(0xFF6EE7B7), Color(0xFF047857), "DG")
    "hume" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFFF59E0B), Color(0xFFFCD34D), Color(0xFFB45309), "HM")
    "meshy" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFF84CC16), Color(0xFFBEF264), Color(0xFF4D7C0F), "MS")
    "tripo" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFF8B5CF6), Color(0xFFC4B5FD), Color(0xFF6D28D9), "TR")
    "deemos" in key || "rodin" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFFC6A15B), Color(0xFFEBD29A), Color(0xFF8F6B29), "RD")
    "luma" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFF38BDF8), Color(0xFFBAE6FD), Color(0xFF0369A1), "LM")
    "figure" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFFCBD5E1), Color(0xFFF1F5F9), Color(0xFF334155), "FG")
    "physical" in key ->
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFFF97316), Color(0xFFFDBA74), Color(0xFFC2410C), "π0")
    else -> {
        val initials = key.split(Regex("""\s+"""))
            .filter { it.isNotBlank() && it[0].isLetter() }
            .take(2)
            .joinToString("") { it[0].uppercaseChar().toString() }
            .ifBlank { "AI" }
        BrandStyle(BrandGlyph.MONOGRAM, Color(0xFFC6A15B), Color(0xFFE5C47F), Color(0xFF7D5F24), initials)
    }
}

private fun DrawScope.drawBrandGlyph(glyph: BrandGlyph, color: Color) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val r = minOf(w, h) / 2f
    val strokeW = maxOf(1.6f, r * 0.22f)

    when (glyph) {
        BrandGlyph.OPENAI -> {
            // Clean 6-petal rosette ring
            val petalR = r * 0.56f
            val offsetR = r * 0.34f
            for (i in 0 until 6) {
                val a = (i * 60.0) * PI / 180.0
                val px = cx + (cos(a) * offsetR).toFloat()
                val py = cy + (sin(a) * offsetR).toFloat()
                drawCircle(color, radius = petalR * 0.68f, center = Offset(px, py), style = Stroke(width = strokeW * 0.72f))
            }
        }
        BrandGlyph.ANTHROPIC -> {
            // Warm editorial 7-ray radial spark
            val rays = 7
            for (i in 0 until rays) {
                val a = (i * (360.0 / rays) - 90.0) * PI / 180.0
                val inner = r * 0.16f
                val outer = if (i % 2 == 0) r * 0.96f else r * 0.76f
                drawLine(
                    color = color,
                    start = Offset(cx + (cos(a) * inner).toFloat(), cy + (sin(a) * inner).toFloat()),
                    end = Offset(cx + (cos(a) * outer).toFloat(), cy + (sin(a) * outer).toFloat()),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round,
                )
            }
        }
        BrandGlyph.GOOGLE -> {
            // 4-point Gemini diamond star
            val path = Path().apply {
                moveTo(cx, cy - r * 0.95f)
                quadraticTo(cx, cy, cx + r * 0.95f, cy)
                quadraticTo(cx, cy, cx, cy + r * 0.95f)
                quadraticTo(cx, cy, cx - r * 0.95f, cy)
                quadraticTo(cx, cy, cx, cy - r * 0.95f)
                close()
            }
            drawPath(path, color)
        }
        BrandGlyph.META -> {
            // Minimal infinity loop
            val path = Path().apply {
                moveTo(cx, cy)
                cubicTo(cx - r * 0.45f, cy - r * 0.68f, cx - r * 0.98f, cy - r * 0.15f, cx - r * 0.85f, cy + r * 0.25f)
                cubicTo(cx - r * 0.72f, cy + r * 0.6f, cx - r * 0.25f, cy + r * 0.35f, cx, cy)
                cubicTo(cx + r * 0.25f, cy - r * 0.35f, cx + r * 0.72f, cy - r * 0.6f, cx + r * 0.85f, cy - r * 0.25f)
                cubicTo(cx + r * 0.98f, cy + r * 0.15f, cx + r * 0.45f, cy + r * 0.68f, cx, cy)
            }
            drawPath(path, color, style = Stroke(width = strokeW * 0.92f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        BrandGlyph.DEEPSEEK -> {
            // Twin geometric wave arcs
            val wave1 = Path().apply {
                moveTo(cx - r * 0.9f, cy + r * 0.05f)
                cubicTo(cx - r * 0.35f, cy - r * 0.75f, cx + r * 0.35f, cy + r * 0.65f, cx + r * 0.9f, cy - r * 0.15f)
            }
            val wave2 = Path().apply {
                moveTo(cx - r * 0.72f, cy + r * 0.55f)
                cubicTo(cx - r * 0.15f, cy - r * 0.08f, cx + r * 0.25f, cy + r * 0.85f, cx + r * 0.78f, cy + r * 0.28f)
            }
            drawPath(wave1, color, style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round))
            drawPath(wave2, color.copy(alpha = 0.75f), style = Stroke(width = strokeW * 0.75f, cap = StrokeCap.Round))
        }
        BrandGlyph.QWEN -> {
            // Sharp hexagonal Q-mark
            val hex = Path().apply {
                for (i in 0 until 6) {
                    val a = (i * 60.0 - 90.0) * PI / 180.0
                    val x = cx + (cos(a) * r * 0.84f).toFloat()
                    val y = cy + (sin(a) * r * 0.84f).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(hex, color, style = Stroke(width = strokeW * 0.85f, join = StrokeJoin.Round))
            drawLine(color, Offset(cx + r * 0.18f, cy + r * 0.18f), Offset(cx + r * 0.82f, cy + r * 0.82f), strokeWidth = strokeW, cap = StrokeCap.Round)
        }
        BrandGlyph.MISTRAL -> {
            // Stepped pixel M silhouette
            val u = w / 5f
            val v = h / 5f
            drawRect(color, Offset(0f, 0.5f * v), Size(u, v))
            drawRect(color, Offset(4f * u, 0.5f * v), Size(u, v))
            drawRect(color, Offset(0f, 1.6f * v), Size(2f * u, v))
            drawRect(color, Offset(3f * u, 1.6f * v), Size(2f * u, v))
            drawRect(color, Offset(0f, 2.7f * v), Size(5f * u, v * 0.95f))
            drawRect(color, Offset(0f, 3.8f * v), Size(u, v * 0.8f))
            drawRect(color, Offset(4f * u, 3.8f * v), Size(u, v * 0.8f))
        }
        BrandGlyph.XAI -> {
            // Diagonal slash & counter-stroke
            drawLine(color, Offset(w * 0.18f, h * 0.85f), Offset(w * 0.82f, h * 0.15f), strokeWidth = strokeW * 1.15f, cap = StrokeCap.Round)
            drawLine(color.copy(alpha = 0.72f), Offset(w * 0.22f, h * 0.2f), Offset(w * 0.45f, h * 0.46f), strokeWidth = strokeW * 0.9f, cap = StrokeCap.Round)
            drawLine(color.copy(alpha = 0.72f), Offset(w * 0.56f, h * 0.58f), Offset(w * 0.80f, h * 0.84f), strokeWidth = strokeW * 0.9f, cap = StrokeCap.Round)
        }
        BrandGlyph.FLUX -> {
            // Architectural double triangle stack
            val outer = Path().apply {
                moveTo(cx, cy - r * 0.85f)
                lineTo(cx + r * 0.86f, cy + r * 0.7f)
                lineTo(cx - r * 0.86f, cy + r * 0.7f)
                close()
            }
            val inner = Path().apply {
                moveTo(cx, cy - r * 0.1f)
                lineTo(cx + r * 0.4f, cy + r * 0.7f)
                lineTo(cx - r * 0.4f, cy + r * 0.7f)
                close()
            }
            drawPath(outer, color, style = Stroke(width = strokeW * 0.85f, join = StrokeJoin.Round))
            drawPath(inner, color)
        }
        BrandGlyph.MICROSOFT -> {
            val gap = w * 0.1f
            val tile = (w - gap) / 2f
            drawRoundRect(color, Offset(0f, 0f), Size(tile, tile), CornerRadius(2f, 2f))
            drawRoundRect(color.copy(alpha = 0.82f), Offset(tile + gap, 0f), Size(tile, tile), CornerRadius(2f, 2f))
            drawRoundRect(color.copy(alpha = 0.78f), Offset(0f, tile + gap), Size(tile, tile), CornerRadius(2f, 2f))
            drawRoundRect(color.copy(alpha = 0.65f), Offset(tile + gap, tile + gap), Size(tile, tile), CornerRadius(2f, 2f))
        }
        BrandGlyph.NVIDIA -> {
            val eye = Path().apply {
                moveTo(w * 0.06f, cy)
                quadraticTo(cx, h * 0.06f, w * 0.94f, cy)
                quadraticTo(cx, h * 0.94f, w * 0.06f, cy)
                close()
            }
            drawPath(eye, color, style = Stroke(width = strokeW * 0.88f, join = StrokeJoin.Round))
            drawCircle(color, radius = r * 0.34f, center = Offset(cx, cy))
        }
        BrandGlyph.AMAZON -> {
            drawLine(color, Offset(w * 0.28f, h * 0.22f), Offset(w * 0.72f, h * 0.22f), strokeWidth = strokeW, cap = StrokeCap.Round)
            val smile = Path().apply {
                moveTo(w * 0.12f, h * 0.56f)
                quadraticTo(cx, h * 0.92f, w * 0.88f, h * 0.56f)
            }
            drawPath(smile, color, style = Stroke(width = strokeW * 1.05f, cap = StrokeCap.Round))
        }
        BrandGlyph.ELEVENLABS -> {
            drawRoundRect(color, Offset(w * 0.22f, h * 0.12f), Size(w * 0.2f, h * 0.76f), CornerRadius(3f, 3f))
            drawRoundRect(color, Offset(w * 0.58f, h * 0.12f), Size(w * 0.2f, h * 0.76f), CornerRadius(3f, 3f))
        }
        BrandGlyph.COHERE -> {
            drawRoundRect(color, Offset(w * 0.08f, h * 0.18f), Size(w * 0.84f, h * 0.26f), CornerRadius(8f, 8f))
            drawRoundRect(color.copy(alpha = 0.78f), Offset(w * 0.08f, h * 0.56f), Size(w * 0.52f, h * 0.26f), CornerRadius(8f, 8f))
            drawCircle(color, radius = r * 0.26f, center = Offset(w * 0.79f, h * 0.69f))
        }
        BrandGlyph.RUNWAY -> {
            drawRoundRect(color, Offset(w * 0.14f, h * 0.12f), Size(w * 0.22f, h * 0.76f), CornerRadius(3f, 3f))
            drawLine(color, Offset(w * 0.36f, h * 0.26f), Offset(w * 0.84f, h * 0.26f), strokeWidth = strokeW, cap = StrokeCap.Round)
            drawLine(color, Offset(w * 0.44f, h * 0.5f), Offset(w * 0.84f, h * 0.84f), strokeWidth = strokeW, cap = StrokeCap.Round)
        }
        BrandGlyph.MINIMAX -> {
            drawRoundRect(color, Offset(w * 0.08f, h * 0.32f), Size(w * 0.18f, h * 0.36f), CornerRadius(4f, 4f))
            drawRoundRect(color, Offset(w * 0.41f, h * 0.12f), Size(w * 0.18f, h * 0.76f), CornerRadius(4f, 4f))
            drawRoundRect(color, Offset(w * 0.74f, h * 0.28f), Size(w * 0.18f, h * 0.44f), CornerRadius(4f, 4f))
        }
        BrandGlyph.MOONSHOT -> {
            drawCircle(color, radius = r * 0.78f, center = Offset(cx, cy))
            drawCircle(Color(0xFF14171D), radius = r * 0.56f, center = Offset(cx + r * 0.32f, cy - r * 0.22f))
        }
        BrandGlyph.MIDJOURNEY -> {
            val sail1 = Path().apply {
                moveTo(w * 0.22f, h * 0.72f)
                quadraticTo(w * 0.36f, h * 0.35f, w * 0.48f, h * 0.14f)
                quadraticTo(w * 0.54f, h * 0.45f, w * 0.42f, h * 0.72f)
                close()
            }
            val sail2 = Path().apply {
                moveTo(w * 0.56f, h * 0.72f)
                quadraticTo(w * 0.68f, h * 0.42f, w * 0.74f, h * 0.26f)
                quadraticTo(w * 0.82f, h * 0.5f, w * 0.76f, h * 0.72f)
                close()
            }
            drawPath(sail1, color, style = Stroke(width = strokeW * 0.7f, join = StrokeJoin.Round))
            drawPath(sail2, color, style = Stroke(width = strokeW * 0.7f, join = StrokeJoin.Round))
            drawLine(color, Offset(w * 0.12f, h * 0.84f), Offset(w * 0.88f, h * 0.84f), strokeWidth = strokeW * 0.85f, cap = StrokeCap.Round)
        }
        BrandGlyph.HUGGINGFACE -> {
            drawCircle(color, radius = r * 0.82f, center = Offset(cx, cy), style = Stroke(width = strokeW * 0.82f))
            drawCircle(color, radius = r * 0.14f, center = Offset(cx - r * 0.28f, cy - r * 0.16f))
            drawCircle(color, radius = r * 0.14f, center = Offset(cx + r * 0.28f, cy - r * 0.16f))
            val smile = Path().apply {
                moveTo(cx - r * 0.35f, cy + r * 0.22f)
                quadraticTo(cx, cy + r * 0.55f, cx + r * 0.35f, cy + r * 0.22f)
            }
            drawPath(smile, color, style = Stroke(width = strokeW * 0.75f, cap = StrokeCap.Round))
        }
        BrandGlyph.BYTEDANCE -> {
            drawRoundRect(color, Offset(w * 0.08f, h * 0.18f), Size(w * 0.16f, h * 0.64f), CornerRadius(3f, 3f))
            drawRoundRect(color, Offset(w * 0.32f, h * 0.38f), Size(w * 0.16f, h * 0.44f), CornerRadius(3f, 3f))
            drawRoundRect(color, Offset(w * 0.56f, h * 0.28f), Size(w * 0.16f, h * 0.54f), CornerRadius(3f, 3f))
            drawRoundRect(color, Offset(w * 0.80f, h * 0.10f), Size(w * 0.16f, h * 0.72f), CornerRadius(3f, 3f))
        }
        BrandGlyph.STABILITY -> {
            val s = Path().apply {
                moveTo(w * 0.78f, h * 0.2f)
                cubicTo(w * 0.2f, h * 0.08f, w * 0.18f, h * 0.48f, cx, cy)
                cubicTo(w * 0.82f, h * 0.52f, w * 0.8f, h * 0.92f, w * 0.22f, h * 0.8f)
            }
            drawPath(s, color, style = Stroke(width = strokeW * 1.05f, cap = StrokeCap.Round))
        }
        BrandGlyph.MONOGRAM -> Unit
    }
}
