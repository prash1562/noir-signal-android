package com.aioutofbox.radar.data.remote

import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min

sealed interface ConditionalFetchResult {
    data class Body(val content: String, val httpCode: Int) : ConditionalFetchResult
    data object NotModified : ConditionalFetchResult
    data class SkippedBackoff(val retryAfterMs: Long) : ConditionalFetchResult
    data class Failed(val httpCode: Int, val message: String) : ConditionalFetchResult
}

data class SourceCacheMeta(
    val etag: String? = null,
    val lastModified: String? = null,
    val consecutiveFailures: Int = 0,
    val nextAllowedMs: Long = 0L,
)

/**
 * Performs conditional HTTP GETs (`If-None-Match` / `If-Modified-Since`) with bounded body reads
 * and per-source exponential backoff on 429/403/5xx responses so the mobile client never hammers
 * rate-limited APIs or wastes bandwidth on unchanged RSS feeds.
 */
@Singleton
class ConditionalFetchClient @Inject constructor(
    baseClient: OkHttpClient,
) {
    private val client: OkHttpClient = baseClient.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val metaBySource = ConcurrentHashMap<String, SourceCacheMeta>()

    fun fetchText(
        sourceKey: String,
        url: String,
        acceptHeader: String = "application/rss+xml, application/atom+xml, application/xml, text/xml;q=0.9, */*;q=0.8",
        maxBytes: Int = 512 * 1024,
        ignoreConditional: Boolean = false,
        nowMs: Long = System.currentTimeMillis(),
    ): ConditionalFetchResult {
        if (!url.startsWith("https://")) {
            return ConditionalFetchResult.Failed(0, "Only HTTPS URLs permitted")
        }
        val meta = metaBySource[sourceKey] ?: SourceCacheMeta()
        if (!ignoreConditional && meta.nextAllowedMs > nowMs) {
            return ConditionalFetchResult.SkippedBackoff(meta.nextAllowedMs - nowMs)
        }

        val reqBuilder = Request.Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", acceptHeader)
            .header("User-Agent", "NOIR-SIGNAL-Android/4.6 (+https://github.com/prash1562/noir-signal-android)")

        if (!ignoreConditional) {
            meta.etag?.let { reqBuilder.header("If-None-Match", it) }
            meta.lastModified?.let { reqBuilder.header("If-Modified-Since", it) }
        }

        return try {
            client.newCall(reqBuilder.build()).execute().use { resp ->
                val code = resp.code
                when {
                    code == 304 -> {
                        metaBySource[sourceKey] = meta.copy(consecutiveFailures = 0, nextAllowedMs = 0L)
                        ConditionalFetchResult.NotModified
                    }
                    resp.isSuccessful -> {
                        val stream = resp.body?.byteStream()
                            ?: return ConditionalFetchResult.Failed(code, "Empty response")
                        val buf = ByteArray(maxBytes)
                        var readTotal = 0
                        while (readTotal < maxBytes) {
                            val n = stream.read(buf, readTotal, maxBytes - readTotal)
                            if (n <= 0) break
                            readTotal += n
                        }
                        val content = String(buf, 0, readTotal, Charsets.UTF_8)
                        metaBySource[sourceKey] = SourceCacheMeta(
                            etag = resp.header("ETag") ?: meta.etag,
                            lastModified = resp.header("Last-Modified") ?: meta.lastModified,
                            consecutiveFailures = 0,
                            nextAllowedMs = 0L,
                        )
                        ConditionalFetchResult.Body(content, code)
                    }
                    else -> {
                        val nextFails = meta.consecutiveFailures + 1
                        val waitMs = computeBackoffMs(nextFails, code)
                        metaBySource[sourceKey] = meta.copy(
                            consecutiveFailures = nextFails,
                            nextAllowedMs = nowMs + waitMs,
                        )
                        ConditionalFetchResult.Failed(code, "HTTP $code")
                    }
                }
            }
        } catch (t: Throwable) {
            val nextFails = meta.consecutiveFailures + 1
            val waitMs = computeBackoffMs(nextFails, 0)
            metaBySource[sourceKey] = meta.copy(
                consecutiveFailures = nextFails,
                nextAllowedMs = nowMs + waitMs,
            )
            ConditionalFetchResult.Failed(0, t.message?.take(80) ?: "Network error")
        }
    }

    fun isInBackoff(sourceKey: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        return (metaBySource[sourceKey]?.nextAllowedMs ?: 0L) > nowMs
    }

    fun recordFailure(sourceKey: String, httpCode: Int, nowMs: Long = System.currentTimeMillis()) {
        val meta = metaBySource[sourceKey] ?: SourceCacheMeta()
        val fails = meta.consecutiveFailures + 1
        metaBySource[sourceKey] = meta.copy(
            consecutiveFailures = fails,
            nextAllowedMs = nowMs + computeBackoffMs(fails, httpCode),
        )
    }

    fun recordSuccess(sourceKey: String) {
        val meta = metaBySource[sourceKey] ?: SourceCacheMeta()
        metaBySource[sourceKey] = meta.copy(consecutiveFailures = 0, nextAllowedMs = 0L)
    }

    companion object {
        /**
         * Exponential backoff protecting rate-limited (429/403) and flaky sources.
         */
        fun computeBackoffMs(consecutiveFailures: Int, httpCode: Int): Long {
            val f = consecutiveFailures.coerceAtLeast(1)
            return when {
                httpCode == 429 || httpCode == 403 -> min(30L * 60_000L, 5L * 60_000L * f)
                httpCode in 500..599 -> min(15L * 60_000L, 2L * 60_000L * f)
                else -> min(10L * 60_000L, 60_000L * f)
            }
        }
    }
}
