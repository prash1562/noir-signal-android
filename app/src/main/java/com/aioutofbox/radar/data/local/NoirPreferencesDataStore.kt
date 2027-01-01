package com.aioutofbox.radar.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aioutofbox.radar.domain.engine.SearchHistoryHelper
import com.aioutofbox.radar.domain.model.NotificationPrefs
import com.aioutofbox.radar.domain.model.RankingAlertRules
import com.aioutofbox.radar.domain.model.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.noirDataStore: DataStore<Preferences> by preferencesDataStore(name = "noir_signal_prefs")

@Singleton
class NoirPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        val THEME_ID = stringPreferencesKey("theme_id")
        val DENSITY_MODE = stringPreferencesKey("density_mode")
        val DOCK_STYLE = stringPreferencesKey("dock_style")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val IMMERSIVE_MODE = booleanPreferencesKey("immersive_mode")
        val KEEP_AWAKE = booleanPreferencesKey("keep_awake")
        val AUTO_REFRESH = booleanPreferencesKey("auto_refresh")
        val OFFLINE_ONLY = booleanPreferencesKey("offline_only")
        val CURRENCY = stringPreferencesKey("currency")
        val LAST_SYNC_MS = longPreferencesKey("last_sync_ms")
        val LAST_SYNC_LABEL = stringPreferencesKey("last_sync_label")

        val NOTIF_BREAKING = booleanPreferencesKey("notif_breaking")
        val NOTIF_MODELS = booleanPreferencesKey("notif_models")
        val NOTIF_RESEARCH = booleanPreferencesKey("notif_research")
        val NOTIF_DEV = booleanPreferencesKey("notif_dev")
        val NOTIF_UPDATES = booleanPreferencesKey("notif_updates")
        val NOTIF_DAILY_BRIEFING = booleanPreferencesKey("notif_daily_briefing")
        val NOTIF_SOUND = booleanPreferencesKey("notif_sound")
        val NOTIF_VIBRATION = booleanPreferencesKey("notif_vibration")
        val NOTIF_PREVIEWS = booleanPreferencesKey("notif_previews")
        val NOTIF_QUIET_HOURS = booleanPreferencesKey("notif_quiet_hours")
        val NOTIF_DAILY_LIMIT = intPreferencesKey("notif_daily_limit")

        val RK_NEW_RELEASES = booleanPreferencesKey("rk_new_releases")
        val RK_NEW_LEADERS = booleanPreferencesKey("rk_new_leaders")
        val RK_RANK_SHIFTS = booleanPreferencesKey("rk_rank_shifts")
        val RK_BENCHMARK_RECORDS = booleanPreferencesKey("rk_benchmark_records")
        val RK_PRICE_DROPS = booleanPreferencesKey("rk_price_drops")
        val RK_OPEN_WEIGHT = booleanPreferencesKey("rk_open_weight")
        val RK_DEPRECATIONS = booleanPreferencesKey("rk_deprecations")

        val LEGACY_MIGRATED = booleanPreferencesKey("legacy_v2_migrated")
        val SIGNAL_KEEPER_UNLOCKED = booleanPreferencesKey("signal_keeper_unlocked")
        val SEARCH_HISTORY_JSON = stringPreferencesKey("search_history_json")
        val SEEN_STORY_IDS_JSON = stringPreferencesKey("seen_story_ids_json")

        val BRIEFING_VOICE_ENGINE = stringPreferencesKey("briefing_voice_engine")
        val KITTEN_VOICE_KEY = stringPreferencesKey("kitten_voice_key")
        val BRIEFING_LISTEN_COUNT = intPreferencesKey("briefing_listen_count")
        val VOICE_PROMPT_DISMISS_COUNT = intPreferencesKey("voice_prompt_dismiss_count")
        val VOICE_PROMPT_NEVER_ASK = booleanPreferencesKey("voice_prompt_never_ask")
    }

    val preferences: Flow<UserPreferences> = context.noirDataStore.data.map { p ->
        UserPreferences(
            appearanceMode = p[Keys.APPEARANCE_MODE] ?: "dark",
            themeId = p[Keys.THEME_ID] ?: "noir-obsidian",
            densityMode = p[Keys.DENSITY_MODE] ?: "editorial",
            dockStyle = p[Keys.DOCK_STYLE] ?: "liquid-glass",
            reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
            immersiveMode = p[Keys.IMMERSIVE_MODE] ?: false,
            keepScreenAwake = p[Keys.KEEP_AWAKE] ?: false,
            autoRefresh = p[Keys.AUTO_REFRESH] ?: true,
            offlineOnlyMode = p[Keys.OFFLINE_ONLY] ?: false,
            currency = p[Keys.CURRENCY] ?: "USD",
            lastSyncEpochMs = p[Keys.LAST_SYNC_MS] ?: 0L,
            lastSyncLabel = p[Keys.LAST_SYNC_LABEL] ?: "CACHED",
            signalKeeperUnlocked = p[Keys.SIGNAL_KEEPER_UNLOCKED] ?: false,
            briefingVoiceEngine = p[Keys.BRIEFING_VOICE_ENGINE] ?: "kitten",
            kittenVoiceKey = p[Keys.KITTEN_VOICE_KEY] ?: "eleanor",
            briefingListenCount = p[Keys.BRIEFING_LISTEN_COUNT] ?: 0,
            voicePromptDismissCount = p[Keys.VOICE_PROMPT_DISMISS_COUNT] ?: 0,
            voicePromptNeverAsk = p[Keys.VOICE_PROMPT_NEVER_ASK] ?: false,
            notifPrefs = NotificationPrefs(
                breaking = p[Keys.NOTIF_BREAKING] ?: true,
                models = p[Keys.NOTIF_MODELS] ?: true,
                research = p[Keys.NOTIF_RESEARCH] ?: true,
                developer = p[Keys.NOTIF_DEV] ?: true,
                updates = p[Keys.NOTIF_UPDATES] ?: true,
                dailyBriefing = p[Keys.NOTIF_DAILY_BRIEFING] ?: true,
                soundEnabled = p[Keys.NOTIF_SOUND] ?: true,
                vibrationEnabled = p[Keys.NOTIF_VIBRATION] ?: true,
                previewsEnabled = p[Keys.NOTIF_PREVIEWS] ?: true,
                quietHoursEnabled = p[Keys.NOTIF_QUIET_HOURS] ?: false,
                dailyLimit = p[Keys.NOTIF_DAILY_LIMIT] ?: 8,
            ),
            rankingAlertRules = RankingAlertRules(
                newReleases = p[Keys.RK_NEW_RELEASES] ?: true,
                newLeaders = p[Keys.RK_NEW_LEADERS] ?: true,
                rankShifts = p[Keys.RK_RANK_SHIFTS] ?: true,
                benchmarkRecords = p[Keys.RK_BENCHMARK_RECORDS] ?: true,
                priceDrops = p[Keys.RK_PRICE_DROPS] ?: true,
                openWeight = p[Keys.RK_OPEN_WEIGHT] ?: true,
                deprecations = p[Keys.RK_DEPRECATIONS] ?: false,
            ),
        )
    }

    /**
     * Migrates settings stored by the legacy NOIR SIGNAL v2.15 WebView shell's SharedPreferences
     * (`noir_ui_prefs` and `noir_newsroom_bg`) into DataStore once on first native launch.
     */
    suspend fun migrateFromLegacyV2IfNeeded() {
        val current = context.noirDataStore.data.first()
        if (current[Keys.LEGACY_MIGRATED] == true) return

        val uiPrefs = context.getSharedPreferences("noir_ui_prefs", Context.MODE_PRIVATE)
        val immersive = uiPrefs.getBoolean("immersive_enabled", false)
        val bgPrefs = context.getSharedPreferences("noir_newsroom_bg", Context.MODE_PRIVATE)
        val lastSync = bgPrefs.getLong("last_sync_ms", 0L)

        context.noirDataStore.edit { edit ->
            edit[Keys.IMMERSIVE_MODE] = immersive
            if (lastSync > 0L) edit[Keys.LAST_SYNC_MS] = lastSync
            edit[Keys.LEGACY_MIGRATED] = true
        }
    }

    suspend fun setAppearanceMode(mode: String) = context.noirDataStore.edit { it[Keys.APPEARANCE_MODE] = mode }
    suspend fun setThemeId(id: String) = context.noirDataStore.edit { it[Keys.THEME_ID] = id }
    suspend fun setDensityMode(mode: String) = context.noirDataStore.edit { it[Keys.DENSITY_MODE] = mode }
    suspend fun setDockStyle(style: String) = context.noirDataStore.edit { it[Keys.DOCK_STYLE] = style }
    suspend fun setReducedMotion(enabled: Boolean) = context.noirDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    suspend fun setImmersiveMode(enabled: Boolean) = context.noirDataStore.edit { it[Keys.IMMERSIVE_MODE] = enabled }
    suspend fun setKeepAwake(enabled: Boolean) = context.noirDataStore.edit { it[Keys.KEEP_AWAKE] = enabled }
    suspend fun setAutoRefresh(enabled: Boolean) = context.noirDataStore.edit { it[Keys.AUTO_REFRESH] = enabled }
    suspend fun setOfflineOnly(enabled: Boolean) = context.noirDataStore.edit { it[Keys.OFFLINE_ONLY] = enabled }
    suspend fun setCurrency(currency: String) = context.noirDataStore.edit { it[Keys.CURRENCY] = currency }
    suspend fun setSignalKeeperUnlocked(unlocked: Boolean) = context.noirDataStore.edit { it[Keys.SIGNAL_KEEPER_UNLOCKED] = unlocked }

    suspend fun setBriefingVoiceEngine(engine: String) = context.noirDataStore.edit { it[Keys.BRIEFING_VOICE_ENGINE] = engine }
    suspend fun setKittenVoiceKey(voiceKey: String) = context.noirDataStore.edit { it[Keys.KITTEN_VOICE_KEY] = voiceKey }
    suspend fun incrementBriefingListenCount(): Int {
        var next = 0
        context.noirDataStore.edit {
            next = (it[Keys.BRIEFING_LISTEN_COUNT] ?: 0) + 1
            it[Keys.BRIEFING_LISTEN_COUNT] = next
        }
        return next
    }
    suspend fun dismissVoicePrompt(neverAskAgain: Boolean) = context.noirDataStore.edit {
        it[Keys.VOICE_PROMPT_DISMISS_COUNT] = (it[Keys.VOICE_PROMPT_DISMISS_COUNT] ?: 0) + 1
        if (neverAskAgain) it[Keys.VOICE_PROMPT_NEVER_ASK] = true
    }

    suspend fun setLastSync(epochMs: Long, label: String) = context.noirDataStore.edit {
        it[Keys.LAST_SYNC_MS] = epochMs
        it[Keys.LAST_SYNC_LABEL] = label
    }

    suspend fun updateNotifPrefs(transform: (NotificationPrefs) -> NotificationPrefs) {
        val updated = transform(preferences.first().notifPrefs)
        context.noirDataStore.edit {
            it[Keys.NOTIF_BREAKING] = updated.breaking
            it[Keys.NOTIF_MODELS] = updated.models
            it[Keys.NOTIF_RESEARCH] = updated.research
            it[Keys.NOTIF_DEV] = updated.developer
            it[Keys.NOTIF_UPDATES] = updated.updates
            it[Keys.NOTIF_DAILY_BRIEFING] = updated.dailyBriefing
            it[Keys.NOTIF_SOUND] = updated.soundEnabled
            it[Keys.NOTIF_VIBRATION] = updated.vibrationEnabled
            it[Keys.NOTIF_PREVIEWS] = updated.previewsEnabled
            it[Keys.NOTIF_QUIET_HOURS] = updated.quietHoursEnabled
            it[Keys.NOTIF_DAILY_LIMIT] = updated.dailyLimit
        }
    }

    suspend fun updateRankingAlertRules(transform: (RankingAlertRules) -> RankingAlertRules) {
        val updated = transform(preferences.first().rankingAlertRules)
        context.noirDataStore.edit {
            it[Keys.RK_NEW_RELEASES] = updated.newReleases
            it[Keys.RK_NEW_LEADERS] = updated.newLeaders
            it[Keys.RK_RANK_SHIFTS] = updated.rankShifts
            it[Keys.RK_BENCHMARK_RECORDS] = updated.benchmarkRecords
            it[Keys.RK_PRICE_DROPS] = updated.priceDrops
            it[Keys.RK_OPEN_WEIGHT] = updated.openWeight
            it[Keys.RK_DEPRECATIONS] = updated.deprecations
        }
    }

    private fun decodeHistory(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            Json.decodeFromString<List<String>>(raw).take(SearchHistoryHelper.MAX_HISTORY)
        }.getOrDefault(emptyList())
    }

    val searchHistory: Flow<List<String>> = context.noirDataStore.data.map { p ->
        decodeHistory(p[Keys.SEARCH_HISTORY_JSON])
    }

    suspend fun recordSearchQuery(query: String) {
        val clean = SearchHistoryHelper.normalize(query)
        if (clean.length < SearchHistoryHelper.MIN_QUERY_LENGTH) return
        context.noirDataStore.edit { p ->
            val current = decodeHistory(p[Keys.SEARCH_HISTORY_JSON])
            val next = SearchHistoryHelper.record(current, clean)
            p[Keys.SEARCH_HISTORY_JSON] = Json.encodeToString(next)
        }
    }

    suspend fun removeSearchQuery(query: String) {
        context.noirDataStore.edit { p ->
            val current = decodeHistory(p[Keys.SEARCH_HISTORY_JSON])
            val next = SearchHistoryHelper.remove(current, query)
            p[Keys.SEARCH_HISTORY_JSON] = Json.encodeToString(next)
        }
    }

    suspend fun clearSearchHistory() {
        context.noirDataStore.edit { p ->
            p.remove(Keys.SEARCH_HISTORY_JSON)
        }
    }

    private fun decodeSeenIds(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            Json.decodeFromString<List<String>>(raw)
                .take(com.aioutofbox.radar.domain.engine.FeedTier2Engine.MAX_SEEN_IDS)
        }.getOrDefault(emptyList())
    }

    val seenStoryIds: Flow<Set<String>> = context.noirDataStore.data.map { p ->
        decodeSeenIds(p[Keys.SEEN_STORY_IDS_JSON]).toSet()
    }

    suspend fun recordSeenStories(ids: Collection<String>) {
        if (ids.isEmpty()) return
        context.noirDataStore.edit { p ->
            val current = decodeSeenIds(p[Keys.SEEN_STORY_IDS_JSON])
            val next = com.aioutofbox.radar.domain.engine.FeedTier2Engine.recordSeen(current, ids)
            p[Keys.SEEN_STORY_IDS_JSON] = Json.encodeToString(next)
        }
    }
}
