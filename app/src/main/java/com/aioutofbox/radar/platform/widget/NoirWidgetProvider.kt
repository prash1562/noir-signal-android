package com.aioutofbox.radar.platform.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.aioutofbox.radar.MainActivity
import com.aioutofbox.radar.R
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.platform.notification.NoirNotificationManager
import com.aioutofbox.radar.platform.worker.NewsroomSyncWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class WidgetStory(
    val id: String,
    val title: String,
    val summary: String,
    val publisher: String,
    val breaking: Boolean = false,
)

@Singleton
class NoirWidgetRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
) {
    fun syncStories(stories: List<Story>) {
        val compact = stories.take(20).map {
            WidgetStory(
                id = it.id,
                title = it.title,
                summary = it.summary.ifBlank { it.whyItMatters },
                publisher = it.publisher.substringBefore('·').trim(),
                breaking = it.breaking || it.status == "BREAKING",
            )
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_STORIES_JSON, json.encodeToString(compact)).apply()
        NoirWidgetProvider.updateAllWidgets(context)
    }

    companion object {
        const val PREFS_NAME = "noir_widget_repo"
        const val KEY_STORIES_JSON = "stories_json"
        const val KEY_INDEX = "widget_index"
    }
}

class NoirWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { renderWidget(context, appWidgetManager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val prefs = context.getSharedPreferences(NoirWidgetRepository.PREFS_NAME, Context.MODE_PRIVATE)
        val stories = loadStories(context)
        val count = stories.size.coerceAtLeast(1)
        val currentIdx = prefs.getInt(NoirWidgetRepository.KEY_INDEX, 0)

        when (intent.action) {
            ACTION_NEXT -> {
                prefs.edit().putInt(NoirWidgetRepository.KEY_INDEX, (currentIdx + 1) % count).apply()
                updateAllWidgets(context)
            }
            ACTION_PREV -> {
                prefs.edit().putInt(NoirWidgetRepository.KEY_INDEX, (currentIdx - 1 + count) % count).apply()
                updateAllWidgets(context)
            }
            ACTION_REFRESH -> {
                val req = OneTimeWorkRequestBuilder<NewsroomSyncWorker>().build()
                WorkManager.getInstance(context).enqueue(req)
                updateAllWidgets(context)
            }
            Intent.ACTION_BOOT_COMPLETED -> updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_NEXT = "com.aioutofbox.radar.WIDGET_NEXT"
        const val ACTION_PREV = "com.aioutofbox.radar.WIDGET_PREV"
        const val ACTION_REFRESH = "com.aioutofbox.radar.WIDGET_REFRESH"

        private val json = Json { ignoreUnknownKeys = true }

        private fun loadStories(context: Context): List<WidgetStory> {
            val prefs = context.getSharedPreferences(NoirWidgetRepository.PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(NoirWidgetRepository.KEY_STORIES_JSON, null) ?: return emptyList()
            return runCatching { json.decodeFromString<List<WidgetStory>>(raw) }.getOrDefault(emptyList())
        }

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NoirWidgetProvider::class.java))
            ids.forEach { renderWidget(context, manager, it) }
        }

        private fun renderWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_noir_wire)
            val prefs = context.getSharedPreferences(NoirWidgetRepository.PREFS_NAME, Context.MODE_PRIVATE)
            val stories = loadStories(context)
            val idx = if (stories.isNotEmpty()) prefs.getInt(NoirWidgetRepository.KEY_INDEX, 0).mod(stories.size) else 0
            val story = stories.getOrNull(idx)

            if (story != null) {
                views.setTextViewText(R.id.widget_headline, story.title)
                views.setTextViewText(R.id.widget_summary, story.summary.ifBlank { "Tap to read full intelligence." })
                views.setTextViewText(R.id.widget_source_label, "${idx + 1} / ${stories.size} · ${story.publisher}")
                views.setTextViewText(R.id.widget_status_badge, if (story.breaking) "BREAKING" else "LIVE")
                views.setInt(
                    R.id.widget_status_badge,
                    "setBackgroundResource",
                    if (story.breaking) R.drawable.widget_badge_oxblood else R.drawable.widget_badge_gold,
                )
            } else {
                views.setTextViewText(R.id.widget_headline, "Welcome to NOIR SIGNAL")
                views.setTextViewText(R.id.widget_summary, "Tap to open or hit Refresh to load latest AI intelligence.")
                views.setTextViewText(R.id.widget_source_label, "READY")
            }

            val openIntent = Intent(Intent.ACTION_VIEW).apply {
                setClass(context, MainActivity::class.java)
                data = if (story != null) Uri.parse("noirsignal://story/${Uri.encode(story.id)}")
                else Uri.parse("noirsignal://section/home")
                story?.let { putExtra(NoirNotificationManager.EXTRA_STORY_ID, it.id) }
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                widgetId + 100,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_story_area, openPi)
            views.setOnClickPendingIntent(R.id.widget_header, openPi)
            views.setOnClickPendingIntent(R.id.widget_prev_btn, actionPendingIntent(context, ACTION_PREV, widgetId + 1))
            views.setOnClickPendingIntent(R.id.widget_next_btn, actionPendingIntent(context, ACTION_NEXT, widgetId + 2))
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, actionPendingIntent(context, ACTION_REFRESH, widgetId + 3))

            manager.updateAppWidget(widgetId, views)
        }

        private fun actionPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
            val intent = Intent(context, NoirWidgetProvider::class.java).setAction(action)
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
