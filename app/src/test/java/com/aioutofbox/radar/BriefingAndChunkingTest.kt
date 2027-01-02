package com.aioutofbox.radar

import com.aioutofbox.radar.domain.engine.EditorialEngines
import com.aioutofbox.radar.domain.model.EnrichedIntel
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.presentation.components.EditorialCardSummaryHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BriefingAndChunkingTest {

    private fun sampleStory(
        id: String,
        source: String = "news",
        status: String = "NEW",
        score: Int = 80,
        isRead: Boolean = false,
        breaking: Boolean = false,
        summary: String = "Concise summary for $id.",
        why: String = "",
        tags: List<String> = emptyList(),
        url: String = "https://example.com/$id",
    ) = Story(
        id = id,
        source = source,
        title = "Headline $id",
        publisher = "TestPub",
        url = url,
        summary = summary,
        whyItMatters = why,
        date = "2027-01-02",
        status = status,
        breaking = breaking,
        feedScore = score,
        isRead = isRead,
        tags = tags,
    )

    @Test
    fun briefingDeduplicatesStoriesPrefersDevelopingWatchlistAndFiltersUnread() {
        val pool = listOf(
            sampleStory("s1", source = "launch", breaking = true, score = 99, tags = listOf("local", "agent")),
            sampleStory("s2", source = "huggingface", score = 95, tags = listOf("open", "local")),
            sampleStory("s3", source = "github", score = 90, isRead = true),
            sampleStory("s4", source = "papers", score = 88),
            sampleStory("s5", source = "news", status = "DEVELOPING", score = 70),
            sampleStory("s6", source = "news", status = "NEW", score = 20),
            sampleStory("s7", source = "news", status = "UPDATED", score = 75),
        )

        val sections = EditorialEngines.buildBriefing(pool, durationMinutes = 10, unreadOnly = false)
        val allIds = sections.flatMap { it.stories }.map { it.id }
        assertEquals("No story should repeat across Briefing sections", allIds.distinct().size, allIds.size)

        val unreadSections = EditorialEngines.buildBriefing(pool, durationMinutes = 10, unreadOnly = true)
        val unreadIds = unreadSections.flatMap { it.stories }.map { it.id }
        assertFalse("Read story s3 must be excluded when unreadOnly = true", "s3" in unreadIds)

        val watchSection = sections.firstOrNull { it.number == "07" }
        if (watchSection != null) {
            assertFalse("Lowest-scored ordinary item s6 shouldn't hijack Watchlist when developing/updated exist", watchSection.stories.any { it.id == "s6" })
        }

        val shareText = EditorialEngines.buildShareableBriefingText(sections, 10)
        assertTrue(shareText.contains("https://example.com/"))
        assertTrue(shareText.contains("listen"))
    }

    @Test
    fun speechChunkerUsesFastStartFirstChunkAndSentenceBoundaries() {
        val s1 = "NOIR SIGNAL tracks verified AI research, model launches, and open-source tools every single day without hype or noise."
        val s2 = "This first chunk should start speaking fast so listeners never wait in silence while longer sections synthesize behind the scenes."
        val s3 = "Meanwhile, the background worker renders subsequent sentence-aligned audio segments and queues them directly inside Media3 ExoPlayer."
        val s4 = "Each segment aims for roughly twenty five seconds of natural speech rather than slicing awkwardly in the middle of a spoken word."
        val s5 = "Once cached locally, replaying or scrubbing back through earlier sections stays instantaneous even when offline on a commute."
        val script = listOf(s1, s2, s3, s4, s5).joinToString(" ")

        val chunks = EditorialEngines.splitSpeechIntoChunks(script, firstChunkWords = 40, nextChunkWords = 68)
        assertTrue("Expected multiple chunks for long script", chunks.size >= 2)
        val firstWords = chunks.first().split(' ').size
        assertTrue("First chunk should stay compact for fast start ($firstWords words)", firstWords in 15..42)
        chunks.forEach { ch ->
            assertTrue("Chunks should end on sentence punctuation: $ch", ch.endsWith('.') || ch.endsWith('!') || ch.endsWith('?'))
        }
    }

    @Test
    fun fullSpeechScriptIncludesExtendedEnrichedCardDetails() {
        val story = sampleStory("art1", summary = "Short teaser sentence.")
        val enriched = EnrichedIntel(
            storyId = "art1",
            status = "ENRICHED_LIVE_V2",
            subjectType = "Open-Source Repository",
            sourceName = "GitHub · org/repo",
            intro = "This open-source framework orchestrates deterministic multi-step agents locally using SQLite checkpoints and strict sandboxing rules.",
            highlights = listOf("Written in Rust with Python bindings", "Apache 2.0 license with 4,200 stars"),
            whyItMatters = "Brings reliable local agent checkpoints.",
            latestDev = "Release v2.1.0 adds streaming tool output.",
            practical = "",
            specs = emptyList(),
            evidenceUrl = "https://github.com/org/repo",
            fetchedAt = "2027-01-02",
        )

        val script = EditorialEngines.buildBriefingSpeechScript(story, enriched)
        assertTrue(script.contains("Short teaser sentence."))
        assertTrue(script.contains("deterministic multi-step agents"))
        assertTrue(script.contains("Written in Rust"))
        assertTrue(script.contains("Release v2.1.0"))
        assertTrue(EditorialEngines.estimateListenSeconds(story, enriched) > EditorialEngines.estimateListenSeconds(story, null))
    }

    @Test
    fun thumbnailFreeCardSummaryHelperExpandsLinesAndSkipsTitleEcho() {
        assertEquals(2, EditorialCardSummaryHelper.maxSummaryLines(hasThumbnail = true))
        assertEquals(5, EditorialCardSummaryHelper.maxSummaryLines(hasThumbnail = false))
        assertEquals(4, EditorialCardSummaryHelper.maxSummaryLines(hasThumbnail = false, withImageLines = 2, withoutImageLines = 4))

        val echoed = sampleStory("e1", summary = "Headline e1", why = "Explains real production trade-offs clearly.")
        assertEquals("Explains real production trade-offs clearly.", EditorialCardSummaryHelper.resolveSummary(echoed))

        val normal = sampleStory("n1", summary = "Actual concise article lead paragraph.")
        assertEquals("Actual concise article lead paragraph.", EditorialCardSummaryHelper.resolveSummary(normal))
    }
}
