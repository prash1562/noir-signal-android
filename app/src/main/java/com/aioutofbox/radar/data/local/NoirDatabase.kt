package com.aioutofbox.radar.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        StoryEntity::class,
        EnrichedIntelEntity::class,
        TopicEntity::class,
        NotificationAlertEntity::class,
        SourceHealthEntity::class,
        PipelineItemEntity::class,
        FollowedModelEntity::class,
        AuditEntryEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class NoirDatabase : RoomDatabase() {
    abstract fun storyDao(): StoryDao
    abstract fun enrichedIntelDao(): EnrichedIntelDao
    abstract fun topicDao(): TopicDao
    abstract fun notificationDao(): NotificationDao
    abstract fun sourceHealthDao(): SourceHealthDao
    abstract fun pipelineDao(): PipelineDao
    abstract fun followedModelDao(): FollowedModelDao
    abstract fun auditDao(): AuditDao

    companion object {
        const val DB_NAME = "noir_signal.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notifications ADD COLUMN source TEXT NOT NULL DEFAULT 'NOIR SIGNAL'")
                db.execSQL("ALTER TABLE notifications ADD COLUMN storyType TEXT NOT NULL DEFAULT 'article'")
                db.execSQL("ALTER TABLE notifications ADD COLUMN publishedAt TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE notifications ADD COLUMN deepLink TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE notifications ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE notifications ADD COLUMN expiresAt INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
