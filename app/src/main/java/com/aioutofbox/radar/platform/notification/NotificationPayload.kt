package com.aioutofbox.radar.platform.notification

import com.aioutofbox.radar.domain.model.NotificationAlert
import java.net.URLEncoder

/**
 * Validated, backend-compatible notification payload supporting both WorkManager local
 * intelligence discovery and future Firebase Cloud Messaging (FCM) data messages.
 * Contains zero confidential tokens or API secrets.
 */
data class NotificationPayload(
    val notificationId: String,
    val storyId: String,
    val storyType: String,
    val title: String,
    val summary: String,
    val source: String,
    val publishedAt: String,
    val category: String,
    val deepLink: String,
    val imageUrl: String = "",
    val expiresAtMs: Long = 0L,
) {
    val isBreaking: Boolean
        get() = category.equals("breaking", ignoreCase = true)

    fun toAlert(nowMs: Long = System.currentTimeMillis()): NotificationAlert {
        val priority = when {
            isBreaking -> "CRITICAL"
            category.equals("launch", ignoreCase = true) || category.equals("models", ignoreCase = true) -> "HIGH"
            else -> "NORMAL"
        }
        return NotificationAlert(
            id = notificationId,
            storyId = storyId,
            title = title,
            body = summary,
            category = category.lowercase(),
            priority = priority,
            createdAt = nowMs,
            isRead = false,
            source = source,
            storyType = storyType,
            publishedAt = publishedAt,
            deepLink = deepLink,
            imageUrl = imageUrl,
            expiresAt = expiresAtMs,
        )
    }
}

sealed interface PayloadParseResult {
    data class Valid(val payload: NotificationPayload) : PayloadParseResult
    data class Invalid(val reason: String) : PayloadParseResult
}

object NotificationPayloadParser {

    const val DEFAULT_TTL_MS = 7L * 24L * 3600_000L

    fun buildCanonicalDeepLink(storyId: String): String =
        "noirsignal://story/${URLEncoder.encode(storyId, Charsets.UTF_8.name()).replace("+", "%20")}"

    /**
     * Parses and strictly validates raw string key-value maps (e.g. FCM `RemoteMessage.data`
     * or internal sync dispatch payloads). Rejects missing identifiers, insecure links,
     * and expired notifications cleanly.
     */
    fun parse(
        raw: Map<String, String?>,
        nowMs: Long = System.currentTimeMillis(),
    ): PayloadParseResult {
        val notificationId = raw["notification_id"]?.trim().orEmpty()
        val storyId = raw["story_id"]?.trim().orEmpty()
        val title = raw["title"]?.trim().orEmpty()

        if (notificationId.isBlank()) return PayloadParseResult.Invalid("Missing notification_id")
        if (storyId.isBlank()) return PayloadParseResult.Invalid("Missing story_id")
        if (title.isBlank()) return PayloadParseResult.Invalid("Missing title")

        val storyType = raw["story_type"]?.trim().takeUnless { it.isNullOrBlank() } ?: "article"
        val summary = raw["summary"]?.trim().takeUnless { it.isNullOrBlank() } ?: title
        val source = raw["source"]?.trim().takeUnless { it.isNullOrBlank() } ?: "NOIR SIGNAL"
        val publishedAt = raw["published_at"]?.trim().orEmpty()
        val category = raw["category"]?.trim().takeUnless { it.isNullOrBlank() }?.lowercase() ?: "general"

        val rawDeepLink = raw["deep_link"]?.trim().orEmpty()
        val safeDeepLink = if (rawDeepLink.startsWith("noirsignal://")) {
            rawDeepLink
        } else {
            buildCanonicalDeepLink(storyId)
        }

        val rawImage = raw["image_url"]?.trim().orEmpty()
        val safeImageUrl = if (rawImage.startsWith("https://")) rawImage else ""

        val expiresAtMs = raw["expires_at_ms"]?.toLongOrNull() ?: (nowMs + DEFAULT_TTL_MS)
        if (expiresAtMs in 1..nowMs) {
            return PayloadParseResult.Invalid("Notification expired")
        }

        return PayloadParseResult.Valid(
            NotificationPayload(
                notificationId = notificationId,
                storyId = storyId,
                storyType = storyType,
                title = title.take(180),
                summary = summary.take(400),
                source = source.take(64),
                publishedAt = publishedAt,
                category = category,
                deepLink = safeDeepLink,
                imageUrl = safeImageUrl,
                expiresAtMs = expiresAtMs,
            ),
        )
    }

    /** Resolves which of the 4 official Android notification channels handles a category. */
    fun channelForCategory(category: String): String = when (category.lowercase()) {
        "breaking" -> NoirNotificationManager.CHANNEL_BREAKING_ID
        "briefing" -> NoirNotificationManager.CHANNEL_DAILY_BRIEFING_ID
        "system" -> NoirNotificationManager.CHANNEL_SYSTEM_ID
        else -> NoirNotificationManager.CHANNEL_UPDATES_ID
    }
}
