package com.aioutofbox.radar

import com.aioutofbox.radar.platform.notification.NoirNotificationManager
import com.aioutofbox.radar.platform.notification.NotificationPayloadParser
import com.aioutofbox.radar.platform.notification.NotificationThumbnailHelper
import com.aioutofbox.radar.platform.notification.PayloadParseResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class NotificationSystemTest {

    @Test
    fun `payload parser accepts valid FCM style data map and sanitizes links`() {
        val now = 1_700_000_000_000L
        val raw = mapOf(
            "notification_id" to "ntf-101",
            "story_id" to "hf-Qwen/Qwen4-35B",
            "story_type" to "model",
            "title" to "Qwen4-35B Released",
            "summary" to "Open-weight MoE runs on 18 GB RAM.",
            "source" to "Hugging Face",
            "published_at" to "2026-12-23",
            "category" to "breaking",
            "deep_link" to "https://evil.example.com/hijack",
            "image_url" to "http://insecure.example.com/img.png",
        )
        val res = NotificationPayloadParser.parse(raw, nowMs = now)
        assertTrue(res is PayloadParseResult.Valid)
        val p = (res as PayloadParseResult.Valid).payload
        assertEquals("ntf-101", p.notificationId)
        assertTrue(p.deepLink.startsWith("noirsignal://story/"))
        assertEquals("", p.imageUrl) // insecure HTTP image stripped
        assertTrue(p.isBreaking)
        assertEquals("CRITICAL", p.toAlert(now).priority)
    }

    @Test
    fun `payload parser rejects missing ids, missing title, and expired payloads`() {
        val now = 1_700_000_000_000L
        assertTrue(NotificationPayloadParser.parse(mapOf("story_id" to "s1", "title" to "T"), now) is PayloadParseResult.Invalid)
        assertTrue(NotificationPayloadParser.parse(mapOf("notification_id" to "n1", "title" to "T"), now) is PayloadParseResult.Invalid)
        assertTrue(NotificationPayloadParser.parse(mapOf("notification_id" to "n1", "story_id" to "s1"), now) is PayloadParseResult.Invalid)
        assertTrue(
            NotificationPayloadParser.parse(
                mapOf(
                    "notification_id" to "n1",
                    "story_id" to "s1",
                    "title" to "Expired",
                    "expires_at_ms" to (now - 1000L).toString(),
                ),
                now,
            ) is PayloadParseResult.Invalid,
        )
    }

    @Test
    fun `channel router maps all 4 notification categories to dedicated channels`() {
        assertEquals(NoirNotificationManager.CHANNEL_BREAKING_ID, NotificationPayloadParser.channelForCategory("breaking"))
        assertEquals(NoirNotificationManager.CHANNEL_UPDATES_ID, NotificationPayloadParser.channelForCategory("launch"))
        assertEquals(NoirNotificationManager.CHANNEL_UPDATES_ID, NotificationPayloadParser.channelForCategory("papers"))
        assertEquals(NoirNotificationManager.CHANNEL_DAILY_BRIEFING_ID, NotificationPayloadParser.channelForCategory("briefing"))
        assertEquals(NoirNotificationManager.CHANNEL_SYSTEM_ID, NotificationPayloadParser.channelForCategory("system"))
    }

    @Test
    fun `thumbnail helper validates HTTPS raster URLs and MIME types strictly`() {
        assertTrue(NotificationThumbnailHelper.isValidThumbnailUrl("https://opengraph.githubassets.com/1/org/repo"))
        assertTrue(NotificationThumbnailHelper.isValidThumbnailUrl("https://cdn-thumbnails.huggingface.co/social-thumbnails/models/Qwen/Qwen3.png?w=800"))
        assertFalse(NotificationThumbnailHelper.isValidThumbnailUrl("http://example.com/image.png"))
        assertFalse(NotificationThumbnailHelper.isValidThumbnailUrl("https://example.com/logo.svg"))
        assertFalse(NotificationThumbnailHelper.isValidThumbnailUrl("https://example.com/favicon.ico"))
        assertFalse(NotificationThumbnailHelper.isValidThumbnailUrl(""))
        assertFalse(NotificationThumbnailHelper.isValidThumbnailUrl("https://localhost/img.png"))

        assertTrue(NotificationThumbnailHelper.isSupportedImageMimeType("image/jpeg; charset=utf-8"))
        assertTrue(NotificationThumbnailHelper.isSupportedImageMimeType("image/webp"))
        assertTrue(NotificationThumbnailHelper.isSupportedImageMimeType(null))
        assertFalse(NotificationThumbnailHelper.isSupportedImageMimeType("image/svg+xml"))
        assertFalse(NotificationThumbnailHelper.isSupportedImageMimeType("text/html"))
    }

    @Test
    fun `thumbnail helper downsamples oversized images and caps payload bytes`() {
        assertEquals(1, NotificationThumbnailHelper.computeInSampleSize(800, 450))
        assertEquals(2, NotificationThumbnailHelper.computeInSampleSize(1920, 1080))
        assertEquals(4, NotificationThumbnailHelper.computeInSampleSize(3840, 2160))

        val (w, h) = NotificationThumbnailHelper.computeScaledDimensions(1600, 900, 800, 450)
        assertEquals(800, w)
        assertEquals(450, h)

        val (nw, nh) = NotificationThumbnailHelper.computeScaledDimensions(640, 360, 800, 450)
        assertEquals(640, nw)
        assertEquals(360, nh)

        assertNotNull(NotificationThumbnailHelper.readBytesCapped(ByteArrayInputStream(ByteArray(128)), maxBytes = 256))
        assertNull(NotificationThumbnailHelper.readBytesCapped(ByteArrayInputStream(ByteArray(512)), maxBytes = 256))
    }
}
