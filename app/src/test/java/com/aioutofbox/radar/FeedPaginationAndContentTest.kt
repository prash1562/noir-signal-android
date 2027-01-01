package com.aioutofbox.radar

import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.presentation.components.EditorialCardFamily
import com.aioutofbox.radar.presentation.components.classifyEditorialCardFamily
import com.aioutofbox.radar.presentation.components.extractCardMetrics
import com.aioutofbox.radar.presentation.components.resolveThumbnailAspectRatio
import com.aioutofbox.radar.presentation.viewmodel.FeedPaginationHelper
import com.aioutofbox.radar.presentation.viewmodel.FeedPaginationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedPaginationAndContentTest {

    private fun fakeStory(
        id: String,
        source: String = "news",
        breaking: Boolean = false,
        status: String = "NEW",
        publisher: String = "Source",
        metaStat: String = "",
        readTime: String = "3 min read",
    ) = Story(
        id = id,
        title = "Story $id",
        source = source,
        publisher = publisher,
        date = "2026-12-24",
        hotScore = if (breaking) 98 else 82,
        breaking = breaking,
        status = status,
        readTime = readTime,
        metaStat = metaStat,
        summary = "Specific summary for $id",
        url = "https://example.com/$id",
    )

    @Test
    fun initialBatchCapsAtTwentyUniqueStories() {
        val fifty = (1..50).map { fakeStory("s-$it") }
        val firstBatch = FeedPaginationHelper.takeUniquePage(
            allStories = fifty,
            filter = "all",
            limit = FeedPaginationState.INITIAL_PAGE_SIZE,
        )
        assertEquals(20, firstBatch.size)
        assertEquals("s-1", firstBatch.first().id)
        assertEquals("s-20", firstBatch.last().id)
    }

    @Test
    fun paginationNeverReturnsDuplicatesAcrossBatches() {
        val withDupes = listOf(
            fakeStory("s-1"),
            fakeStory("s-2"),
            fakeStory("s-1"), // duplicate
            fakeStory("s-3"),
            fakeStory("s-2"), // duplicate
            fakeStory("s-4"),
        )
        val result = FeedPaginationHelper.takeUniquePage(withDupes, "all", 20)
        assertEquals(listOf("s-1", "s-2", "s-3", "s-4"), result.map { it.id })
        assertEquals(4, FeedPaginationHelper.countUniqueMatching(withDupes, "all"))
    }

    @Test
    fun filterRespectsSourceAndCountsUniquely() {
        val mixed = listOf(
            fakeStory("gh-1", source = "github"),
            fakeStory("ppr-1", source = "papers"),
            fakeStory("gh-2", source = "github"),
            fakeStory("gh-1", source = "github"),
            fakeStory("hf-1", source = "huggingface"),
        )
        val ghOnly = FeedPaginationHelper.takeUniquePage(mixed, "github", 20)
        assertEquals(listOf("gh-1", "gh-2"), ghOnly.map { it.id })
        assertEquals(2, FeedPaginationHelper.countUniqueMatching(mixed, "github"))
    }

    @Test
    fun editorialCardFamiliesAreDistinctAndBreakingIsStrict() {
        val lead = fakeStory("lead-1", source = "news")
        val brk = fakeStory("brk-1", source = "news", breaking = true, status = "BREAKING")
        val paper = fakeStory("ppr-1", source = "papers")
        val repo = fakeStory("gh-1", source = "github")
        val model = fakeStory("hf-1", source = "huggingface")
        val launch = fakeStory("ln-1", source = "launch")
        val std = fakeStory("n-1", source = "news")

        assertEquals(EditorialCardFamily.FEATURED, classifyEditorialCardFamily(lead, isLead = true))
        assertEquals(EditorialCardFamily.BREAKING, classifyEditorialCardFamily(brk))
        assertEquals(EditorialCardFamily.RESEARCH, classifyEditorialCardFamily(paper))
        assertEquals(EditorialCardFamily.GITHUB, classifyEditorialCardFamily(repo))
        assertEquals(EditorialCardFamily.MODEL, classifyEditorialCardFamily(model))
        assertEquals(EditorialCardFamily.MODEL, classifyEditorialCardFamily(launch))
        assertEquals(EditorialCardFamily.STANDARD, classifyEditorialCardFamily(std))
        assertTrue(classifyEditorialCardFamily(std) != EditorialCardFamily.BREAKING)
    }

    @Test
    fun smallerCacheDoesNotPadWithFakeStories() {
        val five = (1..5).map { fakeStory("seed-$it") }
        val batch = FeedPaginationHelper.takeUniquePage(five, "all", 20)
        assertEquals(5, batch.size)
    }

    @Test
    fun thumbnailAspectRatioPreservesOriginalOrFallsBackToSixteenByNine() {
        // Invalid / loading falls back to 16:9
        assertEquals(16f / 9f, resolveThumbnailAspectRatio(0f, 0f), 0.001f)
        assertEquals(16f / 9f, resolveThumbnailAspectRatio(Float.NaN, 100f), 0.001f)
        // Exact 16:9
        assertEquals(16f / 9f, resolveThumbnailAspectRatio(1920f, 1080f), 0.001f)
        // Original 2:1 GitHub OpenGraph card
        assertEquals(2.0f, resolveThumbnailAspectRatio(1200f, 600f), 0.001f)
        // Original 4:3 card
        assertEquals(4f / 3f, resolveThumbnailAspectRatio(1200f, 900f), 0.001f)
        // Clamped extremes
        assertEquals(0.85f, resolveThumbnailAspectRatio(400f, 1200f), 0.001f)
        assertEquals(2.1f, resolveThumbnailAspectRatio(3000f, 600f), 0.001f)
    }

    @Test
    fun cardMetricsExtractRealCompactValuesPerSource() {
        val gh = fakeStory(
            id = "gh-1",
            source = "github",
            publisher = "GitHub · ★ 12,400",
            metaStat = "Kotlin · ★ 12,400 · Forks 1,250 · Apache-2.0",
        )
        val ghM = extractCardMetrics(gh)
        assertEquals("12.4k", ghM.primaryLabel)
        assertEquals("stars", ghM.primaryKind)
        assertEquals("1.3k", ghM.secondaryLabel)
        assertEquals("forks", ghM.secondaryKind)

        val paper = fakeStory(
            id = "ppr-1",
            source = "papers",
            publisher = "HF Daily Papers · ▲ 48",
            metaStat = "arXiv:2612.00123 · ▲ 48",
            readTime = "6 min read",
        )
        val pM = extractCardMetrics(paper)
        assertEquals("48", pM.primaryLabel)
        assertEquals("upvotes", pM.primaryKind)
        assertEquals("6m", pM.secondaryLabel)
        assertEquals("time", pM.secondaryKind)

        val model = fakeStory(
            id = "hf-1",
            source = "huggingface",
            publisher = "Hugging Face · ♥ 1,500",
            metaStat = "text-generation · ♥ 1,500 · DL 245,000",
        )
        val mM = extractCardMetrics(model)
        assertEquals("1.5k", mM.primaryLabel)
        assertEquals("likes", mM.primaryKind)
        assertEquals("245k", mM.secondaryLabel)
        assertEquals("downloads", mM.secondaryKind)

        val hn = fakeStory(
            id = "hn-1",
            source = "news",
            publisher = "Hacker News",
            metaStat = "▲ 312 points · 48 comments",
        )
        val hnM = extractCardMetrics(hn)
        assertEquals("312", hnM.primaryLabel)
        assertEquals("upvotes", hnM.primaryKind)
        assertEquals("48", hnM.secondaryLabel)
        assertEquals("comments", hnM.secondaryKind)
    }
}
