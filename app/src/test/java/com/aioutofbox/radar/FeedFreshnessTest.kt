package com.aioutofbox.radar

import com.aioutofbox.radar.domain.engine.StoryDeduplicator
import com.aioutofbox.radar.domain.model.Story
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FeedFreshnessTest {

    @Test
    fun freshFeedScorePrefersRecentNewsOverStaleHighHotStory() {
        val now = System.currentTimeMillis()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = fmt.format(Date(now))
        val tenDaysAgo = fmt.format(Date(now - 10L * 24 * 3600 * 1000))

        val fresh = Story(
            id = "new-1",
            title = "Fresh Today Launch",
            source = "news",
            publisher = "Hacker News",
            date = today,
            hotScore = 82,
            firstDetectedAt = now - 3600_000L,
            tier = 2,
        )
        val stale = Story(
            id = "old-1",
            title = "Ten Day Old High Score Repo",
            source = "github",
            publisher = "GitHub",
            date = tenDaysAgo,
            hotScore = 96,
            firstDetectedAt = now - 10L * 24 * 3600 * 1000,
            tier = 1,
        )
        assertTrue(
            StoryDeduplicator.computeFreshFeedScore(fresh, now) >
                StoryDeduplicator.computeFreshFeedScore(stale, now),
        )
    }

    @Test
    fun diversifyFeedOrderPreventsLongSameSourceRuns() {
        val input = listOf(
            Story("1", "HN 1", "news", "HN", "2026-12-25"),
            Story("2", "HN 2", "news", "HN", "2026-12-25"),
            Story("3", "HN 3", "news", "HN", "2026-12-25"),
            Story("4", "HN 4", "news", "HN", "2026-12-25"),
            Story("5", "GH 1", "github", "GitHub", "2026-12-25"),
            Story("6", "HF 1", "huggingface", "HF", "2026-12-25"),
        )
        val out = StoryDeduplicator.diversifyFeedOrder(input, maxRun = 2)
        assertEquals(6, out.size)
        var maxObserved = 0
        var cur = 0
        var prev = ""
        for (s in out) {
            if (s.source == prev) cur++ else { prev = s.source; cur = 1 }
            if (cur > maxObserved) maxObserved = cur
        }
        assertTrue("Expected max consecutive same-source run <= 2, got $maxObserved", maxObserved <= 2)
    }

    @Test
    fun effectivePublishedMsPrefersExactRecentHourOverOlderBreakingStory() {
        val now = StoryDeduplicator.parseStoryDateMs("2026-12-27T18:00:00Z", 0L)
        val newestLaunch = Story(
            id = "hf-new",
            title = "Brand New Open Model",
            source = "huggingface",
            publisher = "Hugging Face",
            date = "2026-12-27",
            hotScore = 79,
            breaking = false,
            firstDetectedAt = StoryDeduplicator.parseStoryDateMs("2026-12-27T17:15:00Z", 0L),
            tier = 1,
        )
        val morningArticle = Story(
            id = "rss-morning",
            title = "Morning AI Article",
            source = "news",
            publisher = "TechCrunch AI",
            date = "2026-12-27",
            hotScore = 88,
            breaking = false,
            firstDetectedAt = StoryDeduplicator.parseStoryDateMs("2026-12-27T07:00:00Z", 0L),
            tier = 2,
        )
        val oldBreaking = Story(
            id = "old-brk",
            title = "Three Day Old Breaking Item",
            source = "launch",
            publisher = "OpenAI Blog",
            date = "2026-12-24",
            hotScore = 99,
            breaking = true,
            firstDetectedAt = StoryDeduplicator.parseStoryDateMs("2026-12-24T12:00:00Z", 0L),
            tier = 1,
        )
        assertTrue(
            StoryDeduplicator.effectivePublishedMs(newestLaunch, now) >
                StoryDeduplicator.effectivePublishedMs(morningArticle, now),
        )
        assertTrue(
            StoryDeduplicator.effectivePublishedMs(morningArticle, now) >
                StoryDeduplicator.effectivePublishedMs(oldBreaking, now),
        )
        assertTrue(
            StoryDeduplicator.computeFreshFeedScore(newestLaunch, now) >
                StoryDeduplicator.computeFreshFeedScore(oldBreaking, now),
        )
    }

    @Test
    fun formatWireRelativeTimeFormatsAllAgesCleanly() {
        val now = StoryDeduplicator.parseStoryDateMs("2026-12-31T18:00:00Z", 0L)
        val justNow = Story("t1", "Now", "news", "Pub", "2026-12-31", firstDetectedAt = now - 30_000L)
        val ahead = Story("t2", "Clock Skew", "news", "Pub", "2027-01-01", firstDetectedAt = now + 3_600_000L)
        val minsAgo = Story("t3", "14m", "news", "Pub", "2026-12-31", firstDetectedAt = now - 14L * 60_000L)
        val hoursAgo = Story("t4", "5h", "news", "Pub", "2026-12-31", firstDetectedAt = now - 5L * 3_600_000L)
        val daysAgo = Story("t5", "3d", "news", "Pub", "2026-12-28", firstDetectedAt = now - 3L * 86_400_000L)
        val older = Story("t6", "Old", "news", "Pub", "2026-12-20", firstDetectedAt = now - 11L * 86_400_000L)

        assertEquals("NOW", StoryDeduplicator.formatWireRelativeTime(justNow, now))
        assertEquals("NOW", StoryDeduplicator.formatWireRelativeTime(ahead, now))
        assertEquals("14m", StoryDeduplicator.formatWireRelativeTime(minsAgo, now))
        assertEquals("5h", StoryDeduplicator.formatWireRelativeTime(hoursAgo, now))
        assertEquals("3d", StoryDeduplicator.formatWireRelativeTime(daysAgo, now))
        assertEquals("Dec 20", StoryDeduplicator.formatWireRelativeTime(older, now))
    }
}
