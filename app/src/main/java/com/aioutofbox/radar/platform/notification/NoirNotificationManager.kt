package com.aioutofbox.radar.platform.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TaskStackBuilder
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.aioutofbox.radar.MainActivity
import com.aioutofbox.radar.R
import com.aioutofbox.radar.domain.model.NotificationAlert
import com.aioutofbox.radar.domain.model.NotificationPrefs
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.OkHttpClient
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Drop-in boundary for Firebase Cloud Messaging (FCM) data messages once a backend
 * sender and `google-services.json` are configured. Routes incoming payloads through
 * the exact same validation, deduplication, persistence, and channel rules as local alerts.
 */
interface PushNotificationBridge {
    fun onRemoteDataMessage(data: Map<String, String>): PayloadParseResult
}

data class ChannelDiagnostic(
    val id: String,
    val name: String,
    val importanceLabel: String,
    val enabled: Boolean,
)

data class NotificationDiagnostics(
    val systemNotificationsEnabled: Boolean,
    val postNotificationsGranted: Boolean,
    val fcmConfigured: Boolean,
    val fcmStatusLabel: String,
    val channels: List<ChannelDiagnostic>,
    val lastDeliveryStatus: String,
    val lastDeliveryDetail: String,
    val lastDeliveryAtMs: Long,
)

data class NotificationDeliveryResult(
    val posted: Boolean,
    val status: String,
    val detail: String,
)

@Singleton
class NoirNotificationManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
) : PushNotificationBridge {

    @Volatile private var lastDeliveryStatus: String = "IDLE"
    @Volatile private var lastDeliveryDetail: String = "No notification dispatched in this session."
    @Volatile private var lastDeliveryAtMs: Long = 0L

    private val brandLargeIcon: Bitmap? by lazy {
        runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.noir_notif_brand_large)
        }.getOrNull()
    }

    /**
     * Registers all 4 purpose-built NOIR SIGNAL notification channels on Android 8.0+.
     * Never overrides user-customized channel settings after creation.
     */
    fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val breaking = NotificationChannel(
                CHANNEL_BREAKING_ID,
                context.getString(R.string.notif_channel_breaking_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notif_channel_breaking_desc)
                enableLights(true)
                lightColor = 0xFFC6A15B.toInt()
                enableVibration(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }

            val updates = NotificationChannel(
                CHANNEL_UPDATES_ID,
                context.getString(R.string.notif_channel_updates_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notif_channel_updates_desc)
                enableLights(true)
                lightColor = 0xFFC6A15B.toInt()
            }

            val briefing = NotificationChannel(
                CHANNEL_DAILY_BRIEFING_ID,
                context.getString(R.string.notif_channel_briefing_sched_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notif_channel_briefing_sched_desc)
                setShowBadge(true)
            }

            val system = NotificationChannel(
                CHANNEL_SYSTEM_ID,
                context.getString(R.string.notif_channel_system_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.notif_channel_system_desc)
                setShowBadge(false)
            }

            nm.createNotificationChannels(listOf(breaking, updates, briefing, system))
        }
    }

    fun isPostNotificationsGranted(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun areNotificationsEnabled(): Boolean {
        val systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        return systemEnabled && isPostNotificationsGranted()
    }

    fun isChannelEnabled(channelId: String): Boolean {
        if (!areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = nm.getNotificationChannel(channelId) ?: return true
            return ch.importance != NotificationManager.IMPORTANCE_NONE
        }
        return true
    }

    fun getDiagnostics(): NotificationDiagnostics {
        ensureChannels()
        val sysEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val permGranted = isPostNotificationsGranted()
        val channelDefs = listOf(
            CHANNEL_BREAKING_ID to context.getString(R.string.notif_channel_breaking_name),
            CHANNEL_UPDATES_ID to context.getString(R.string.notif_channel_updates_name),
            CHANNEL_DAILY_BRIEFING_ID to context.getString(R.string.notif_channel_briefing_sched_name),
            CHANNEL_SYSTEM_ID to context.getString(R.string.notif_channel_system_name),
        )
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelStates = channelDefs.map { (id, fallbackName) ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = nm.getNotificationChannel(id)
                val imp = ch?.importance ?: NotificationManager.IMPORTANCE_DEFAULT
                val impLabel = when (imp) {
                    NotificationManager.IMPORTANCE_NONE -> "OFF"
                    NotificationManager.IMPORTANCE_MIN -> "MIN"
                    NotificationManager.IMPORTANCE_LOW -> "LOW"
                    NotificationManager.IMPORTANCE_DEFAULT -> "DEFAULT"
                    NotificationManager.IMPORTANCE_HIGH -> "HIGH"
                    else -> "ACTIVE"
                }
                ChannelDiagnostic(
                    id = id,
                    name = ch?.name?.toString()?.ifBlank { fallbackName } ?: fallbackName,
                    importanceLabel = impLabel,
                    enabled = sysEnabled && permGranted && imp != NotificationManager.IMPORTANCE_NONE,
                )
            } else {
                ChannelDiagnostic(id, fallbackName, "DEFAULT", sysEnabled && permGranted)
            }
        }
        return NotificationDiagnostics(
            systemNotificationsEnabled = sysEnabled,
            postNotificationsGranted = permGranted,
            fcmConfigured = false,
            fcmStatusLabel = "NOT CONFIGURED — awaiting google-services.json & backend FCM v1 sender",
            channels = channelStates,
            lastDeliveryStatus = lastDeliveryStatus,
            lastDeliveryDetail = lastDeliveryDetail,
            lastDeliveryAtMs = lastDeliveryAtMs,
        )
    }

    private fun recordDelivery(result: NotificationDeliveryResult): NotificationDeliveryResult {
        lastDeliveryStatus = result.status
        lastDeliveryDetail = result.detail
        lastDeliveryAtMs = System.currentTimeMillis()
        return result
    }

    fun openSystemNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openChannelSettings(channelId: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }.onFailure { openSystemNotificationSettings() }
        } else {
            openSystemNotificationSettings()
        }
    }

    override fun onRemoteDataMessage(data: Map<String, String>): PayloadParseResult {
        val parsed = NotificationPayloadParser.parse(data)
        if (parsed is PayloadParseResult.Valid) {
            postStoryAlert(parsed.payload.toAlert())
        } else if (parsed is PayloadParseResult.Invalid) {
            recordDelivery(NotificationDeliveryResult(false, "INVALID_PAYLOAD", parsed.reason))
        }
        return parsed
    }

    fun cancelNotification(storyId: String) {
        val nm = NotificationManagerCompat.from(context)
        nm.cancel(notificationKeyForStory(storyId))
    }

    fun postStoryAlert(
        alert: NotificationAlert,
        prefs: NotificationPrefs = NotificationPrefs(),
        isDiagnosticTest: Boolean = false,
    ): NotificationDeliveryResult {
        ensureChannels()
        if (!isPostNotificationsGranted()) {
            return recordDelivery(
                NotificationDeliveryResult(
                    posted = false,
                    status = "BLOCKED_PERMISSION",
                    detail = "POST_NOTIFICATIONS runtime permission is denied on this device.",
                ),
            )
        }
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return recordDelivery(
                NotificationDeliveryResult(
                    posted = false,
                    status = "BLOCKED_SYSTEM",
                    detail = "App notifications are disabled in Android System Settings.",
                ),
            )
        }
        val channelId = NotificationPayloadParser.channelForCategory(alert.category)
        if (!isChannelEnabled(channelId)) {
            return recordDelivery(
                NotificationDeliveryResult(
                    posted = false,
                    status = "BLOCKED_CHANNEL",
                    detail = "Channel '$channelId' is silenced or disabled by the user.",
                ),
            )
        }

        val notifId = notificationKeyForStory(if (isDiagnosticTest) "diag-${alert.storyId}" else alert.storyId)
        val openPendingIntent = buildOpenStoryPendingIntent(alert, notifId)
        val savePendingIntent = buildActionPendingIntent(
            action = NoirNotificationActionReceiver.ACTION_SAVE_STORY,
            alert = alert,
            requestCode = notifId + 1,
        )
        val readPendingIntent = buildActionPendingIntent(
            action = NoirNotificationActionReceiver.ACTION_MARK_READ,
            alert = alert,
            requestCode = notifId + 2,
        )

        val isCritical = alert.priority == "CRITICAL" || alert.category == "breaking"
        val displayTitle = when {
            isDiagnosticTest -> "TEST · ${alert.title}"
            isCritical -> "BREAKING · ${alert.title}"
            else -> alert.title
        }
        val displaySummary = if (prefs.previewsEnabled || isDiagnosticTest) alert.body else "Tap to open intelligence update."
        val subText = buildString {
            append(alert.source.ifBlank { "NOIR SIGNAL" })
            if (isDiagnosticTest) {
                append(" · Local Diagnostic")
            } else if (alert.category.isNotBlank()) {
                append(" · ")
                append(alert.category.replaceFirstChar { it.uppercase() })
            }
        }

        val allowThumbnail = prefs.previewsEnabled || isDiagnosticTest
        val storyThumbnail = if (allowThumbnail) {
            NotificationThumbnailHelper.downloadThumbnail(okHttpClient, alert.imageUrl)
        } else {
            null
        }
        val effectiveLargeIcon = storyThumbnail ?: brandLargeIcon

        val notificationStyle: NotificationCompat.Style = if (storyThumbnail != null) {
            NotificationCompat.BigPictureStyle()
                .bigPicture(storyThumbnail)
                // Hide duplicate square icon when expanded so the 16:9 hero banner owns the space
                .bigLargeIcon(null as Bitmap?)
                .setBigContentTitle(displayTitle)
                .setSummaryText(displaySummary)
                .showBigPictureWhenCollapsed(false)
        } else {
            NotificationCompat.BigTextStyle()
                .setBigContentTitle(displayTitle)
                .bigText(displaySummary)
                .setSummaryText(subText)
        }

        val builder = NotificationCompat.Builder(context, channelId)
            // Authentic monochrome white-on-transparent NOIR SIGNAL emblem for status bar
            .setSmallIcon(R.drawable.ic_noir_signal_notif)
            // Story thumbnail when available; Obsidian + Antique Gold brand emblem otherwise
            .setLargeIcon(effectiveLargeIcon)
            .setColor(if (isCritical) 0xFF651F32.toInt() else 0xFFC6A15B.toInt())
            .setContentTitle(displayTitle)
            .setContentText(displaySummary)
            .setSubText(subText)
            .setWhen(alert.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis())
            .setShowWhen(true)
            .setStyle(notificationStyle)
            .setContentIntent(openPendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(!isDiagnosticTest)
            .setGroup(NOTIF_GROUP)
            .setCategory(if (isCritical) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_RECOMMENDATION)
            .setVisibility(
                if (allowThumbnail) NotificationCompat.VISIBILITY_PUBLIC
                else NotificationCompat.VISIBILITY_PRIVATE,
            )
            .addAction(0, "Open", openPendingIntent)
            .addAction(0, "Save", savePendingIntent)
            .addAction(0, "Mark Read", readPendingIntent)

        if (!prefs.soundEnabled) builder.setSilent(true)
        if (!prefs.vibrationEnabled) builder.setVibrate(longArrayOf(0L))

        val summary = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_noir_signal_notif)
            .setLargeIcon(brandLargeIcon)
            .setColor(0xFFC6A15B.toInt())
            .setContentTitle("NOIR SIGNAL")
            .setContentText("New AI intelligence updates")
            .setGroup(NOTIF_GROUP)
            .setGroupSummary(true)
            .setAutoCancel(true)
            .setSilent(true)
            .build()

        val nm = NotificationManagerCompat.from(context)
        val thumbStatus = if (storyThumbnail != null) "thumbnail attached" else "brand icon fallback"
        return runCatching {
            nm.notify(notifId, builder.build())
            nm.notify(SUMMARY_ID, summary)
            recordDelivery(
                NotificationDeliveryResult(
                    posted = true,
                    status = if (isDiagnosticTest) "POSTED_LOCAL_TEST" else "POSTED_LOCAL",
                    detail = "Dispatched to channel '$channelId' for story ${alert.storyId} ($thumbStatus).",
                ),
            )
        }.getOrElse { err ->
            recordDelivery(
                NotificationDeliveryResult(
                    posted = false,
                    status = "FAILED",
                    detail = err.message?.take(100) ?: "System notify() threw an exception.",
                ),
            )
        }
    }

    private fun buildOpenStoryPendingIntent(
        alert: NotificationAlert,
        requestCode: Int,
    ): PendingIntent {
        val deepLinkUri = Uri.parse(
            alert.deepLink.takeIf { it.startsWith("noirsignal://") }
                ?: NotificationPayloadParser.buildCanonicalDeepLink(alert.storyId),
        )
        val intent = Intent(Intent.ACTION_VIEW, deepLinkUri).apply {
            setClass(context, MainActivity::class.java)
            putExtra(EXTRA_STORY_ID, alert.storyId)
            putExtra(EXTRA_NOTIFICATION_ID, alert.id)
            putExtra(EXTRA_NOTIFICATION_INTENT_KEY, "${alert.id}:${alert.storyId}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        // Preserve a valid back stack pointing back to NOIR SIGNAL Home
        return TaskStackBuilder.create(context)
            .addNextIntentWithParentStack(
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
            )
            .addNextIntent(intent)
            .getPendingIntent(
                requestCode,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ) ?: PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun buildActionPendingIntent(
        action: String,
        alert: NotificationAlert,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, NoirNotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_STORY_ID, alert.storyId)
            putExtra(EXTRA_NOTIFICATION_ID, alert.id)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun notificationKeyForStory(storyId: String): Int =
        (storyId.hashCode() and 0x7FFFFFFF).coerceAtLeast(100)

    companion object {
        const val CHANNEL_BREAKING_ID = "noir_breaking_intelligence"
        const val CHANNEL_UPDATES_ID = "noir_ai_tech_updates"
        const val CHANNEL_DAILY_BRIEFING_ID = "noir_daily_briefing"
        const val CHANNEL_SYSTEM_ID = "noir_system_updates"

        const val NOTIF_GROUP = "noir_signal_intelligence"
        const val EXTRA_STORY_ID = "noir_extra_story_id"
        const val EXTRA_NOTIFICATION_ID = "noir_extra_notification_id"
        const val EXTRA_NOTIFICATION_INTENT_KEY = "noir_extra_intent_key"
        private const val SUMMARY_ID = 9001
    }
}
