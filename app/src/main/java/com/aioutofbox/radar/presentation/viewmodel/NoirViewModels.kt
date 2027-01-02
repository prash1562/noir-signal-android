package com.aioutofbox.radar.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aioutofbox.radar.data.local.NoirPreferencesDataStore
import com.aioutofbox.radar.data.repository.EnrichmentRepository
import com.aioutofbox.radar.data.repository.IntelligenceRepository
import com.aioutofbox.radar.data.repository.RankingsRepository
import com.aioutofbox.radar.data.repository.SyncReport
import com.aioutofbox.radar.domain.engine.BriefingSection
import com.aioutofbox.radar.domain.engine.EditorialEngines
import com.aioutofbox.radar.domain.model.AuditEntry
import com.aioutofbox.radar.domain.model.BenchmarkRegistryItem
import com.aioutofbox.radar.domain.model.EnrichedIntel
import com.aioutofbox.radar.domain.model.NotificationAlert
import com.aioutofbox.radar.domain.model.RankedModel
import com.aioutofbox.radar.domain.model.RankingAlertLog
import com.aioutofbox.radar.domain.model.RankingCategory
import com.aioutofbox.radar.domain.model.RankingPillar
import com.aioutofbox.radar.domain.model.RankingPreset
import com.aioutofbox.radar.domain.model.ReporterAgent
import com.aioutofbox.radar.domain.model.SourceHealth
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.domain.model.Topic
import com.aioutofbox.radar.domain.model.UserPreferences
import com.aioutofbox.radar.platform.audio.BriefingAudioController
import com.aioutofbox.radar.platform.audio.BriefingAudioState
import com.aioutofbox.radar.platform.audio.KittenVoiceManager
import com.aioutofbox.radar.platform.audio.KittenVoicePromptPolicy
import com.aioutofbox.radar.platform.audio.KittenVoiceState
import com.aioutofbox.radar.platform.notification.NoirNotificationManager
import com.aioutofbox.radar.platform.notification.NotificationDiagnostics
import com.aioutofbox.radar.platform.util.PlatformUtils
import com.aioutofbox.radar.platform.worker.NewsroomSyncWorker
import com.aioutofbox.radar.presentation.components.NoirRefreshPhysics
import com.aioutofbox.radar.presentation.components.RefreshPhase
import com.aioutofbox.radar.presentation.components.RefreshUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Pagination state for the Signal feed.
 * Displays up to [INITIAL_PAGE_SIZE] (20) unique stories initially and appends batches without duplicates.
 */
data class FeedPaginationState(
    val visibleLimit: Int = INITIAL_PAGE_SIZE,
    val totalCached: Int = 0,
    val remotePageLoaded: Int = 1,
    val isLoadingMore: Boolean = false,
    val loadMoreError: String? = null,
    val endReached: Boolean = false,
) {
    companion object {
        const val INITIAL_PAGE_SIZE = 20
        const val PAGE_BATCH_SIZE = 20
        const val MAX_REMOTE_PAGES = 5
    }
}

object FeedPaginationHelper {
    /**
     * Returns up to [limit] unique stories matching [filter], preserving existing order
     * and never inserting duplicate IDs or fake filler stories.
     */
    fun takeUniquePage(
        allStories: List<Story>,
        filter: String,
        limit: Int,
    ): List<Story> {
        val seen = HashSet<String>(minOf(limit, allStories.size).coerceAtLeast(1))
        val out = ArrayList<Story>(minOf(limit, allStories.size).coerceAtLeast(1))
        for (story in allStories) {
            if (filter == "unread" && story.isRead) continue
            if (filter != "all" && filter != "unread" && story.source != filter) continue
            if (seen.add(story.id)) {
                out.add(story)
                if (out.size >= limit) break
            }
        }
        return out
    }

    /**
     * Counts all unique stories matching [filter] across the cache.
     */
    fun countUniqueMatching(allStories: List<Story>, filter: String): Int {
        val seen = HashSet<String>(allStories.size.coerceAtLeast(1))
        for (story in allStories) {
            val matches = when (filter) {
                "all" -> true
                "unread" -> !story.isRead
                else -> story.source == filter
            }
            if (matches) {
                seen.add(story.id)
            }
        }
        return seen.size
    }
}

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repo: IntelligenceRepository,
    private val enrichmentRepo: EnrichmentRepository,
    private val prefsStore: NoirPreferencesDataStore,
    private val notificationManager: NoirNotificationManager,
    val audioController: BriefingAudioController,
    val kittenVoiceManager: KittenVoiceManager,
) : ViewModel() {

    private val _inlineEnrichedMap = MutableStateFlow<Map<String, EnrichedIntel>>(emptyMap())
    val inlineEnrichedMap: StateFlow<Map<String, EnrichedIntel>> = _inlineEnrichedMap.asStateFlow()

    private val _inlineEnrichingId = MutableStateFlow<String?>(null)
    val inlineEnrichingId: StateFlow<String?> = _inlineEnrichingId.asStateFlow()

    val kittenVoiceState: StateFlow<KittenVoiceState> = kittenVoiceManager.state

    private val _showVoicePrompt = MutableStateFlow(false)
    val showVoicePrompt: StateFlow<Boolean> = _showVoicePrompt.asStateFlow()

    val preferences: StateFlow<UserPreferences> = prefsStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    // Snapshot of previously seen IDs so the feed NEVER jumps mid-scroll, yet rotates seen items down on refresh/reopen
    private val sessionSeenSnapshot = MutableStateFlow<Set<String>>(emptySet())
    private val pendingSeenBuffer = java.util.Collections.synchronizedSet(HashSet<String>())

    val stories: StateFlow<List<Story>> = repo.observeTier2Stories(sessionSeenSnapshot)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedStories: StateFlow<List<Story>> = repo.savedStories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topics: StateFlow<List<Topic>> = repo.topics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alerts: StateFlow<List<NotificationAlert>> = repo.alerts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadAlertCount: StateFlow<Int> = repo.unreadAlertCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val sourceHealth: StateFlow<List<SourceHealth>> = repo.sourceHealth
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLog: StateFlow<List<AuditEntry>> = repo.auditLog
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioState: StateFlow<BriefingAudioState> = audioController.state

    val reporters: List<ReporterAgent> = repo.getReporters()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _homeRefreshState = MutableStateFlow(RefreshUiState())
    val homeRefreshState: StateFlow<RefreshUiState> = _homeRefreshState.asStateFlow()

    private val _liveRefreshState = MutableStateFlow(RefreshUiState())
    val liveRefreshState: StateFlow<RefreshUiState> = _liveRefreshState.asStateFlow()

    private val _savedRefreshState = MutableStateFlow(RefreshUiState())
    val savedRefreshState: StateFlow<RefreshUiState> = _savedRefreshState.asStateFlow()

    private var refreshResetJobs = mutableMapOf<String, Job>()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _homeFilter = MutableStateFlow("all")
    val homeFilter: StateFlow<String> = _homeFilter.asStateFlow()

    private val _liveFilter = MutableStateFlow("all")
    val liveFilter: StateFlow<String> = _liveFilter.asStateFlow()

    private val _briefingMinutes = MutableStateFlow(5)
    val briefingMinutes: StateFlow<Int> = _briefingMinutes.asStateFlow()

    private val _briefingUnreadOnly = MutableStateFlow(false)
    val briefingUnreadOnly: StateFlow<Boolean> = _briefingUnreadOnly.asStateFlow()

    val briefingSections: StateFlow<List<BriefingSection>> = combine(stories, _briefingMinutes, _briefingUnreadOnly) { list, mins, unreadOnly ->
        EditorialEngines.buildBriefing(list, mins, unreadOnly)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Story>>(emptyList())
    val searchResults: StateFlow<List<Story>> = _searchResults.asStateFlow()

    private val _cacheBytes = MutableStateFlow(0L)
    val cacheBytes: StateFlow<Long> = _cacheBytes.asStateFlow()

    private val _isOnline = MutableStateFlow(PlatformUtils.isNetworkConnected(appContext))
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(notificationManager.areNotificationsEnabled())
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _notificationDiagnostics = MutableStateFlow(notificationManager.getDiagnostics())
    val notificationDiagnostics: StateFlow<NotificationDiagnostics> = _notificationDiagnostics.asStateFlow()

    private val _feedPagination = MutableStateFlow(FeedPaginationState())
    val feedPagination: StateFlow<FeedPaginationState> = _feedPagination.asStateFlow()

    private var seenFlushJob: Job? = null

    init {
        viewModelScope.launch {
            sessionSeenSnapshot.value = prefsStore.seenStoryIds.first()
            kittenVoiceManager.refreshState()
            repo.ensureSeeded()
            refreshCacheSize()
            refreshNotificationDiagnostics()
            val prefs = prefsStore.preferences.first()
            NewsroomSyncWorker.schedule(appContext, prefs.autoRefresh)
            if (prefs.autoRefresh && !prefs.offlineOnlyMode) {
                syncNow(silent = true)
            }
        }
        viewModelScope.launch {
            prefsStore.preferences
                .map { it.briefingListenCount }
                .distinctUntilChanged()
                .drop(1)
                .collect { count ->
                    val p = prefsStore.preferences.first()
                    if (KittenVoicePromptPolicy.shouldPrompt(
                            isInstalled = kittenVoiceManager.isReady(),
                            neverAskAgain = p.voicePromptNeverAsk,
                            listenCount = count,
                            dismissCount = p.voicePromptDismissCount,
                        )
                    ) {
                        _showVoicePrompt.value = true
                    }
                }
        }
    }

    fun markStoriesSeen(ids: Collection<String>) {
        if (ids.isEmpty()) return
        synchronized(pendingSeenBuffer) {
            pendingSeenBuffer.addAll(ids)
        }
        seenFlushJob?.cancel()
        seenFlushJob = viewModelScope.launch {
            delay(800L)
            flushPendingSeen()
        }
    }

    private suspend fun flushPendingSeen() {
        val batch = synchronized(pendingSeenBuffer) {
            if (pendingSeenBuffer.isEmpty()) emptyList()
            else pendingSeenBuffer.toList().also { pendingSeenBuffer.clear() }
        }
        if (batch.isNotEmpty()) {
            prefsStore.recordSeenStories(batch)
        }
    }

    fun refreshNotificationDiagnostics() {
        _notificationsEnabled.value = notificationManager.areNotificationsEnabled()
        _notificationDiagnostics.value = notificationManager.getDiagnostics()
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            val result = repo.sendDiagnosticTestNotification()
            refreshNotificationDiagnostics()
            _toastMessage.value = if (result.posted) {
                "Local test notification posted — pull down shade to inspect & tap"
            } else {
                "Blocked (${result.status}): ${result.detail}"
            }
        }
    }

    fun refreshSystemStatus() {
        _isOnline.value = PlatformUtils.isNetworkConnected(appContext)
        refreshNotificationDiagnostics()
        refreshCacheSize()
    }

    fun dismissRefreshStatus(target: String) {
        refreshResetJobs.remove(target)?.cancel()
        when (target) {
            "home" -> _homeRefreshState.value = RefreshUiState()
            "live" -> _liveRefreshState.value = RefreshUiState()
            "saved" -> _savedRefreshState.value = RefreshUiState()
        }
    }

    private fun emitRefreshResult(
        targetKey: String,
        flow: MutableStateFlow<RefreshUiState>,
        phase: RefreshPhase,
        message: String,
        holdMs: Long,
    ) {
        refreshResetJobs.remove(targetKey)?.cancel()
        flow.value = RefreshUiState(phase = phase, message = message)
        refreshResetJobs[targetKey] = viewModelScope.launch {
            delay(holdMs)
            if (flow.value.phase == phase) {
                flow.value = RefreshUiState()
            }
        }
    }

    private val _refreshScrollToken = MutableStateFlow(0)
    val refreshScrollToken: StateFlow<Int> = _refreshScrollToken.asStateFlow()

    fun refreshFeed(target: String) {
        val targetFlow = when (target) {
            "live" -> _liveRefreshState
            "saved" -> _savedRefreshState
            else -> _homeRefreshState
        }
        if (_isSyncing.value || targetFlow.value.isRefreshing) return
        viewModelScope.launch {
            _isSyncing.value = true
            _isOnline.value = PlatformUtils.isNetworkConnected(appContext)
            // Persist & rotate seen items on refresh so already-watched stories sink below fresh unread highlights
            flushPendingSeen()
            sessionSeenSnapshot.value = prefsStore.seenStoryIds.first()
            targetFlow.value = RefreshUiState(
                phase = RefreshPhase.REFRESHING,
                message = when (target) {
                    "live" -> "Updating wire"
                    "saved" -> "Syncing archive"
                    else -> "Syncing brief"
                },
            )
            val report: SyncReport = runCatching {
                repo.syncAllSources(notifyUser = false, page = 1, forceRefresh = true)
            }.getOrElse {
                _isSyncing.value = false
                emitRefreshResult(target, targetFlow, RefreshPhase.ERROR, "Retry", NoirRefreshPhysics.ERROR_HOLD_MS)
                _toastMessage.value = "Refresh failed — cached intelligence preserved"
                return@launch
            }
            _isSyncing.value = false
            refreshCacheSize()

            when {
                report.timestampLabel == "OFFLINE" -> {
                    emitRefreshResult(target, targetFlow, RefreshPhase.ERROR, "Offline", NoirRefreshPhysics.ERROR_HOLD_MS)
                    _toastMessage.value = "Offline-only mode enabled"
                }
                report.totalSources > 0 && report.failedSources >= report.totalSources -> {
                    emitRefreshResult(target, targetFlow, RefreshPhase.ERROR, "Retry", NoirRefreshPhysics.ERROR_HOLD_MS)
                    _toastMessage.value = "Sources unreachable — showing cached intelligence"
                }
                else -> {
                    if (target == "home" || target == "live") {
                        _refreshScrollToken.value += 1
                    }
                    val label = when {
                        report.newCount > 0 -> "${report.newCount} new"
                        report.updatedCount > 0 -> "${report.updatedCount} updated"
                        else -> "Up to date"
                    }
                    emitRefreshResult(target, targetFlow, RefreshPhase.SUCCESS, label, NoirRefreshPhysics.SUCCESS_HOLD_MS)
                }
            }
        }
    }

    fun syncNow(silent: Boolean = false) {
        if (_isSyncing.value) return
        if (!silent) {
            refreshFeed("live")
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            _isOnline.value = PlatformUtils.isNetworkConnected(appContext)
            repo.syncAllSources(notifyUser = true, page = 1, forceRefresh = true)
            _isSyncing.value = false
            refreshCacheSize()
            refreshNotificationDiagnostics()
        }
    }

    fun loadMoreStories() {
        val current = _feedPagination.value
        if (current.isLoadingMore || _isSyncing.value) return

        val filter = _homeFilter.value
        val matchingTotal = FeedPaginationHelper.countUniqueMatching(stories.value, filter)

        // Step 1: If Room cache already has more matching stories beyond the current window, reveal next 20 immediately
        if (matchingTotal > current.visibleLimit) {
            val nextLimit = current.visibleLimit + FeedPaginationState.PAGE_BATCH_SIZE
            _feedPagination.value = current.copy(
                visibleLimit = nextLimit,
                totalCached = matchingTotal,
                loadMoreError = null,
                endReached = nextLimit >= matchingTotal && current.remotePageLoaded >= FeedPaginationState.MAX_REMOTE_PAGES,
            )
            return
        }

        // Step 2: Cache window exhausted — fetch next remote page from APIs
        if (current.remotePageLoaded >= FeedPaginationState.MAX_REMOTE_PAGES) {
            _feedPagination.value = current.copy(endReached = true, loadMoreError = null, totalCached = matchingTotal)
            return
        }

        viewModelScope.launch {
            val nextRemotePage = current.remotePageLoaded + 1
            _feedPagination.value = current.copy(isLoadingMore = true, loadMoreError = null)
            val report = runCatching { repo.syncAllSources(notifyUser = false, page = nextRemotePage) }
                .getOrElse { err ->
                    _feedPagination.value = _feedPagination.value.copy(
                        isLoadingMore = false,
                        loadMoreError = err.message?.take(80) ?: "Unable to fetch more stories",
                    )
                    return@launch
                }

            val updatedTotal = FeedPaginationHelper.countUniqueMatching(stories.value, filter)
            when {
                report.timestampLabel == "OFFLINE" -> {
                    _feedPagination.value = _feedPagination.value.copy(
                        isLoadingMore = false,
                        loadMoreError = "Offline mode is enabled",
                    )
                }
                report.totalSources > 0 && report.failedSources >= report.totalSources -> {
                    _feedPagination.value = _feedPagination.value.copy(
                        isLoadingMore = false,
                        loadMoreError = "Sources unreachable — tap Retry",
                    )
                }
                else -> {
                    val nextLimit = current.visibleLimit + FeedPaginationState.PAGE_BATCH_SIZE
                    val reachedEnd = report.newCount == 0 && updatedTotal <= current.visibleLimit
                    _feedPagination.value = _feedPagination.value.copy(
                        visibleLimit = nextLimit,
                        totalCached = updatedTotal,
                        remotePageLoaded = nextRemotePage,
                        isLoadingMore = false,
                        loadMoreError = null,
                        endReached = reachedEnd || nextRemotePage >= FeedPaginationState.MAX_REMOTE_PAGES,
                    )
                    refreshCacheSize()
                }
            }
        }
    }

    fun consumeToast() { _toastMessage.value = null }
    fun setHomeFilter(f: String) {
        _homeFilter.value = f
        _feedPagination.value = _feedPagination.value.copy(
            visibleLimit = FeedPaginationState.INITIAL_PAGE_SIZE,
            loadMoreError = null,
            endReached = false,
        )
    }
    fun setLiveFilter(f: String) { _liveFilter.value = f }
    fun setBriefingMinutes(mins: Int) { _briefingMinutes.value = mins }

    val searchHistory: StateFlow<List<String>> = prefsStore.searchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateSearch(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            _searchResults.value = repo.searchStories(query)
        }
    }

    fun submitSearch(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            _searchResults.value = repo.searchStories(query)
            prefsStore.recordSearchQuery(query)
        }
    }

    fun selectHistoryItem(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            _searchResults.value = repo.searchStories(query)
            prefsStore.recordSearchQuery(query)
        }
    }

    fun recordCurrentSearchIfValid() {
        val current = _searchQuery.value
        viewModelScope.launch {
            prefsStore.recordSearchQuery(current)
        }
    }

    fun removeSearchHistoryItem(query: String) {
        viewModelScope.launch {
            prefsStore.removeSearchQuery(query)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            prefsStore.clearSearchHistory()
        }
    }

    fun toggleSave(story: Story, collection: String = "All") {
        viewModelScope.launch {
            repo.toggleSave(story, collection)
            _toastMessage.value = if (!story.isSaved) "Saved to Noir Archive" else "Removed from Archive"
        }
    }

    fun updateSavedNote(storyId: String, note: String) {
        viewModelScope.launch { repo.updateSavedNote(storyId, note) }
    }

    fun markRead(storyId: String) {
        viewModelScope.launch { repo.markRead(storyId) }
    }

    fun dismissStory(storyId: String) {
        viewModelScope.launch {
            repo.dismissStory(storyId)
            _toastMessage.value = "Story hidden from feed"
        }
    }

    fun toggleTopic(topic: Topic) {
        viewModelScope.launch { repo.toggleTopic(topic) }
    }

    fun markAlertRead(alert: NotificationAlert) {
        viewModelScope.launch { repo.markAlertRead(alert) }
    }

    fun deleteAlert(alert: NotificationAlert) {
        viewModelScope.launch { repo.deleteAlert(alert) }
    }

    fun markAllAlertsRead() {
        viewModelScope.launch { repo.markAllAlertsRead() }
    }

    fun clearAlerts() {
        viewModelScope.launch { repo.clearAlerts() }
    }

    fun loadInlineEnrichment(story: Story) {
        val existing = _inlineEnrichedMap.value[story.id]
        if (existing != null && existing.status == EnrichmentRepository.ENRICHED_STATUS_V2) return
        viewModelScope.launch {
            _inlineEnrichingId.value = story.id
            val result = runCatching { enrichmentRepo.enrich(story) }.getOrNull()
            if (result != null) {
                _inlineEnrichedMap.value = _inlineEnrichedMap.value + (story.id to result)
            }
            if (_inlineEnrichingId.value == story.id) {
                _inlineEnrichingId.value = null
            }
        }
    }

    fun setBriefingUnreadOnly(unreadOnly: Boolean) {
        _briefingUnreadOnly.value = unreadOnly
    }

    fun playBriefing() {
        val queue = briefingSections.value.flatMap { it.stories }.distinctBy { it.id }
        if (queue.isEmpty()) {
            _toastMessage.value = "No stories available for briefing"
            return
        }
        viewModelScope.launch { prefsStore.incrementBriefingListenCount() }
        audioController.playQueue(queue, 0)
    }

    fun playBriefingSection(section: BriefingSection) {
        val queue = section.stories.distinctBy { it.id }
        if (queue.isEmpty()) return
        viewModelScope.launch { prefsStore.incrementBriefingListenCount() }
        audioController.playQueue(queue, 0)
    }

    fun playStoryAudio(story: Story) {
        viewModelScope.launch { prefsStore.incrementBriefingListenCount() }
        audioController.playStory(story)
    }

    // Kitten TTS 2 Pico (Eleanor) On-Demand Voice Actions
    fun downloadKittenVoice() {
        _showVoicePrompt.value = false
        viewModelScope.launch { prefsStore.setBriefingVoiceEngine("kitten") }
        kittenVoiceManager.startDownload()
        _toastMessage.value = "Downloading Eleanor (~13.5 MB)…"
    }

    fun cancelKittenVoiceDownload() {
        kittenVoiceManager.cancelDownload()
        _toastMessage.value = "Voice download cancelled"
    }

    fun deleteKittenVoice() {
        kittenVoiceManager.deleteModel()
        viewModelScope.launch { prefsStore.setBriefingVoiceEngine("system") }
        _toastMessage.value = "Kitten Pico voice removed — using System Default"
    }

    fun selectKittenVoice(key: String) {
        viewModelScope.launch {
            prefsStore.setBriefingVoiceEngine("kitten")
            prefsStore.setKittenVoiceKey(key)
            _toastMessage.value = "Reporter voice: ${KittenVoiceManager.voiceDisplayName(key)}"
        }
    }

    fun selectSystemVoice() {
        viewModelScope.launch {
            prefsStore.setBriefingVoiceEngine("system")
            _toastMessage.value = "Reporter voice: System Default"
        }
    }

    fun dismissVoicePrompt(neverAsk: Boolean) {
        _showVoicePrompt.value = false
        viewModelScope.launch { prefsStore.dismissVoicePrompt(neverAsk) }
    }

    // Theme & Settings Actions
    fun setAppearanceMode(mode: String) = viewModelScope.launch { prefsStore.setAppearanceMode(mode) }
    fun setThemeId(id: String) = viewModelScope.launch { prefsStore.setThemeId(id) }
    fun setDensityMode(mode: String) = viewModelScope.launch { prefsStore.setDensityMode(mode) }
    fun setDockStyle(style: String) = viewModelScope.launch { prefsStore.setDockStyle(style) }
    fun unlockSignalKeeper() = viewModelScope.launch {
        prefsStore.setSignalKeeperUnlocked(true)
        _toastMessage.value = "Signal Keeper unlocked."
    }
    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch { prefsStore.setReducedMotion(enabled) }
    fun setImmersiveMode(enabled: Boolean) = viewModelScope.launch { prefsStore.setImmersiveMode(enabled) }
    fun setKeepAwake(enabled: Boolean) = viewModelScope.launch { prefsStore.setKeepAwake(enabled) }
    fun setOfflineOnly(enabled: Boolean) = viewModelScope.launch { prefsStore.setOfflineOnly(enabled) }

    fun setAutoRefresh(enabled: Boolean) = viewModelScope.launch {
        prefsStore.setAutoRefresh(enabled)
        NewsroomSyncWorker.schedule(appContext, enabled)
    }

    fun toggleNotifPref(key: String, value: Boolean) = viewModelScope.launch {
        prefsStore.updateNotifPrefs { p ->
            when (key) {
                "breaking" -> p.copy(breaking = value)
                "models" -> p.copy(models = value)
                "research" -> p.copy(research = value)
                "developer" -> p.copy(developer = value)
                "updates" -> p.copy(updates = value)
                "dailyBriefing" -> p.copy(dailyBriefing = value)
                "sound" -> p.copy(soundEnabled = value)
                "vibration" -> p.copy(vibrationEnabled = value)
                "previews" -> p.copy(previewsEnabled = value)
                "quietHours" -> p.copy(quietHoursEnabled = value)
                else -> p
            }
        }
    }

    fun setNotifDailyLimit(limit: Int) = viewModelScope.launch {
        prefsStore.updateNotifPrefs { it.copy(dailyLimit = limit) }
    }

    fun clearCache() = viewModelScope.launch {
        repo.clearCache()
        repo.ensureSeeded()
        refreshCacheSize()
        _toastMessage.value = "Cache cleared (saved stories preserved)"
    }

    fun openSystemNotifSettings() = notificationManager.openSystemNotificationSettings()
    fun openChannelSettings(channelId: String) = notificationManager.openChannelSettings(channelId)

    private fun refreshCacheSize() {
        viewModelScope.launch { _cacheBytes.value = repo.getCacheSizeBytes() }
    }
}

sealed interface ArticleLoadState {
    data object Loading : ArticleLoadState
    data object Ready : ArticleLoadState
    data class Unavailable(val storyId: String) : ArticleLoadState
}

@HiltViewModel
class ArticleViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: IntelligenceRepository,
    private val enrichmentRepo: EnrichmentRepository,
    private val prefsStore: NoirPreferencesDataStore,
    val audioController: BriefingAudioController,
) : ViewModel() {

    private val storyId: String = savedStateHandle.get<String>("storyId").orEmpty()

    val story: StateFlow<Story?> = repo.observeStory(storyId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _enriched = MutableStateFlow<EnrichedIntel?>(null)
    val enriched: StateFlow<EnrichedIntel?> = _enriched.asStateFlow()

    private val _isEnriching = MutableStateFlow(false)
    val isEnriching: StateFlow<Boolean> = _isEnriching.asStateFlow()

    private val _related = MutableStateFlow<List<Story>>(emptyList())
    val related: StateFlow<List<Story>> = _related.asStateFlow()

    private val _loadState = MutableStateFlow<ArticleLoadState>(ArticleLoadState.Loading)
    val loadState: StateFlow<ArticleLoadState> = _loadState.asStateFlow()

    val audioState: StateFlow<BriefingAudioState> = audioController.state

    init {
        viewModelScope.launch {
            if (storyId.isBlank()) {
                _loadState.value = ArticleLoadState.Unavailable(storyId)
                return@launch
            }
            // Guarantee seed & DB readiness on cold-start / process-death notification tap
            repo.ensureSeeded()
            val s = repo.getStory(storyId)
            if (s == null) {
                _loadState.value = ArticleLoadState.Unavailable(storyId)
                return@launch
            }
            _loadState.value = ArticleLoadState.Ready
            repo.markRead(storyId)

            val all = repo.stories.first()
            _related.value = all.filter { other ->
                other.id != s.id && (other.source == s.source || other.tags.any { it in s.tags })
            }.take(4)

            _isEnriching.value = true
            _enriched.value = enrichmentRepo.enrich(s)
            _isEnriching.value = false
        }
    }

    fun toggleSave(story: Story) {
        viewModelScope.launch { repo.toggleSave(story) }
    }

    fun playAudio(story: Story) {
        val st = audioController.state.value
        if (st.currentStoryId == story.id) {
            if (st.isSynthesizing) return
            if (st.error == null && st.durationMs > 0L) {
                audioController.togglePlayPause()
                return
            }
        }
        viewModelScope.launch { prefsStore.incrementBriefingListenCount() }
        audioController.playStory(story)
    }

    fun togglePlayPause() = audioController.togglePlayPause()
    fun prevAudio() = audioController.previous()
    fun nextAudio() = audioController.next()
    fun dismissAudio() = audioController.dismiss()
}

@HiltViewModel
class RankingsViewModel @Inject constructor(
    private val repo: RankingsRepository,
    private val prefsStore: NoirPreferencesDataStore,
) : ViewModel() {

    val pillars: List<RankingPillar> = repo.pillars
    val categories: List<RankingCategory> = repo.categories
    val childCategories: List<RankingCategory> = repo.categories.filter { it.id != "open-weight" }
    val presets: List<RankingPreset> = repo.presets
    val benchmarks: List<BenchmarkRegistryItem> = repo.benchmarks
    val allModels: List<RankedModel> get() = repo.modelsFlow.value

    val syncLabel: StateFlow<String> = repo.syncLabel
    val alertLogs: StateFlow<List<RankingAlertLog>> = repo.alertLogs

    val followedIds: StateFlow<List<String>> = repo.followedIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<UserPreferences> = prefsStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    private val _selectedTab = MutableStateFlow("leaderboard")
    val selectedTab: StateFlow<String> = _selectedTab.asStateFlow()

    /** Parent node: "all", "commercial", or "open-weights". */
    private val _selectedLicenseNode = MutableStateFlow("all")
    val selectedLicenseNode: StateFlow<String> = _selectedLicenseNode.asStateFlow()

    private val _selectedCategory = MutableStateFlow("general-llm")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedPreset = MutableStateFlow("all")
    val selectedPreset: StateFlow<String> = _selectedPreset.asStateFlow()

    private val _trendRange = MutableStateFlow("30d")
    val trendRange: StateFlow<String> = _trendRange.asStateFlow()

    private val _compareIds = MutableStateFlow(listOf("claude-fable-5-2", "gpt-6-3-astra", "deepseek-v4-pro"))
    val compareIds: StateFlow<List<String>> = _compareIds.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _refreshState = MutableStateFlow(RefreshUiState())
    val refreshState: StateFlow<RefreshUiState> = _refreshState.asStateFlow()
    private var refreshResetJob: Job? = null

    private val _selectedModel = MutableStateFlow<RankedModel?>(null)
    val selectedModel: StateFlow<RankedModel?> = _selectedModel.asStateFlow()

    /** Live model counts for each child category scoped to the active Commercial / Open-Weights parent node. */
    val categoryCounts: StateFlow<Map<String, Int>> = combine(
        repo.modelsFlow,
        _selectedLicenseNode,
    ) { liveModels, parentNode ->
        val scoped = filterByParentNode(liveModels, parentNode)
        childCategories.associate { cat ->
            cat.id to scoped.count { it.categories.contains(cat.id) || it.scores.containsKey(cat.id) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    /** Live totals for the parent node pills scoped to the active child category. */
    val parentNodeCounts: StateFlow<Triple<Int, Int, Int>> = combine(
        repo.modelsFlow,
        _selectedCategory,
    ) { liveModels, cat ->
        val inCat = liveModels.filter { it.categories.contains(cat) || it.scores.containsKey(cat) }
        Triple(inCat.size, inCat.count { !it.openWeight }, inCat.count { it.openWeight })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Triple(0, 0, 0))

    val filteredModels: StateFlow<List<RankedModel>> = combine(
        repo.modelsFlow,
        _selectedLicenseNode,
        _selectedCategory,
        _selectedPreset,
        followedIds,
    ) { liveModels, parentNode, cat, preset, followed ->
        val parentScoped = filterByParentNode(liveModels, parentNode)
        val catScoped = parentScoped.filter { it.categories.contains(cat) || it.scores.containsKey(cat) }

        val presetFiltered = when (preset) {
            "autonomous-coding" -> parentScoped.filter { it.categories.any { c -> c.contains("coding") || c.contains("agent") } }
            "free-open" -> parentScoped.filter { it.openWeight }
            "best-inr" -> catScoped.ifEmpty { parentScoped }.sortedByDescending { it.valueScore }
            "low-memory" -> parentScoped.filter { it.minRamGb in 1..48 }
            "reasoning" -> parentScoped.filter { it.categories.contains("reasoning") || it.categories.contains("general-llm") }
            "image-gen" -> parentScoped.filter { it.categories.contains("image-gen") }
            "following" -> liveModels.filter { it.id in followed }
            else -> catScoped
        }

        val withFollow = presetFiltered.map { it.copy(isFollowed = it.id in followed) }
        if (preset == "best-inr") {
            withFollow.sortedByDescending { it.valueScore }
        } else {
            withFollow.sortedByDescending { it.scores[cat] ?: it.primaryMetric }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun filterByParentNode(models: List<RankedModel>, parentNode: String): List<RankedModel> = when (parentNode) {
        "commercial" -> models.filter { !it.openWeight }
        "open-weights" -> models.filter { it.openWeight }
        else -> models
    }

    fun selectTab(tab: String) { _selectedTab.value = tab }
    fun selectLicenseNode(node: String) { _selectedLicenseNode.value = node }
    fun selectCategory(catId: String) { _selectedCategory.value = catId }
    fun selectPreset(presetId: String) { _selectedPreset.value = presetId }
    fun selectTrendRange(range: String) { _trendRange.value = range }
    fun openModelProfile(model: RankedModel?) { _selectedModel.value = model }

    fun dismissRefreshStatus() {
        refreshResetJob?.cancel()
        _refreshState.value = RefreshUiState()
    }

    fun toggleFollow(model: RankedModel) {
        viewModelScope.launch { repo.toggleFollow(model.id, model.isFollowed) }
    }

    fun toggleCompare(modelId: String) {
        val current = _compareIds.value.toMutableList()
        if (modelId in current) {
            if (current.size > 1) current.remove(modelId)
        } else {
            if (current.size >= 3) current.removeAt(0)
            current.add(modelId)
        }
        _compareIds.value = current
    }

    fun toggleCurrency() {
        viewModelScope.launch {
            val next = if (preferences.value.currency == "USD") "INR" else "USD"
            prefsStore.setCurrency(next)
        }
    }

    fun toggleAlertRule(key: String, value: Boolean) = viewModelScope.launch {
        prefsStore.updateRankingAlertRules { r ->
            when (key) {
                "newReleases" -> r.copy(newReleases = value)
                "newLeaders" -> r.copy(newLeaders = value)
                "rankShifts" -> r.copy(rankShifts = value)
                "benchmarkRecords" -> r.copy(benchmarkRecords = value)
                "priceDrops" -> r.copy(priceDrops = value)
                "openWeight" -> r.copy(openWeight = value)
                "deprecations" -> r.copy(deprecations = value)
                else -> r
            }
        }
    }

    fun refreshLivePulse() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            refreshResetJob?.cancel()
            _isRefreshing.value = true
            _refreshState.value = RefreshUiState(phase = RefreshPhase.REFRESHING, message = "Syncing index")
            val updates = runCatching { repo.refreshLivePulse() }.getOrElse { -1 }
            _isRefreshing.value = false
            val (phase, msg, hold) = when {
                updates > 0 -> Triple(RefreshPhase.SUCCESS, "Pulse synced", NoirRefreshPhysics.SUCCESS_HOLD_MS)
                updates == 0 -> Triple(RefreshPhase.ERROR, "Retry", NoirRefreshPhysics.ERROR_HOLD_MS)
                else -> Triple(RefreshPhase.ERROR, "Retry", NoirRefreshPhysics.ERROR_HOLD_MS)
            }
            _refreshState.value = RefreshUiState(phase = phase, message = msg)
            refreshResetJob = viewModelScope.launch {
                delay(hold)
                if (_refreshState.value.phase == phase) {
                    _refreshState.value = RefreshUiState()
                }
            }
        }
    }

    fun formatPrice(usd: Double?): String = repo.formatPrice(usd, preferences.value.currency)
}
