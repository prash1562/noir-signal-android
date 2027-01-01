package com.aioutofbox.radar

import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aioutofbox.radar.data.local.NoirDatabase
import com.aioutofbox.radar.data.local.NotificationAlertEntity
import com.aioutofbox.radar.data.mapper.EntityMappers.toEntity
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.presentation.navigation.NoirRoutes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoirPlatformAndDatabaseTest {

    private lateinit var db: NoirDatabase
    private val json = Json { ignoreUnknownKeys = true }

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NoirDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `deep link parser resolves story ids and section routes safely`() {
        assertEquals("seed-gpt63", NoirRoutes.parseDeepLinkStoryId(Uri.parse("noirsignal://story/seed-gpt63")))
        assertEquals("hf-Qwen/Qwen4", NoirRoutes.parseDeepLinkStoryId(Uri.parse("noirsignal://story/hf-Qwen%2FQwen4")))
        assertEquals("seed-ergo", NoirRoutes.parseDeepLinkStoryId(Uri.parse("noirsignal://section/home?story=seed-ergo")))
        assertEquals("rankings", NoirRoutes.parseDeepLinkSection(Uri.parse("noirsignal://section/rankings")))
        assertNull(NoirRoutes.parseDeepLinkStoryId(Uri.parse("https://malicious.example.com/foo")))
    }

    @Test
    fun `room preserves saved stories and notes when clearing non-saved cache`() = runTest {
        val unsaved = Story(id = "u-1", title = "Transient Repo", source = "github", publisher = "GitHub", date = "2026-12-16", lastUpdatedAt = 100L)
        val saved = Story(id = "s-1", title = "Qwen4 MoE Guide", source = "launch", publisher = "Qwen", date = "2026-12-16", isSaved = true, savedNote = "Benchmark on 4090", savedAt = 200L, lastUpdatedAt = 200L)

        db.storyDao().upsertStories(listOf(unsaved.toEntity(json), saved.toEntity(json)))
        assertEquals(2, db.storyDao().countStories())

        val hits = db.storyDao().searchStories("Qwen4")
        assertEquals(1, hits.size)
        assertEquals("s-1", hits.first().id)

        db.storyDao().clearNonSavedCache()
        assertEquals(1, db.storyDao().countStories())
        val remaining = db.storyDao().observeSavedStories().first()
        assertEquals("Benchmark on 4090", remaining.first().savedNote)
    }

    @Test
    fun `notification dao tracks unread counts and marks read by storyId`() = runTest {
        val n1 = NotificationAlertEntity("n1", "seed-gpt63", "GPT-6.3", "Breaking", "breaking", "CRITICAL", 1000L, false)
        val n2 = NotificationAlertEntity("n2", "seed-qwen4", "Qwen4", "New", "launch", "HIGH", 2000L, false)
        db.notificationDao().upsert(n1)
        db.notificationDao().upsert(n2)

        assertEquals(2, db.notificationDao().observeUnreadCount().first())
        db.notificationDao().markReadForStory("seed-gpt63")
        assertEquals(1, db.notificationDao().observeUnreadCount().first())
        assertNotNull(db.notificationDao().latestForStory("seed-qwen4"))
        db.notificationDao().markAllRead()
        assertEquals(0, db.notificationDao().observeUnreadCount().first())
        assertTrue(db.notificationDao().observeAlerts().first().all { it.isRead })
    }
}
