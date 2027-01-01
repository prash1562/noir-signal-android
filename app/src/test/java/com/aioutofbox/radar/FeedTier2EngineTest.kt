package com.aioutofbox.radar

import com.aioutofbox.radar.data.remote.RssFeedEngine
import com.aioutofbox.radar.domain.engine.FeedTier2Engine
import com.aioutofbox.radar.domain.engine.StoryDeduplicator
import com.aioutofbox.radar.domain.model.Story
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedTier2EngineTest {

    @Test
    fun unreadUnseenHighlightsStrictlyBeatSeenAndAlreadyReadStories() {
        val now = StoryDeduplicator.parseStoryDateMs("2026-12-31T12:00:00Z", 0L)
        val alreadyRead = Story(
            id = "read-1",
            title = "Claude 5 Breaking Yesterday",
            source = "launch",
            publisher = "OpenAI Blog",
            date = "2026-12-31",
            hotScore = 99,
            breaking = true,
            isRead = true,
            firstDetectedAt = StoryDeduplicator.parseStoryDateMs("2026-12-31T11:30:00Z", 0L),
            tier = 1,
        )
        val seenYesterday = Story(
            id = "seen-1",
            title = "Seen Repo Earlier",
            source = "github",
            publisher = "GitHub · ★ 4,400",
            date = "2026-12-31",
            hotScore = 92,
            isRead = false,
            firstDetectedAt = StoryDeduplicator.parseStoryDateMs("2026-12-31T11:00:00Z", 0L),
            tier = 1,
        )
        val freshUnread = Story(
            id = "fresh-1",
            title = "Grok 4.8 Artificial Analysis scores revealed before launch",
            source = "news",
            publisher = "TestingCatalog",
            date = "2026-12-31",
            hotScore = 90,
            isRead = false,
            firstDetectedAt = StoryDeduplicator.parseStoryDateMs("2026-12-31T08:00:00Z", 0L),
            tier = 1,
        )

        val feed = FeedTier2Engine.composeTier2Feed(
            stories = listOf(alreadyRead, seenYesterday, freshUnread),
            seenIds = setOf("seen-1"),
            nowMs = now,
        )

        assertEquals("fresh-1", feed[0].id)
        assertEquals("seen-1", feed[1].id)
        assertEquals("read-1", feed[2].id)
    }

    @Test
    fun slotQuotasPreventGithubFromHijackingLeadSlotOrAppearingBackToBack() {
        val now = StoryDeduplicator.parseStoryDateMs("2026-12-31T12:00:00Z", 0L)
        val ghTs = StoryDeduplicator.parseStoryDateMs("2026-12-31T11:30:00Z", 0L)
        val newsTs = StoryDeduplicator.parseStoryDateMs("2026-12-29T18:00:00Z", 0L)
        val stories = listOf(
            Story("gh-1", "org/blood-browser", "github", "GitHub · ★ 4,400", "2026-12-31", hotScore = 96, firstDetectedAt = ghTs + 60_000L, tier = 1),
            Story("gh-2", "org/t3os", "github", "GitHub · ★ 1,800", "2026-12-31", hotScore = 95, firstDetectedAt = ghTs + 50_000L, tier = 1),
            Story("gh-3", "org/alma", "github", "GitHub · ★ 7,800", "2026-12-31", hotScore = 94, firstDetectedAt = ghTs + 40_000L, tier = 1),
            Story("n-1", "Meet Superintelligence 1: A 72.9M Reasoning Model", "news", "MarkTechPost", "2026-12-30", hotScore = 89, firstDetectedAt = newsTs, tier = 1),
            Story("n-2", "Grok 4.8 Artificial Analysis scores revealed before launch", "news", "TestingCatalog", "2026-12-30", hotScore = 90, firstDetectedAt = newsTs, tier = 1),
            Story("n-3", "New open-weight benchmark results", "news", "The Decoder", "2026-12-30", hotScore = 87, firstDetectedAt = newsTs, tier = 1),
            Story("p-1", "Compact reasoning verifier paper", "papers", "HF Daily Papers", "2026-12-30", hotScore = 85, firstDetectedAt = newsTs, tier = 1),
            Story("n-4", "Enterprise agent adoption report", "news", "VentureBeat AI", "2026-12-30", hotScore = 84, firstDetectedAt = newsTs, tier = 2),
            Story("l-1", "Gemini tool-use update", "launch", "Google AI Blog", "2026-12-30", hotScore = 91, firstDetectedAt = newsTs, tier = 1),
            Story("hf-1", "Qwen/Qwen3-32B-Instruct", "huggingface", "Hugging Face · ♥ 820", "2026-12-30", hotScore = 88, firstDetectedAt = newsTs, tier = 1),
        )

        val feed = FeedTier2Engine.composeTier2Feed(stories, emptySet(), now)
        assertNotEquals("Lead slot must prefer unread AI news/highlight over GitHub repo", "github", feed.first().source)
        for (i in 0 until feed.size - 1) {
            assertFalse(
                "GitHub repos must not appear consecutively at index $i and ${i + 1}",
                feed[i].source == "github" && feed[i + 1].source == "github",
            )
        }
        val ghPositions = feed.mapIndexedNotNull { idx, s -> if (s.source == "github") idx else null }
        for (i in 0 until ghPositions.size - 1) {
            assertTrue(
                "Expected GitHub spacing >= 4 slots, got $ghPositions",
                ghPositions[i + 1] - ghPositions[i] >= 4,
            )
        }
    }

    @Test
    fun googleNewsAggregatorExtractsRealPublisherAndStripsHeadlineSuffix() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
              <channel>
                <item>
                  <title>Grok 4.8 Artificial Analysis scores revealed before launch - TestingCatalog</title>
                  <link>https://news.google.com/rss/articles/CBMi12345</link>
                  <pubDate>Thu, 31 Dec 2026 07:30:00 GMT</pubDate>
                  <description>&lt;a href="https://news.google.com/..."&gt;Grok 4.8...&lt;/a&gt;</description>
                  <source url="https://www.testingcatalog.com">TestingCatalog</source>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val feed = RssFeedEngine.GOOGLE_NEWS_AI_FEEDS.first()
        val parsed = RssFeedEngine.parseFeedXml(xml, feed)
        assertEquals(1, parsed.size)
        val item = parsed.first()
        assertEquals("Grok 4.8 Artificial Analysis scores revealed before launch", item.title)
        assertEquals("TestingCatalog", item.publisher)
        assertTrue(item.summary.contains("TestingCatalog"))
        assertTrue(item.sourceRefs.any { it.url == "https://www.testingcatalog.com" })
    }

    @Test
    fun recordSeenDeduplicatesAndCapsAtMaxSeenIds() {
        val initial = (1..249).map { "s-$it" }
        val updated = FeedTier2Engine.recordSeen(initial, listOf("s-new-1", "s-new-2", "s-1"))
        assertEquals(FeedTier2Engine.MAX_SEEN_IDS, updated.size)
        assertEquals("s-new-1", updated.first())
        assertEquals(1, updated.count { it == "s-1" })
    }
}
