package com.aioutofbox.radar.data.mapper

import com.aioutofbox.radar.data.local.AuditEntryEntity
import com.aioutofbox.radar.data.local.EnrichedIntelEntity
import com.aioutofbox.radar.data.local.NotificationAlertEntity
import com.aioutofbox.radar.data.local.PipelineItemEntity
import com.aioutofbox.radar.data.local.SourceHealthEntity
import com.aioutofbox.radar.data.local.StoryEntity
import com.aioutofbox.radar.data.local.TopicEntity
import com.aioutofbox.radar.domain.model.AuditEntry
import com.aioutofbox.radar.domain.model.EnrichedIntel
import com.aioutofbox.radar.domain.model.EnrichedSpec
import com.aioutofbox.radar.domain.model.NotificationAlert
import com.aioutofbox.radar.domain.model.PipelineItem
import com.aioutofbox.radar.domain.model.SourceHealth
import com.aioutofbox.radar.domain.model.SourceRef
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.domain.model.StoryUpdate
import com.aioutofbox.radar.domain.model.Topic
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object EntityMappers {

    fun StoryEntity.toDomain(json: Json): Story = Story(
        id = id,
        title = title,
        source = source,
        publisher = publisher,
        date = date,
        hotScore = hotScore,
        breaking = breaking,
        readTime = readTime,
        metaStat = metaStat,
        summary = summary,
        whyItMatters = whyItMatters,
        url = url,
        poster = poster,
        tags = runCatching { json.decodeFromString<List<String>>(tagsJson) }.getOrDefault(emptyList()),
        reason = reason,
        shortHook = shortHook,
        longAngle = longAngle,
        canonicalUrl = canonicalUrl,
        normalizedTitle = normalizedTitle,
        fingerprint = fingerprint,
        entities = runCatching { json.decodeFromString<List<String>>(entitiesJson) }.getOrDefault(emptyList()),
        clusterId = clusterId,
        reporterId = reporterId,
        tier = tier,
        sourceRefs = runCatching { json.decodeFromString<List<SourceRef>>(sourceRefsJson) }.getOrDefault(emptyList()),
        firstDetectedAt = firstDetectedAt,
        lastUpdatedAt = lastUpdatedAt,
        noveltyScore = noveltyScore,
        feedScore = feedScore,
        verificationStatus = verificationStatus,
        status = status,
        isRead = isRead,
        isSaved = isSaved,
        savedCollection = savedCollection,
        savedNote = savedNote,
        savedAt = savedAt,
        isDismissed = isDismissed,
        updateHistory = runCatching { json.decodeFromString<List<StoryUpdate>>(updateHistoryJson) }.getOrDefault(emptyList()),
    )

    fun Story.toEntity(json: Json): StoryEntity = StoryEntity(
        id = id,
        title = title,
        source = source,
        publisher = publisher,
        date = date,
        hotScore = hotScore,
        breaking = breaking,
        readTime = readTime,
        metaStat = metaStat,
        summary = summary,
        whyItMatters = whyItMatters,
        url = url,
        poster = poster,
        tagsJson = json.encodeToString(tags),
        reason = reason,
        shortHook = shortHook,
        longAngle = longAngle,
        canonicalUrl = canonicalUrl,
        normalizedTitle = normalizedTitle,
        fingerprint = fingerprint,
        entitiesJson = json.encodeToString(entities),
        clusterId = clusterId,
        reporterId = reporterId,
        tier = tier,
        sourceRefsJson = json.encodeToString(sourceRefs),
        firstDetectedAt = firstDetectedAt,
        lastUpdatedAt = lastUpdatedAt,
        noveltyScore = noveltyScore,
        feedScore = feedScore,
        verificationStatus = verificationStatus,
        status = status,
        isRead = isRead,
        isSaved = isSaved,
        savedCollection = savedCollection,
        savedNote = savedNote,
        savedAt = savedAt,
        isDismissed = isDismissed,
        updateHistoryJson = json.encodeToString(updateHistory),
    )

    fun EnrichedIntelEntity.toDomain(json: Json): EnrichedIntel = EnrichedIntel(
        storyId = storyId,
        status = status,
        subjectType = subjectType,
        sourceName = sourceName,
        intro = intro,
        highlights = runCatching { json.decodeFromString<List<String>>(highlightsJson) }.getOrDefault(emptyList()),
        whyItMatters = whyItMatters,
        latestDev = latestDev,
        practical = practical,
        specs = runCatching { json.decodeFromString<List<EnrichedSpec>>(specsJson) }.getOrDefault(emptyList()),
        evidenceUrl = evidenceUrl,
        fetchedAt = fetchedAt,
        fetchedEpochMs = fetchedEpochMs,
    )

    fun EnrichedIntel.toEntity(json: Json): EnrichedIntelEntity = EnrichedIntelEntity(
        storyId = storyId,
        status = status,
        subjectType = subjectType,
        sourceName = sourceName,
        intro = intro,
        highlightsJson = json.encodeToString(highlights),
        whyItMatters = whyItMatters,
        latestDev = latestDev,
        practical = practical,
        specsJson = json.encodeToString(specs),
        evidenceUrl = evidenceUrl,
        fetchedAt = fetchedAt,
        fetchedEpochMs = fetchedEpochMs,
    )

    fun TopicEntity.toDomain() = Topic(id, name, description, isFollowed)
    fun Topic.toEntity() = TopicEntity(id, name, description, isFollowed)

    fun NotificationAlertEntity.toDomain() = NotificationAlert(
        id = id,
        storyId = storyId,
        title = title,
        body = body,
        category = category,
        priority = priority,
        createdAt = createdAt,
        isRead = isRead,
        source = source,
        storyType = storyType,
        publishedAt = publishedAt,
        deepLink = deepLink,
        imageUrl = imageUrl,
        expiresAt = expiresAt,
    )

    fun NotificationAlert.toEntity() = NotificationAlertEntity(
        id = id,
        storyId = storyId,
        title = title,
        body = body,
        category = category,
        priority = priority,
        createdAt = createdAt,
        isRead = isRead,
        source = source,
        storyType = storyType,
        publishedAt = publishedAt,
        deepLink = deepLink,
        imageUrl = imageUrl,
        expiresAt = expiresAt,
    )

    fun SourceHealthEntity.toDomain() = SourceHealth(key, name, status, httpCode, lastSuccessIso, itemCount, error)
    fun SourceHealth.toEntity() = SourceHealthEntity(key, name, status, httpCode, lastSuccessIso, itemCount, error)

    fun PipelineItemEntity.toDomain() = PipelineItem(id, title, format, stage, created)
    fun PipelineItem.toEntity() = PipelineItemEntity(id, title, format, stage, created)

    fun AuditEntryEntity.toDomain() = AuditEntry(timestamp, outcome, headline, reporterId, detail)
}
