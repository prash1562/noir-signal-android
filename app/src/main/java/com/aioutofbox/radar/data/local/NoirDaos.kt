package com.aioutofbox.radar.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface StoryDao {
    @Query("SELECT * FROM stories WHERE isDismissed = 0 ORDER BY lastUpdatedAt DESC")
    fun observeActiveStories(): Flow<List<StoryEntity>>

    @Query("SELECT * FROM stories ORDER BY lastUpdatedAt DESC")
    suspend fun getAllStoriesOnce(): List<StoryEntity>

    @Query("SELECT * FROM stories WHERE isSaved = 1 ORDER BY savedAt DESC")
    fun observeSavedStories(): Flow<List<StoryEntity>>

    @Query("SELECT * FROM stories WHERE id = :id LIMIT 1")
    fun observeStoryById(id: String): Flow<StoryEntity?>

    @Query("SELECT * FROM stories WHERE id = :id LIMIT 1")
    suspend fun getStoryById(id: String): StoryEntity?

    @Query("SELECT * FROM stories WHERE title LIKE '%' || :query || '%' OR summary LIKE '%' || :query || '%' OR publisher LIKE '%' || :query || '%' OR tagsJson LIKE '%' || :query || '%' ORDER BY feedScore DESC LIMIT 40")
    suspend fun searchStories(query: String): List<StoryEntity>

    @Query("SELECT COUNT(*) FROM stories WHERE isDismissed = 0")
    fun observeActiveCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM stories WHERE isDismissed = 0")
    suspend fun countActiveStories(): Int

    @Query("SELECT * FROM stories WHERE isDismissed = 0 ORDER BY feedScore DESC, lastUpdatedAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getActivePage(limit: Int, offset: Int): List<StoryEntity>

    @Query("SELECT COUNT(*) FROM stories")
    suspend fun countStories(): Int

    @Upsert
    suspend fun upsertStories(stories: List<StoryEntity>)

    @Upsert
    suspend fun upsertStory(story: StoryEntity)

    @Query("UPDATE stories SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE stories SET isDismissed = 1 WHERE id = :id")
    suspend fun dismissStory(id: String)

    @Query("UPDATE stories SET isSaved = :saved, savedCollection = :collection, savedAt = :savedAt WHERE id = :id")
    suspend fun updateSaved(id: String, saved: Boolean, collection: String, savedAt: Long)

    @Query("UPDATE stories SET savedNote = :note WHERE id = :id")
    suspend fun updateSavedNote(id: String, note: String)

    @Query("DELETE FROM stories WHERE isSaved = 0 AND id NOT IN (SELECT id FROM stories WHERE isSaved = 0 ORDER BY lastUpdatedAt DESC LIMIT :keepCount)")
    suspend fun evictOldStories(keepCount: Int = 240)

    @Query("DELETE FROM stories WHERE isSaved = 0 AND id IN (:ids)")
    suspend fun deleteUnsavedByIds(ids: List<String>)

    @Query("DELETE FROM stories WHERE isSaved = 0")
    suspend fun clearNonSavedCache()
}

@Dao
interface EnrichedIntelDao {
    @Query("SELECT * FROM enriched_intel WHERE storyId = :storyId LIMIT 1")
    suspend fun getByStoryId(storyId: String): EnrichedIntelEntity?

    @Upsert
    suspend fun upsert(entity: EnrichedIntelEntity)

    @Query("DELETE FROM enriched_intel WHERE fetchedEpochMs < :cutoffMs")
    suspend fun evictOlderThan(cutoffMs: Long)

    @Query("DELETE FROM enriched_intel")
    suspend fun clearAll()
}

@Dao
interface TopicDao {
    @Query("SELECT * FROM topics ORDER BY isFollowed DESC, name ASC")
    fun observeTopics(): Flow<List<TopicEntity>>

    @Query("SELECT COUNT(*) FROM topics")
    suspend fun countTopics(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(topics: List<TopicEntity>)

    @Query("UPDATE topics SET isFollowed = :followed WHERE id = :id")
    suspend fun setFollowed(id: String, followed: Boolean)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC LIMIT 60")
    fun observeAlerts(): Flow<List<NotificationAlertEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("SELECT * FROM notifications WHERE storyId = :storyId ORDER BY createdAt DESC LIMIT 1")
    suspend fun latestForStory(storyId: String): NotificationAlertEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM notifications WHERE id = :id)")
    suspend fun existsById(id: String): Boolean

    @Query("SELECT COUNT(*) FROM notifications WHERE createdAt >= :startOfDayMs")
    suspend fun countSince(startOfDayMs: Long): Int

    @Upsert
    suspend fun upsert(alert: NotificationAlertEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE storyId = :storyId")
    suspend fun markReadForStory(storyId: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markReadById(id: String)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM notifications WHERE expiresAt > 0 AND expiresAt < :nowMs")
    suspend fun deleteExpired(nowMs: Long)

    @Query("DELETE FROM notifications")
    suspend fun clearAll()
}

@Dao
interface SourceHealthDao {
    @Query("SELECT * FROM source_health ORDER BY name ASC")
    fun observeAll(): Flow<List<SourceHealthEntity>>

    @Upsert
    suspend fun upsertAll(items: List<SourceHealthEntity>)
}

@Dao
interface PipelineDao {
    @Query("SELECT * FROM pipeline_items ORDER BY created DESC")
    fun observeAll(): Flow<List<PipelineItemEntity>>

    @Query("SELECT COUNT(*) FROM pipeline_items")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(item: PipelineItemEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<PipelineItemEntity>)

    @Query("UPDATE pipeline_items SET stage = :stage WHERE id = :id")
    suspend fun updateStage(id: String, stage: String)

    @Query("DELETE FROM pipeline_items WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface FollowedModelDao {
    @Query("SELECT modelId FROM followed_models")
    fun observeIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun follow(entity: FollowedModelEntity)

    @Query("DELETE FROM followed_models WHERE modelId = :modelId")
    suspend fun unfollow(modelId: String)
}

@Dao
interface AuditDao {
    @Query("SELECT * FROM audit_log ORDER BY id DESC LIMIT 40")
    fun observeRecent(): Flow<List<AuditEntryEntity>>

    @Insert
    suspend fun insert(entry: AuditEntryEntity)

    @Insert
    suspend fun insertAll(entries: List<AuditEntryEntity>)

    @Query("DELETE FROM audit_log WHERE id NOT IN (SELECT id FROM audit_log ORDER BY id DESC LIMIT 40)")
    suspend fun trim()
}
