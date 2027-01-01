package com.aioutofbox.radar.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "stories",
    indices = [
        Index(value = ["source"]),
        Index(value = ["isSaved"]),
        Index(value = ["lastUpdatedAt"]),
        Index(value = ["canonicalUrl"]),
    ],
)
data class StoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val source: String,
    val publisher: String,
    val date: String,
    val hotScore: Int,
    val breaking: Boolean,
    val readTime: String,
    val metaStat: String,
    val summary: String,
    val whyItMatters: String,
    val url: String,
    val poster: String,
    val tagsJson: String,
    val reason: String,
    val shortHook: String,
    val longAngle: String,
    val canonicalUrl: String,
    val normalizedTitle: String,
    val fingerprint: String,
    val entitiesJson: String,
    val clusterId: String,
    val reporterId: String,
    val tier: Int,
    val sourceRefsJson: String,
    val firstDetectedAt: Long,
    val lastUpdatedAt: Long,
    val noveltyScore: Int,
    val feedScore: Int,
    val verificationStatus: String,
    val status: String,
    val isRead: Boolean,
    val isSaved: Boolean,
    val savedCollection: String,
    val savedNote: String,
    val savedAt: Long,
    val isDismissed: Boolean,
    val updateHistoryJson: String,
)

@Entity(tableName = "enriched_intel")
data class EnrichedIntelEntity(
    @PrimaryKey val storyId: String,
    val status: String,
    val subjectType: String,
    val sourceName: String,
    val intro: String,
    val highlightsJson: String,
    val whyItMatters: String,
    val latestDev: String,
    val practical: String,
    val specsJson: String,
    val evidenceUrl: String,
    val fetchedAt: String,
    val fetchedEpochMs: Long,
)

@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val isFollowed: Boolean,
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["storyId"]), Index(value = ["createdAt"])],
)
data class NotificationAlertEntity(
    @PrimaryKey val id: String,
    val storyId: String,
    val title: String,
    val body: String,
    val category: String,
    val priority: String,
    val createdAt: Long,
    val isRead: Boolean,
    val source: String = "NOIR SIGNAL",
    val storyType: String = "article",
    val publishedAt: String = "",
    val deepLink: String = "",
    val imageUrl: String = "",
    val expiresAt: Long = 0L,
)

@Entity(tableName = "source_health")
data class SourceHealthEntity(
    @PrimaryKey val key: String,
    val name: String,
    val status: String,
    val httpCode: String,
    val lastSuccessIso: String,
    val itemCount: Int,
    val error: String,
)

@Entity(tableName = "pipeline_items")
data class PipelineItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val format: String,
    val stage: String,
    val created: String,
)

@Entity(tableName = "followed_models")
data class FollowedModelEntity(
    @PrimaryKey val modelId: String,
    val followedAt: Long,
)

@Entity(tableName = "audit_log")
data class AuditEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: String,
    val outcome: String,
    val headline: String,
    val reporterId: String,
    val detail: String,
)
