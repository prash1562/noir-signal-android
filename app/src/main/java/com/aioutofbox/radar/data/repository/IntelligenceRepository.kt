package com.aioutofbox.radar.data.repository

import android.content.Context
import com.aioutofbox.radar.data.local.AuditDao
import com.aioutofbox.radar.data.local.AuditEntryEntity
import com.aioutofbox.radar.data.local.EnrichedIntelDao
import com.aioutofbox.radar.data.local.NoirPreferencesDataStore
import com.aioutofbox.radar.data.local.NotificationDao
import com.aioutofbox.radar.data.local.PipelineDao
import com.aioutofbox.radar.data.local.SourceHealthDao
import com.aioutofbox.radar.data.local.StoryDao
import com.aioutofbox.radar.data.local.TopicDao
import com.aioutofbox.radar.data.mapper.EntityMappers.toDomain
import com.aioutofbox.radar.data.mapper.EntityMappers.toEntity
import com.aioutofbox.radar.data.remote.ConditionalFetchClient
import com.aioutofbox.radar.data.remote.ConditionalFetchResult
import com.aioutofbox.radar.data.remote.DevToApiService
import com.aioutofbox.radar.data.remote.GitHubApiService
import com.aioutofbox.radar.data.remote.HackerNewsApiService
import com.aioutofbox.radar.data.remote.HuggingFaceApiService
import com.aioutofbox.radar.data.remote.RedditApiService
import com.aioutofbox.radar.data.remote.RssFeedEngine
import com.aioutofbox.radar.data.seed.SeedDataLoader
import com.aioutofbox.radar.domain.engine.FeedQualityFilter
import com.aioutofbox.radar.domain.engine.FeedTier2Engine
import com.aioutofbox.radar.domain.engine.IngestOutcome
import com.aioutofbox.radar.domain.engine.StoryDeduplicator
import com.aioutofbox.radar.domain.model.AuditEntry
import com.aioutofbox.radar.domain.model.NotificationAlert
import com.aioutofbox.radar.domain.model.PipelineItem
import com.aioutofbox.radar.domain.model.ReporterAgent
import com.aioutofbox.radar.domain.model.SourceHealth
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.domain.model.Topic
import com.aioutofbox.radar.platform.notification.NoirNotificationManager
import com.aioutofbox.radar.platform.widget.NoirWidgetRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min

data class SyncReport(
    val newCount: Int,
    val updatedCount: Int,
    val duplicateCount: Int,
    val failedSources: Int,
    val timestampLabel: String,
    val notifiedStories: List<Story> = emptyList(),
    val totalSources: Int = 8,
)

@Singleton
class IntelligenceRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
    private val seedLoader: SeedDataLoader,
    private val storyDao: StoryDao,
    private val enrichedDao: EnrichedIntelDao,
    private val topicDao: TopicDao,
    private val notificationDao: NotificationDao,
    private val sourceHealthDao: SourceHealthDao,
    private val pipelineDao: PipelineDao,
    private val auditDao: AuditDao,
    private val prefsStore: NoirPreferencesDataStore,
    private val gitHubApi: GitHubApiService,
    private val hfApi: HuggingFaceApiService,
    private val hnApi: HackerNewsApiService,
    private val devToApi: DevToApiService,
    private val redditApi: RedditApiService,
    private val fetchClient: ConditionalFetchClient,
    private val notificationManager: NoirNotificationManager,
    private val widgetRepository: NoirWidgetRepository,
) {
    private val syncMutex = Mutex()
    private val numFmt = NumberFormat.getIntegerInstance(Locale.US)

    fun observeTier2Stories(seenIdsFlow: Flow<Set<String>>): Flow<List<Story>> =
        combine(storyDao.observeActiveStories(), seenIdsFlow) { list, seenIds ->
            val now = System.currentTimeMillis()
            val quality = list.mapNotNull { entity ->
                val domain = entity.toDomain(json)
                if (!FeedQualityFilter.isHighSignal(domain)) return@mapNotNull null
                domain.copy(feedScore = StoryDeduplicator.computeFreshFeedScore(domain, now))
            }
            FeedTier2Engine.composeTier2Feed(quality, seenIds = seenIds, nowMs = now)
        }.flowOn(Dispatchers.Default)

    val stories: Flow<List<Story>> = storyDao.observeActiveStories()
        .map { list ->
            val now = System.currentTimeMillis()
            val quality = list.mapNotNull { entity ->
                val domain = entity.toDomain(json)
                if (!FeedQualityFilter.isHighSignal(domain)) return@mapNotNull null
                domain.copy(feedScore = StoryDeduplicator.computeFreshFeedScore(domain, now))
            }
            FeedTier2Engine.composeTier2Feed(quality, seenIds = emptySet(), nowMs = now)
        }
        .flowOn(Dispatchers.Default)

    val savedStories: Flow<List<Story>> = storyDao.observeSavedStories()
        .map { list -> list.map { it.toDomain(json) } }

    val topics: Flow<List<Topic>> = topicDao.observeTopics()
        .map { list -> list.map { it.toDomain() } }

    val alerts: Flow<List<NotificationAlert>> = notificationDao.observeAlerts()
        .map { list -> list.map { it.toDomain() } }

    val unreadAlertCount: Flow<Int> = notificationDao.observeUnreadCount()

    val sourceHealth: Flow<List<SourceHealth>> = sourceHealthDao.observeAll()
        .map { list -> list.map { it.toDomain() } }

    val pipeline: Flow<List<PipelineItem>> = pipelineDao.observeAll()
        .map { list -> list.map { it.toDomain() } }

    val auditLog: Flow<List<AuditEntry>> = auditDao.observeRecent()
        .map { list -> list.map { it.toDomain() } }

    fun getReporters(): List<ReporterAgent> = seedLoader.loadReporters()

    fun observeStory(id: String): Flow<Story?> = storyDao.observeStoryById(id)
        .map { it?.toDomain(json) }

    suspend fun getStory(id: String): Story? = withContext(Dispatchers.IO) {
        storyDao.getStoryById(id)?.toDomain(json)
    }

    suspend fun searchStories(query: String): List<Story> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        storyDao.searchStories(query.trim()).map { it.toDomain(json) }
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        prefsStore.migrateFromLegacyV2IfNeeded()
        if (storyDao.countStories() == 0) {
            val now = System.currentTimeMillis()
            val seeds = seedLoader.loadSeedStories().mapIndexed { idx, raw ->
                val seedTs = StoryDeduplicator.parseStoryDateMs(
                    raw.date,
                    now - (idx + 1) * 24L * 3_600_000L,
                )
                val dated = if (raw.firstDetectedAt > 0L) raw else raw.copy(firstDetectedAt = seedTs)
                when (val outcome = StoryDeduplicator.ingest(dated, emptyList(), seedTs)) {
                    is IngestOutcome.New -> outcome.story
                    is IngestOutcome.Updated -> outcome.story
                    is IngestOutcome.Duplicate -> outcome.story
                }
            }
            storyDao.upsertStories(seeds.map { it.toEntity(json) })
            widgetRepository.syncStories(seeds)
        }
        if (topicDao.countTopics() == 0) {
            topicDao.insertAll(seedLoader.loadDefaultTopics().map { it.toEntity() })
        }
        if (pipelineDao.count() == 0) {
            pipelineDao.insertAll(
                listOf(
                    PipelineItem("p-1", "Qwen4-35B-A3B Local 18GB Test", "60s Hinglish + 6m English", "Scripting", "2026-12-15"),
                    PipelineItem("p-2", "Amazon Ergo 1.1T Open-Weight Breakdown", "6m English Deep Dive", "Production", "2026-12-13"),
                ).map { it.toEntity() },
            )
        }
        if (sourceHealthDao.observeAll().first().isEmpty()) {
            sourceHealthDao.upsertAll(defaultSourceHealth().map { it.toEntity() })
        }
    }

    @Volatile private var redditAfterCursor: String? = null
    @Volatile private var lastRemotePageFetched: Int = 1

    suspend fun getActivePage(limit: Int, offset: Int): List<Story> = withContext(Dispatchers.IO) {
        storyDao.getActivePage(limit, offset).map { it.toDomain(json) }
    }

    suspend fun countActiveStories(): Int = withContext(Dispatchers.IO) {
        storyDao.countActiveStories()
    }

    /**
     * Synchronizes all live HTTPS intelligence sources concurrently (6 JSON APIs + 8 primary AI lab RSS/Atom feeds
     * on page 1) with Mutex deduplication, conditional ETag/Last-Modified sync, exponential backoff on 429/403/5xx,
     * 4-level story deduplication/clustering, notification cooldowns/quiet hours, Room persistence, and widget updates.
     * Supports `page > 1` for genuine remote pagination behind "Load More".
     */
    suspend fun syncAllSources(
        notifyUser: Boolean = false,
        page: Int = 1,
        forceRefresh: Boolean = false,
    ): SyncReport = withContext(Dispatchers.IO) {
        if (!syncMutex.tryLock()) {
            return@withContext SyncReport(0, 0, 0, 0, "SYNCING", totalSources = 0)
        }
        try {
            val safePage = page.coerceAtLeast(1)
            if (safePage == 1) redditAfterCursor = null
            lastRemotePageFetched = safePage

            val now = System.currentTimeMillis()
            val timeLabel = SimpleDateFormat("HH:mm", Locale.US).format(Date(now))
            val prefs = prefsStore.preferences.first()
            if (prefs.offlineOnlyMode) {
                return@withContext SyncReport(0, 0, 0, 0, "OFFLINE", totalSources = 0)
            }

            val healthResults = mutableListOf<SourceHealth>()
            val incomingAll = mutableListOf<Story>()

            val results = coroutineScope {
                buildList {
                    add(async { fetchSource("github", "GitHub", forceRefresh) { fetchGitHubStories(safePage) } })
                    add(async { fetchSource("huggingface", "Hugging Face", forceRefresh) { fetchHfModels(safePage) } })
                    add(async { fetchSource("papers", "HF Papers", forceRefresh) { fetchHfPapers(safePage) } })
                    add(async { fetchSource("dev", "DEV.to", forceRefresh) { fetchDevToStories(safePage) } })
                    add(async { fetchSource("hn", "Hacker News", forceRefresh) { fetchHnStories(safePage) } })
                    add(async { fetchSource("reddit", "Reddit AI", forceRefresh) { fetchRedditStories(if (safePage == 1) null else redditAfterCursor) } })
                    if (safePage == 1) {
                        add(async { fetchPrimaryRssFeeds(forceRefresh) })
                        add(async { fetchHighlightNewsFeeds(forceRefresh) })
                    }
                }.awaitAll()
            }

            var failed = 0
            results.forEach { (health, stories) ->
                healthResults.add(health)
                incomingAll.addAll(stories)
                if (health.status == "DEGRADED") failed++
            }
            sourceHealthDao.upsertAll(healthResults.map { it.toEntity() })

            val existing = storyDao.getAllStoriesOnce().map { it.toDomain(json) }.toMutableList()
            val junkIds = existing.filter { !it.isSaved && !FeedQualityFilter.isHighSignal(it) }.map { it.id }
            if (junkIds.isNotEmpty()) {
                junkIds.chunked(200).forEach { storyDao.deleteUnsavedByIds(it) }
                existing.removeAll { it.id in junkIds.toSet() }
            }

            var newCount = 0
            var updatedCount = 0
            var dupCount = 0
            val notified = mutableListOf<Story>()
            val toPersist = mutableListOf<com.aioutofbox.radar.data.local.StoryEntity>()
            val newAudits = mutableListOf<AuditEntryEntity>()
            val tsAudit = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(now))

            for (incoming in incomingAll) {
                when (val outcome = StoryDeduplicator.ingest(incoming, existing, now)) {
                    is IngestOutcome.New -> {
                        existing.add(0, outcome.story)
                        toPersist.add(outcome.story.toEntity(json))
                        newAudits.add(
                            AuditEntryEntity(
                                timestamp = tsAudit,
                                outcome = "NEW",
                                headline = outcome.story.title.take(72),
                                reporterId = outcome.story.reporterId,
                                detail = outcome.story.verificationStatus,
                            ),
                        )
                        newCount++
                        if (maybeCreateAlert(outcome.story, now, emitOsNotification = notifyUser)) {
                            notified.add(outcome.story)
                        }
                    }
                    is IngestOutcome.Updated -> {
                        val idx = existing.indexOfFirst { it.id == outcome.story.id }
                        if (idx >= 0) existing[idx] = outcome.story
                        toPersist.add(outcome.story.toEntity(json))
                        newAudits.add(
                            AuditEntryEntity(
                                timestamp = tsAudit,
                                outcome = "UPDATED",
                                headline = outcome.story.title.take(72),
                                reporterId = outcome.story.reporterId,
                                detail = "Novelty ${outcome.novelty}/100 · ${incoming.publisher}",
                            ),
                        )
                        updatedCount++
                        if (maybeCreateAlert(outcome.story, now, emitOsNotification = notifyUser)) {
                            notified.add(outcome.story)
                        }
                    }
                    is IngestOutcome.Duplicate -> {
                        val idx = existing.indexOfFirst { it.id == outcome.story.id }
                        if (idx >= 0) existing[idx] = outcome.story
                        toPersist.add(outcome.story.toEntity(json))
                        dupCount++
                    }
                }
            }

            // Single batched write triggers ONE Room Flow invalidation instead of 100+ UI recompositions!
            if (toPersist.isNotEmpty()) {
                storyDao.upsertStories(toPersist)
            }
            if (newAudits.isNotEmpty()) {
                auditDao.insertAll(newAudits)
            }

            storyDao.evictOldStories(keepCount = 240)
            enrichedDao.evictOlderThan(now - 7L * 24 * 3600 * 1000)
            auditDao.trim()

            val syncLabel = if (failed == results.size) "DEGRADED" else "LIVE · $timeLabel"
            prefsStore.setLastSync(now, syncLabel)

            val activeForWidget = existing.filter { !it.isDismissed && it.status != "ARCHIVED" }
                .sortedByDescending { it.feedScore }
                .take(20)
            widgetRepository.syncStories(activeForWidget)

            SyncReport(newCount, updatedCount, dupCount, failed, syncLabel, notified, totalSources = results.size)
        } finally {
            syncMutex.unlock()
        }
    }

    private suspend fun fetchSource(
        key: String,
        name: String,
        forceRefresh: Boolean = false,
        block: suspend () -> List<Story>,
    ): Pair<SourceHealth, List<Story>> {
        val nowMs = System.currentTimeMillis()
        if (!forceRefresh && fetchClient.isInBackoff(key, nowMs)) {
            return SourceHealth(
                key = key,
                name = name,
                status = "CACHED",
                httpCode = "BACKOFF",
                lastSuccessIso = "Paused",
                itemCount = 0,
                error = "Rate-limit backoff active",
            ) to emptyList()
        }
        val nowIso = SimpleDateFormat("HH:mm", Locale.US).format(Date(nowMs))
        return try {
            val list = block()
            fetchClient.recordSuccess(key)
            SourceHealth(
                key = key,
                name = name,
                status = "LIVE",
                httpCode = "200",
                lastSuccessIso = nowIso,
                itemCount = list.size,
            ) to list
        } catch (t: Throwable) {
            val code = (t as? HttpException)?.code() ?: 0
            fetchClient.recordFailure(key, code, nowMs)
            SourceHealth(
                key = key,
                name = name,
                status = "DEGRADED",
                httpCode = if (code > 0) "$code" else "ERR",
                lastSuccessIso = "Cached",
                itemCount = 0,
                error = t.message?.take(80) ?: "Network error",
            ) to emptyList()
        }
    }

    private suspend fun fetchPrimaryRssFeeds(forceRefresh: Boolean = false): Pair<SourceHealth, List<Story>> = coroutineScope {
        val nowIso = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        val outcomes = RssFeedEngine.PRIMARY_FEEDS.map { feed ->
            async {
                val res = fetchClient.fetchText(
                    sourceKey = "rss-${feed.key}",
                    url = feed.url,
                    ignoreConditional = forceRefresh,
                )
                val parsed = when (res) {
                    is ConditionalFetchResult.Body -> RssFeedEngine.parseFeedXml(res.content, feed)
                    else -> emptyList()
                }
                res to parsed
            }
        }.awaitAll()

        val stories = outcomes.flatMap { it.second }
        val okCount = outcomes.count { it.first is ConditionalFetchResult.Body }
        val notModifiedCount = outcomes.count { it.first is ConditionalFetchResult.NotModified }
        val backoffCount = outcomes.count { it.first is ConditionalFetchResult.SkippedBackoff }
        val failCount = outcomes.count { it.first is ConditionalFetchResult.Failed }
        val total = RssFeedEngine.PRIMARY_FEEDS.size
        val healthyCount = okCount + notModifiedCount + backoffCount

        val health = when {
            healthyCount == 0 -> SourceHealth(
                key = "rss_primary",
                name = "Primary AI Labs (RSS)",
                status = "DEGRADED",
                httpCode = "ERR",
                lastSuccessIso = "Cached",
                itemCount = 0,
                error = "All $total RSS feeds unreachable",
            )
            okCount == 0 && notModifiedCount > 0 -> SourceHealth(
                key = "rss_primary",
                name = "Primary AI Labs (RSS)",
                status = "LIVE",
                httpCode = "304",
                lastSuccessIso = nowIso,
                itemCount = 0,
                error = "$notModifiedCount/$total unchanged",
            )
            else -> SourceHealth(
                key = "rss_primary",
                name = "Primary AI Labs (RSS)",
                status = "LIVE",
                httpCode = "200",
                lastSuccessIso = nowIso,
                itemCount = stories.size,
                error = if (failCount > 0) "$failCount/$total feeds paused" else "",
            )
        }
        health to stories
    }

    private suspend fun fetchHighlightNewsFeeds(forceRefresh: Boolean = false): Pair<SourceHealth, List<Story>> = coroutineScope {
        val nowIso = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        val outcomes = RssFeedEngine.ALL_HIGHLIGHT_FEEDS.map { feed ->
            async {
                val res = fetchClient.fetchText(
                    sourceKey = "hl-${feed.key}",
                    url = feed.url,
                    ignoreConditional = forceRefresh,
                )
                val parsed = when (res) {
                    is ConditionalFetchResult.Body -> RssFeedEngine.parseFeedXml(res.content, feed)
                    else -> emptyList()
                }
                res to parsed
            }
        }.awaitAll()

        val stories = outcomes.flatMap { it.second }
        val okCount = outcomes.count { it.first is ConditionalFetchResult.Body }
        val notModifiedCount = outcomes.count { it.first is ConditionalFetchResult.NotModified }
        val backoffCount = outcomes.count { it.first is ConditionalFetchResult.SkippedBackoff }
        val failCount = outcomes.count { it.first is ConditionalFetchResult.Failed }
        val total = RssFeedEngine.ALL_HIGHLIGHT_FEEDS.size
        val healthyCount = okCount + notModifiedCount + backoffCount

        val health = when {
            healthyCount == 0 -> SourceHealth(
                key = "ai_highlights",
                name = "AI Highlights & Google News",
                status = "DEGRADED",
                httpCode = "ERR",
                lastSuccessIso = "Cached",
                itemCount = 0,
                error = "All $total highlight feeds unreachable",
            )
            okCount == 0 && notModifiedCount > 0 -> SourceHealth(
                key = "ai_highlights",
                name = "AI Highlights & Google News",
                status = "LIVE",
                httpCode = "304",
                lastSuccessIso = nowIso,
                itemCount = 0,
                error = "$notModifiedCount/$total unchanged",
            )
            else -> SourceHealth(
                key = "ai_highlights",
                name = "AI Highlights & Google News",
                status = "LIVE",
                httpCode = "200",
                lastSuccessIso = nowIso,
                itemCount = stories.size,
                error = if (failCount > 0) "$failCount/$total feeds paused" else "",
            )
        }
        health to stories
    }

    private suspend fun fetchGitHubStories(page: Int = 1): List<Story> {
        val nowMs = System.currentTimeMillis()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cutoff14d = fmt.format(Date(nowMs - 14L * 24 * 3600 * 1000))
        val risingQuery = "(ai OR llm OR agent OR mcp) created:>$cutoff14d stars:>75 forks:>8"
        val rising = gitHubApi.searchTrendingAiRepos(
            query = risingQuery,
            sort = "stars",
            order = "desc",
            perPage = 18,
            page = page,
        ).items

        val combined = if (page == 1 && rising.size < 8) {
            val cutoff7d = fmt.format(Date(nowMs - 7L * 24 * 3600 * 1000))
            val fallback = runCatching {
                gitHubApi.searchTrendingAiRepos(
                    query = "(ai OR llm OR agent OR mcp) stars:>250 forks:>25 pushed:>$cutoff7d",
                    sort = "stars",
                    order = "desc",
                    perPage = 15,
                    page = 1,
                ).items
            }.getOrDefault(emptyList())
            (rising + fallback).distinctBy { it.id }
        } else {
            rising
        }

        return combined.filter { repo ->
            FeedQualityFilter.isQualityGitHubRepo(
                fullName = repo.fullName,
                description = repo.description,
                stars = repo.stars,
                forks = repo.forks,
            )
        }.map { repo ->
            // Stamp GitHub repos by real launch/creation date (NOT pushedAt) so README commits don't hijack top slots
            val rawTs = repo.createdAt ?: repo.pushedAt.orEmpty()
            val pubMs = StoryDeduplicator.parseStoryDateMs(rawTs, nowMs)
            val hot = min(99, 75 + floor(log10(max(10, repo.stars).toDouble()) * 5.0).toInt())
            val licenseName = repo.license?.spdxId?.takeIf { it != "NOASSERTION" } ?: repo.license?.name
            val topicTags = repo.topics.take(3).map { it.replace('-', ' ').replaceFirstChar(Char::uppercase) }
            val metaParts = buildList {
                repo.language?.takeIf(String::isNotBlank)?.let { add(it) }
                add("★ ${numFmt.format(repo.stars)}")
                add("Forks ${numFmt.format(repo.forks)}")
                licenseName?.let { add(it) }
            }
            val desc = repo.description?.trim().orEmpty()
            Story(
                id = "gh-${repo.id}",
                title = repo.fullName,
                source = "github",
                publisher = "GitHub · ★ ${numFmt.format(repo.stars)}",
                date = rawTs.take(10),
                hotScore = hot,
                breaking = repo.stars > 12_000,
                readTime = "3 min read",
                metaStat = metaParts.joinToString(" · "),
                summary = desc,
                whyItMatters = "", // Never invent generic filler; populated live via GitHub enrichment
                url = repo.htmlUrl,
                poster = "https://opengraph.githubassets.com/1/${repo.fullName}",
                tags = (listOfNotNull("GitHub", repo.language) + topicTags).distinct().take(4),
                reason = "",
                tier = 1,
                firstDetectedAt = pubMs,
                lastUpdatedAt = pubMs,
            )
        }
    }

    private suspend fun fetchHfModels(page: Int = 1): List<Story> = coroutineScope {
        val nowMs = System.currentTimeMillis()
        // Over-fetch slightly so after strict quality filtering we still get a rich set of real launches
        val fetchLimit = (30 * page).coerceAtMost(60)
        val trendingDeferred = async {
            runCatching { hfApi.getTrendingModels(limit = fetchLimit) }.getOrDefault(emptyList())
        }
        val newestDeferred = async {
            runCatching { hfApi.getLatestModels(limit = fetchLimit) }.getOrDefault(emptyList())
        }
        val merged = (trendingDeferred.await() + newestDeferred.await())
            .filter { m ->
                FeedQualityFilter.isQualityHfModel(
                    modelId = m.id,
                    likes = m.likes,
                    downloads = m.downloads,
                    pipelineTag = m.pipelineTag,
                    hasSafetensors = (m.safetensors?.total ?: 0L) > 0L,
                )
            }
            .distinctBy { it.id }
            .take((15 * page).coerceAtMost(35))

        merged.map { m ->
            val rawTs = m.lastModified ?: m.createdAt.orEmpty()
            val pubMs = StoryDeduplicator.parseStoryDateMs(rawTs, nowMs)
            val hot = min(99, 76 + floor(log10(max(10, m.likes).toDouble()) * 6.0).toInt())
            val licenseTag = m.tags.firstOrNull { it.startsWith("license:") }?.removePrefix("license:")
            val paramLabel = m.safetensors?.total?.let { "${"%.1f".format(it / 1e9)}B params" }
            val access = if (m.gated) "Gated access" else "Open weights"
            val summaryParts = buildList {
                m.pipelineTag?.takeIf(String::isNotBlank)?.let { add("Task: $it") }
                paramLabel?.let { add(it) }
                m.libraryName?.takeIf(String::isNotBlank)?.let { add("Framework: $it") }
                licenseTag?.let { add("License: $it") }
                add(access)
            }
            Story(
                id = "hf-${m.id}",
                title = m.id,
                source = "huggingface",
                publisher = "Hugging Face · ♥ ${numFmt.format(m.likes)}",
                date = rawTs.take(10),
                hotScore = hot,
                breaking = m.likes > 1500,
                readTime = "3 min read",
                metaStat = listOfNotNull(m.pipelineTag, paramLabel, "♥ ${numFmt.format(m.likes)}", "DL ${numFmt.format(m.downloads)}").joinToString(" · "),
                summary = summaryParts.joinToString(" · "),
                whyItMatters = "",
                url = "https://huggingface.co/${m.id}",
                poster = "https://cdn-thumbnails.huggingface.co/social-thumbnails/models/${m.id}.png",
                tags = listOfNotNull("Hugging Face", m.pipelineTag, m.libraryName, licenseTag).distinct().take(4),
                reason = "",
                tier = 1,
                firstDetectedAt = pubMs,
                lastUpdatedAt = pubMs,
            )
        }
    }

    private suspend fun fetchHfPapers(page: Int = 1): List<Story> {
        val nowMs = System.currentTimeMillis()
        return hfApi.getDailyPapers(limit = (20 * page).coerceAtMost(45)).mapNotNull { entry ->
            val p = entry.paper
            val title = p?.title ?: entry.title ?: return@mapNotNull null
            val paperId = p?.id ?: entry.id ?: title.take(12)
            val upvotes = p?.upvotes ?: entry.upvotes
            if (!FeedQualityFilter.isQualityPaper(upvotes, !p?.githubRepo.isNullOrBlank())) {
                return@mapNotNull null
            }
            val authors = p?.authors?.mapNotNull { it.name?.takeIf(String::isNotBlank) }.orEmpty()
            val authorLine = when {
                authors.size > 3 -> "${authors.take(3).joinToString(", ")} +${authors.size - 3}"
                authors.isNotEmpty() -> authors.joinToString(", ")
                else -> ""
            }
            val rawTs = (entry.publishedAt ?: p?.publishedAt).orEmpty()
            val pubMs = StoryDeduplicator.parseStoryDateMs(rawTs, nowMs)
            val abstractText = (p?.summary ?: entry.summary)?.trim().orEmpty().replace(Regex("""\s+"""), " ")
            Story(
                id = "ppr-$paperId",
                title = title,
                source = "papers",
                publisher = "HF Daily Papers · ▲ $upvotes",
                date = rawTs.take(10),
                hotScore = min(96, 74 + min(20, upvotes / 3)),
                breaking = false,
                readTime = "${max(4, abstractText.split(' ').size / 45)} min read",
                metaStat = listOfNotNull("arXiv:$paperId", "▲ $upvotes", if (!p?.githubRepo.isNullOrBlank()) "Code linked" else null).joinToString(" · "),
                summary = abstractText.take(280),
                whyItMatters = if (authorLine.isNotBlank()) "Authors: $authorLine" else "",
                url = "https://huggingface.co/papers/$paperId",
                poster = "https://cdn-thumbnails.huggingface.co/social-thumbnails/papers/$paperId.png",
                tags = listOfNotNull("Research", "arXiv", if (!p?.githubRepo.isNullOrBlank()) "Open Code" else null),
                reason = "",
                tier = 1,
                firstDetectedAt = pubMs,
                lastUpdatedAt = pubMs,
            )
        }
    }

    private suspend fun fetchDevToStories(page: Int = 1): List<Story> {
        val nowMs = System.currentTimeMillis()
        return devToApi.getAiArticles(perPage = 20, page = page)
            .filter { it.title.isNotBlank() && FeedQualityFilter.isQualityDevToArticle(it.title, it.reactions) }
            .map { art ->
                val rawTs = art.publishedAt.orEmpty()
                val pubMs = StoryDeduplicator.parseStoryDateMs(rawTs, nowMs)
                val author = art.user?.name?.takeIf(String::isNotBlank) ?: art.user?.username ?: "DEV Community"
                val tagList = art.tagList.take(3).map { it.replaceFirstChar(Char::uppercase) }
                Story(
                    id = "dev-${art.id}",
                    title = art.title,
                    source = "news",
                    publisher = "$author · DEV.to",
                    date = rawTs.take(10),
                    hotScore = min(93, 70 + min(22, art.reactions / 4)),
                    breaking = false,
                    readTime = "${max(2, art.readingTimeMinutes)} min read",
                    metaStat = "♥ ${numFmt.format(art.reactions)} reactions · ${art.readingTimeMinutes}m read",
                    summary = art.description?.trim().orEmpty(),
                    whyItMatters = "",
                    url = art.url,
                    poster = art.coverImage?.takeIf { it.startsWith("https://") } ?: "",
                    tags = (listOf("DEV.to") + tagList).distinct().take(4),
                    reason = "",
                    tier = 2,
                    firstDetectedAt = pubMs,
                    lastUpdatedAt = pubMs,
                )
            }
    }

    private suspend fun fetchHnStories(page: Int = 1): List<Story> {
        val nowMs = System.currentTimeMillis()
        return hnApi.searchAiStories(hitsPerPage = 25, page = (page - 1).coerceAtLeast(0)).hits
            .filter { hit ->
                !hit.title.isNullOrBlank() &&
                    FeedQualityFilter.isQualityHnStory(hit.points ?: 0, hit.numComments ?: 0)
            }
            .map { hit ->
                val rawTs = hit.createdAt.orEmpty()
                val pubMs = StoryDeduplicator.parseStoryDateMs(rawTs, nowMs)
                val pts = hit.points ?: 0
                val comments = hit.numComments ?: 0
                val externalHost = hit.url?.takeIf { it.startsWith("https://") }
                    ?.let { runCatching { android.net.Uri.parse(it).host?.removePrefix("www.") }.getOrNull() }
                Story(
                    id = "hn-${hit.objectID}",
                    title = hit.title.orEmpty(),
                    source = "news",
                    publisher = listOfNotNull("Hacker News", externalHost).joinToString(" · "),
                    date = rawTs.take(10),
                    hotScore = min(97, 71 + min(25, pts / 10)),
                    breaking = pts > 300,
                    readTime = "3 min read",
                    metaStat = "▲ $pts points · $comments comments",
                    summary = buildString {
                        if (externalHost != null) append("Linked source: $externalHost. ")
                        append("$pts points and $comments comments on Hacker News")
                        hit.author?.takeIf(String::isNotBlank)?.let { append(" (posted by $it)") }
                        append(".")
                    },
                    whyItMatters = "",
                    url = hit.url?.takeIf { it.startsWith("https://") } ?: "https://news.ycombinator.com/item?id=${hit.objectID}",
                    tags = listOfNotNull("Hacker News", externalHost),
                    reason = "",
                    tier = 2,
                    firstDetectedAt = pubMs,
                    lastUpdatedAt = pubMs,
                )
            }
    }

    private suspend fun fetchRedditStories(after: String? = null): List<Story> {
        val resp = redditApi.getLocalLlamaHot(limit = 20, after = after)
        redditAfterCursor = resp.data?.after
        return resp.data?.children
            ?.mapNotNull { it.data }
            ?.filter { p ->
                !p.stickied &&
                    !p.title.isNullOrBlank() &&
                    FeedQualityFilter.isQualityRedditPost(p.title, p.flair, p.ups, p.numComments)
            }
            ?.map { p ->
                val pubMs = (p.createdUtc * 1000.0).toLong()
                val preview = p.preview?.images?.firstOrNull()?.source?.url?.replace("&amp;", "&")
                val img = preview?.takeIf { it.startsWith("https://") } ?: p.thumbnail?.takeIf { it.startsWith("https://") } ?: ""
                val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }.format(Date(pubMs))
                val self = p.selftext?.trim()?.replace(Regex("""\s+"""), " ").orEmpty()
                val flair = p.flair?.takeIf(String::isNotBlank)
                Story(
                    id = "rd-${p.id}",
                    title = p.title.orEmpty(),
                    source = "news",
                    publisher = "r/LocalLLaMA · ▲ ${p.ups}",
                    date = date,
                    hotScore = min(96, 72 + min(23, p.ups / 25)),
                    breaking = p.ups > 450,
                    readTime = "${max(2, self.split(' ').size / 120)} min read",
                    metaStat = listOfNotNull(flair, "▲ ${p.ups}", "${p.numComments} replies").joinToString(" · "),
                    summary = if (self.isNotBlank()) self.take(260) else "${p.numComments} community replies in r/LocalLLaMA" + (p.author?.let { " by u/$it" } ?: "") + ".",
                    whyItMatters = "",
                    url = "https://www.reddit.com${p.permalink ?: ""}",
                    poster = img,
                    tags = listOfNotNull("LocalLLaMA", flair).take(3),
                    reason = "",
                    tier = 2,
                    firstDetectedAt = pubMs,
                    lastUpdatedAt = pubMs,
                )
            } ?: emptyList()
    }

    private suspend fun maybeCreateAlert(
        story: Story,
        nowMs: Long,
        emitOsNotification: Boolean,
    ): Boolean {
        val prefs = prefsStore.preferences.first().notifPrefs
        val cat = when {
            story.breaking || story.status == "BREAKING" -> "breaking"
            story.source == "launch" || story.source == "huggingface" -> "launch"
            story.source == "github" -> "github"
            story.source == "papers" -> "papers"
            else -> "general"
        }
        val allowedByPref = when {
            story.status == "UPDATED" -> prefs.updates
            cat == "breaking" -> prefs.breaking
            cat == "launch" -> prefs.models
            cat == "github" -> prefs.developer
            cat == "papers" -> prefs.research
            else -> true
        }
        if (!allowedByPref) return false

        // Quiet hours (23:00–07:00) unless critical breaking
        if (prefs.quietHoursEnabled && !story.breaking) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (hour >= 23 || hour < 7) return false
        }

        // Daily limit
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        if (!story.breaking && notificationDao.countSince(startOfDay) >= prefs.dailyLimit) return false

        // Duplicate story suppression (6h window) & expiry purge
        notificationDao.deleteExpired(nowMs)
        val latest = notificationDao.latestForStory(story.id)
        if (latest != null && nowMs - latest.createdAt < 6 * 3600_000L && !story.breaking) return false

        val priority = if (story.breaking) "CRITICAL" else if (story.hotScore >= 90) "HIGH" else "NORMAL"
        val storyType = when (story.source) {
            "papers" -> "paper"
            "github" -> "repository"
            "huggingface" -> "model"
            else -> "article"
        }
        val stableNotifId = "ntf-${story.id}-${nowMs / (6 * 3600_000L)}"
        if (notificationDao.existsById(stableNotifId)) return false

        val alert = NotificationAlert(
            id = stableNotifId,
            storyId = story.id,
            title = story.title,
            body = story.summary.ifBlank { story.publisher }.take(220),
            category = cat,
            priority = priority,
            createdAt = nowMs,
            isRead = false,
            source = story.publisher.substringBefore('·').trim().ifBlank { "NOIR SIGNAL" },
            storyType = storyType,
            publishedAt = story.date,
            deepLink = com.aioutofbox.radar.platform.notification.NotificationPayloadParser.buildCanonicalDeepLink(story.id),
            imageUrl = story.poster,
            expiresAt = nowMs + com.aioutofbox.radar.platform.notification.NotificationPayloadParser.DEFAULT_TTL_MS,
        )
        notificationDao.upsert(alert.toEntity())
        if (emitOsNotification && (story.breaking || story.hotScore >= 88)) {
            notificationManager.postStoryAlert(alert, prefs)
        }
        return true
    }

    suspend fun markRead(storyId: String) = withContext(Dispatchers.IO) {
        storyDao.markRead(storyId)
        notificationDao.markReadForStory(storyId)
        notificationManager.cancelNotification(storyId)
    }

    suspend fun markAlertRead(alert: NotificationAlert) = withContext(Dispatchers.IO) {
        notificationDao.markReadById(alert.id)
        notificationManager.cancelNotification(alert.storyId)
    }

    suspend fun deleteAlert(alert: NotificationAlert) = withContext(Dispatchers.IO) {
        notificationDao.deleteById(alert.id)
        notificationManager.cancelNotification(alert.storyId)
    }

    /**
     * Dispatches a local diagnostic test notification pointing to a real cached story
     * so users can verify status-bar emblem, expanded large icon, action buttons,
     * and exact-story deep-link routing on physical hardware. Does NOT simulate FCM push.
     */
    suspend fun sendDiagnosticTestNotification(): com.aioutofbox.radar.platform.notification.NotificationDeliveryResult =
        withContext(Dispatchers.IO) {
            ensureSeeded()
            val candidates = storyDao.getActivePage(25, 0).map { it.toDomain(json) }
            val sample = candidates.firstOrNull { it.poster.startsWith("https://") }
                ?: candidates.firstOrNull()
                ?: return@withContext com.aioutofbox.radar.platform.notification.NotificationDeliveryResult(
                    posted = false,
                    status = "NO_STORY",
                    detail = "No cached story available to attach to the test notification.",
                )
            val now = System.currentTimeMillis()
            val alert = NotificationAlert(
                id = "ntf-test-$now",
                storyId = sample.id,
                title = sample.title,
                body = sample.summary.ifBlank { "Tap to verify exact-story deep-link navigation." }.take(220),
                category = "breaking",
                priority = "CRITICAL",
                createdAt = now,
                isRead = false,
                source = sample.publisher.substringBefore('·').trim().ifBlank { "NOIR SIGNAL" },
                storyType = when (sample.source) {
                    "papers" -> "paper"
                    "github" -> "repository"
                    "huggingface" -> "model"
                    else -> "article"
                },
                publishedAt = sample.date,
                deepLink = com.aioutofbox.radar.platform.notification.NotificationPayloadParser.buildCanonicalDeepLink(sample.id),
                imageUrl = sample.poster,
                expiresAt = now + 3_600_000L,
            )
            val prefs = prefsStore.preferences.first().notifPrefs
            val result = notificationManager.postStoryAlert(alert, prefs, isDiagnosticTest = true)
            if (result.posted) {
                notificationDao.upsert(alert.toEntity())
            }
            result
        }

    suspend fun dismissStory(storyId: String) = withContext(Dispatchers.IO) {
        storyDao.dismissStory(storyId)
    }

    suspend fun toggleSave(story: Story, collection: String = "All") = withContext(Dispatchers.IO) {
        val next = !story.isSaved
        storyDao.updateSaved(story.id, next, if (next) collection else "All", if (next) System.currentTimeMillis() else 0L)
    }

    suspend fun updateSavedNote(storyId: String, note: String) = withContext(Dispatchers.IO) {
        storyDao.updateSavedNote(storyId, note)
    }

    suspend fun toggleTopic(topic: Topic) = withContext(Dispatchers.IO) {
        topicDao.setFollowed(topic.id, !topic.isFollowed)
    }

    suspend fun markAllAlertsRead() = withContext(Dispatchers.IO) {
        notificationDao.markAllRead()
    }

    suspend fun clearAlerts() = withContext(Dispatchers.IO) {
        notificationDao.clearAll()
    }

    suspend fun addPipelineItem(title: String, format: String, stage: String = "Scripting") = withContext(Dispatchers.IO) {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        pipelineDao.upsert(
            PipelineItem("p-${UUID.randomUUID().toString().take(6)}", title, format, stage, date).toEntity(),
        )
    }

    suspend fun updatePipelineStage(id: String, stage: String) = withContext(Dispatchers.IO) {
        pipelineDao.updateStage(id, stage)
    }

    suspend fun deletePipelineItem(id: String) = withContext(Dispatchers.IO) {
        pipelineDao.deleteById(id)
    }

    suspend fun getCacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        folderSize(context.cacheDir) + (context.getDatabasePath("noir_signal.db").length())
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        storyDao.clearNonSavedCache()
        enrichedDao.clearAll()
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    private fun folderSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun defaultSourceHealth(): List<SourceHealth> = listOf(
        SourceHealth("github", "GitHub"),
        SourceHealth("huggingface", "Hugging Face"),
        SourceHealth("papers", "HF Papers"),
        SourceHealth("dev", "DEV.to"),
        SourceHealth("hn", "Hacker News"),
        SourceHealth("reddit", "Reddit AI"),
        SourceHealth("rss_primary", "Primary AI Labs (RSS)"),
        SourceHealth("ai_highlights", "AI Highlights & Google News"),
    )
}
