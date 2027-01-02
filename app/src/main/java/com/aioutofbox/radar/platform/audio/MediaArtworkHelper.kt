package com.aioutofbox.radar.platform.audio

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import com.aioutofbox.radar.platform.notification.NotificationThumbnailHelper
import okhttp3.OkHttpClient
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Produces compact 512×512 JPEG artwork bytes for Media3 `MediaMetadata.setArtworkData(...)`
 * so the Android Quick Settings & lock-screen media cards look rich and cohesive:
 * - Downloads & center-crops the story's HTTPS poster when available.
 * - Falls back to a bespoke NOIR SIGNAL obsidian-gold editorial emblem card (never a blank circle).
 */
object MediaArtworkHelper {
    private const val SIZE = 512
    private val cache = ConcurrentHashMap<String, ByteArray>()

    @Volatile
    private var cachedFallbackBytes: ByteArray? = null

    fun resolveArtworkBytes(
        okHttpClient: OkHttpClient,
        storyId: String,
        posterUrl: String?,
        isChromatic: Boolean = false,
    ): ByteArray {
        val key = "${storyId}_${posterUrl.orEmpty()}_$isChromatic"
        cache[key]?.let { return it }

        val downloaded = if (!posterUrl.isNullOrBlank()) {
            runCatching {
                NotificationThumbnailHelper.downloadThumbnail(okHttpClient, posterUrl)
            }.getOrNull()
        } else null

        val bytes = if (downloaded != null) {
            centerCropAndEncode(downloaded).also {
                if (cache.size > 24) cache.clear()
                cache[key] = it
            }
        } else {
            getFallbackArtwork(isChromatic)
        }
        return bytes
    }

    fun getFallbackArtwork(isChromatic: Boolean = false): ByteArray {
        if (!isChromatic) {
            cachedFallbackBytes?.let { return it }
        }
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        bgPaint.shader = if (isChromatic) {
            LinearGradient(
                0f, 0f, SIZE.toFloat(), SIZE.toFloat(),
                intArrayOf(Color.parseColor("#181326"), Color.parseColor("#2A183D"), Color.parseColor("#122633")),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        } else {
            LinearGradient(
                0f, 0f, SIZE.toFloat(), SIZE.toFloat(),
                intArrayOf(Color.parseColor("#101114"), Color.parseColor("#1B1D21"), Color.parseColor("#2A2218")),
                floatArrayOf(0f, 0.6f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), bgPaint)

        // Subtle radial gold/violet accent ring behind the NOIR SIGNAL emblem
        val accentColor = if (isChromatic) Color.parseColor("#9B72FF") else Color.parseColor("#C6A15B")
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            color = accentColor
            alpha = 90
        }
        canvas.drawCircle(SIZE / 2f, SIZE / 2f, SIZE * 0.31f, ringPaint)

        val innerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = accentColor
            alpha = 45
        }
        canvas.drawCircle(SIZE / 2f, SIZE / 2f, SIZE * 0.39f, innerRing)

        // Geometric NOIR SIGNAL framed star emblem
        val sq = SIZE * 0.145f
        val cx = SIZE / 2f
        val cy = SIZE / 2f
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 10f
            color = accentColor
        }
        canvas.drawRect(cx - sq, cy - sq, cx + sq, cy + sq, framePaint)

        val starPath = Path().apply {
            val rOuter = sq * 0.62f
            val rInner = sq * 0.18f
            moveTo(cx, cy - rOuter)
            lineTo(cx + rInner, cy - rInner)
            lineTo(cx + rOuter, cy)
            lineTo(cx + rInner, cy + rInner)
            lineTo(cx, cy + rOuter)
            lineTo(cx - rInner, cy + rInner)
            lineTo(cx - rOuter, cy)
            lineTo(cx - rInner, cy - rInner)
            close()
        }
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#EAE5DA")
        }
        canvas.drawPath(starPath, starPaint)

        // Crisp subtle brand wordmark at bottom
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 26f
            letterSpacing = 0.28f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
            alpha = 215
        }
        canvas.drawText("NOIR SIGNAL", cx, SIZE * 0.86f, labelPaint)

        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
        val bytes = out.toByteArray()
        bmp.recycle()
        if (!isChromatic) cachedFallbackBytes = bytes
        return bytes
    }

    private fun centerCropAndEncode(src: Bitmap): ByteArray {
        val side = minOf(src.width, src.height).coerceAtLeast(1)
        val x = ((src.width - side) / 2).coerceAtLeast(0)
        val y = ((src.height - side) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(src, x, y, side, side)
        val scaled = if (side != SIZE) {
            Bitmap.createScaledBitmap(cropped, SIZE, SIZE, true).also {
                if (cropped !== src) cropped.recycle()
            }
        } else {
            cropped
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        val bytes = out.toByteArray()
        if (scaled !== src) scaled.recycle()
        return bytes
    }
}
