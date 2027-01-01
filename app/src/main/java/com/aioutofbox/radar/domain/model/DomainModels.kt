package com.aioutofbox.radar.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class SourceRef(
    val source: String,
    val url: String,
    val detectedAt: String,
)

@Serializable
data class StoryUpdate(
    val atIso: String,
    val note: String,
)

@Serializable
data class Story(
    val id: String,
    val title: String,
    val source: String, // launch, huggingface, github, papers, news
    val publisher: String,
    val date: String,
    val hotScore: Int = 75,
    val breaking: Boolean = false,
    val readTime: String = "3 min read",
    val metaStat: String = "",
    val summary: String = "",
    val whyItMatters: String = "",
    val url: String = "",
    val poster: String = "",
    val tags: List<String> = emptyList(),
    val reason: String = "",
    val shortHook: String = "",
    val longAngle: String = "",
    val canonicalUrl: String = "",
    val normalizedTitle: String = "",
    val fingerprint: String = "",
    val entities: List<String> = emptyList(),
    val clusterId: String = id,
    val reporterId: String = "F",
    val tier: Int = 2,
    val sourceRefs: List<SourceRef> = emptyList(),
    val firstDetectedAt: Long = 0L,
    val lastUpdatedAt: Long = 0L,
    val noveltyScore: Int = 96,
    val feedScore: Int = 75,
    val verificationStatus: String = "Single-Source Report",
    val status: String = "NEW", // NEW, BREAKING, UPDATED, ARCHIVED
    val isRead: Boolean = false,
    val isSaved: Boolean = false,
    val savedCollection: String = "All",
    val savedNote: String = "",
    val savedAt: Long = 0L,
    val isDismissed: Boolean = false,
    val updateHistory: List<StoryUpdate> = emptyList(),
)

@Serializable
data class EnrichedSpec(
    val label: String,
    val value: String,
)

@Serializable
data class EnrichedIntel(
    val storyId: String,
    val status: String, // ENRICHED_LIVE, UNAVAILABLE
    val subjectType: String,
    val sourceName: String,
    val intro: String,
    val highlights: List<String>,
    val whyItMatters: String,
    val latestDev: String,
    val practical: String,
    val specs: List<EnrichedSpec>,
    val evidenceUrl: String,
    val fetchedAt: String,
    val fetchedEpochMs: Long = System.currentTimeMillis(),
)

@Serializable
data class Topic(
    val id: String,
    val name: String,
    val description: String,
    val isFollowed: Boolean = false,
)

@Serializable
data class ReporterAgent(
    val id: String,
    val name: String,
    val scope: String,
    val schedule: String,
    val status: String = "ACTIVE",
    val discovered: Int = 0,
)

@Serializable
data class NotificationAlert(
    val id: String,
    val storyId: String,
    val title: String,
    val body: String,
    val category: String, // breaking, launch, github, papers, briefing, system, general
    val priority: String = "NORMAL", // CRITICAL, HIGH, NORMAL
    val createdAt: Long,
    val isRead: Boolean = false,
    val source: String = "NOIR SIGNAL",
    val storyType: String = "article", // article, model, paper, repository, briefing, system
    val publishedAt: String = "",
    val deepLink: String = "",
    val imageUrl: String = "",
    val expiresAt: Long = 0L,
)

@Serializable
data class SourceHealth(
    val key: String,
    val name: String,
    val status: String = "CACHED", // LIVE, CACHED, DEGRADED
    val httpCode: String = "-",
    val lastSuccessIso: String = "Never",
    val itemCount: Int = 0,
    val error: String = "",
)

@Serializable
data class PipelineItem(
    val id: String,
    val title: String,
    val format: String,
    val stage: String, // Backlog, Scripting, Production, Published
    val created: String,
)

@Serializable
data class AuditEntry(
    val timestamp: String,
    val outcome: String, // NEW, UPDATED, DUPLICATE
    val headline: String,
    val reporterId: String,
    val detail: String,
)
