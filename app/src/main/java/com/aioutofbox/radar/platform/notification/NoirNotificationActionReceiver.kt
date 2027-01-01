package com.aioutofbox.radar.platform.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aioutofbox.radar.data.local.NotificationDao
import com.aioutofbox.radar.data.local.StoryDao
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles native Android notification action buttons (`Save`, `Mark Read`) reliably even when
 * the app UI process is closed or backgrounded. Persists directly to Room DB via Hilt EntryPoint.
 */
class NoirNotificationActionReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ReceiverEntryPoint {
        fun storyDao(): StoryDao
        fun notificationDao(): NotificationDao
        fun notificationManager(): NoirNotificationManager
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val storyId = intent.getStringExtra(NoirNotificationManager.EXTRA_STORY_ID).orEmpty()
        val notifId = intent.getStringExtra(NoirNotificationManager.EXTRA_NOTIFICATION_ID).orEmpty()
        if (storyId.isBlank() && notifId.isBlank()) return

        val pendingResult = goAsync()
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ReceiverEntryPoint::class.java,
        )

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_SAVE_STORY -> {
                        if (storyId.isNotBlank()) {
                            entryPoint.storyDao().updateSaved(
                                id = storyId,
                                saved = true,
                                collection = "All",
                                savedAt = System.currentTimeMillis(),
                            )
                            entryPoint.notificationDao().markReadForStory(storyId)
                            entryPoint.notificationManager().cancelNotification(storyId)
                        }
                    }
                    ACTION_MARK_READ -> {
                        if (storyId.isNotBlank()) {
                            entryPoint.storyDao().markRead(storyId)
                            entryPoint.notificationDao().markReadForStory(storyId)
                            entryPoint.notificationManager().cancelNotification(storyId)
                        }
                        if (notifId.isNotBlank()) {
                            entryPoint.notificationDao().markReadById(notifId)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SAVE_STORY = "com.aioutofbox.radar.NOTIF_ACTION_SAVE"
        const val ACTION_MARK_READ = "com.aioutofbox.radar.NOTIF_ACTION_MARK_READ"
    }
}
