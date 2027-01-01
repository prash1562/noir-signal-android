package com.aioutofbox.radar.platform.notification

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Looper
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Safely fetches, validates, and downsamples remote HTTPS story thumbnails for native
 * Android system notifications (`BigPictureStyle` + collapsed `largeIcon`).
 *
 * Uses `RGB_565` capped at 800×450 (~720 KB max) so expanded hero banners stay crisp
 * without risking OOM or Binder `TransactionTooLargeException` on older Android devices.
 */
object NotificationThumbnailHelper {

    const val MAX_WIDTH = 800
    const val MAX_HEIGHT = 450
    const val MAX_IMAGE_BYTES = 5 * 1024 * 1024

    private val UNSUPPORTED_EXTENSIONS = listOf(".svg", ".svgz", ".ico")

    fun isValidThumbnailUrl(rawUrl: String?): Boolean {
        val url = rawUrl?.trim().orEmpty()
        if (!url.startsWith("https://")) return false
        return runCatching {
            val uri = URI(url)
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            if (host.isBlank() || !host.contains('.')) return false
            val path = uri.path?.lowercase(Locale.US).orEmpty()
            if (UNSUPPORTED_EXTENSIONS.any { path.endsWith(it) }) return false
            true
        }.getOrDefault(false)
    }

    fun isSupportedImageMimeType(contentType: String?): Boolean {
        val raw = contentType?.substringBefore(';')?.trim()?.lowercase(Locale.US).orEmpty()
        if (raw.isBlank()) return true // Some CDNs omit Content-Type; BitmapFactory still validates bytes
        if (raw.contains("svg") || raw.contains("xml")) return false
        return raw.startsWith("image/") || raw == "application/octet-stream"
    }

    fun computeInSampleSize(
        srcWidth: Int,
        srcHeight: Int,
        reqWidth: Int = MAX_WIDTH,
        reqHeight: Int = MAX_HEIGHT,
    ): Int {
        if (srcWidth <= 0 || srcHeight <= 0 || reqWidth <= 0 || reqHeight <= 0) return 1
        var inSampleSize = 1
        while (srcWidth / (inSampleSize * 2) >= reqWidth || srcHeight / (inSampleSize * 2) >= reqHeight) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    fun readBytesCapped(stream: InputStream, maxBytes: Int = MAX_IMAGE_BYTES): ByteArray? {
        val out = ByteArrayOutputStream(minOf(64 * 1024, maxBytes))
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray().takeIf { it.isNotEmpty() }
    }

    /**
     * Computes scaled dimensions preserving aspect ratio so neither dimension exceeds max bounds.
     */
    fun computeScaledDimensions(
        width: Int,
        height: Int,
        maxWidth: Int = MAX_WIDTH,
        maxHeight: Int = MAX_HEIGHT,
    ): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return 0 to 0
        if (width <= maxWidth && height <= maxHeight) return width to height
        val ratio = minOf(maxWidth.toFloat() / width, maxHeight.toFloat() / height)
        val outW = (width * ratio).toInt().coerceAtLeast(1)
        val outH = (height * ratio).toInt().coerceAtLeast(1)
        return outW to outH
    }

    fun downloadThumbnail(
        baseClient: OkHttpClient,
        rawUrl: String?,
    ): Bitmap? {
        if (!isValidThumbnailUrl(rawUrl)) return null
        val url = rawUrl!!.trim()

        // Never risk NetworkOnMainThreadException if invoked directly from UI thread
        val onMainThread = runCatching { Looper.getMainLooper() == Looper.myLooper() }.getOrDefault(false)
        if (onMainThread) return null

        val client = baseClient.newBuilder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS)
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Accept", "image/webp,image/png,image/jpeg,image/*;q=0.8")
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body ?: return null
                if (!isSupportedImageMimeType(response.header("Content-Type"))) return null
                val contentLength = body.contentLength()
                if (contentLength > MAX_IMAGE_BYTES) return null
                val bytes = body.byteStream().use { readBytesCapped(it, MAX_IMAGE_BYTES) } ?: return null
                decodeScaledBitmap(bytes)
            }
        }.getOrNull()
    }

    private fun decodeScaledBitmap(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_WIDTH, MAX_HEIGHT)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
        val (targetW, targetH) = computeScaledDimensions(decoded.width, decoded.height, MAX_WIDTH, MAX_HEIGHT)
        if (targetW == decoded.width && targetH == decoded.height) return decoded

        val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        if (scaled !== decoded) {
            decoded.recycle()
        }
        return scaled
    }
}
