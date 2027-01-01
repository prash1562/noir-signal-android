package com.aioutofbox.radar

import com.aioutofbox.radar.domain.engine.EditorialEngines
import com.aioutofbox.radar.domain.engine.IngestOutcome
import com.aioutofbox.radar.domain.engine.StoryDeduplicator
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.presentation.theme.AppearanceMode
import com.aioutofbox.radar.presentation.theme.NoirThemeId
import com.aioutofbox.radar.presentation.theme.paletteForTheme
import com.aioutofbox.radar.presentation.theme.resolveActiveTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoirSignalDomainTest {

    @Test
    fun `deduplicator merges exact canonical URLs and computes corroborated verification`() {
        val base = Story(
            id = "s-1",
            title = "OpenAI releases GPT-6.3 Astra with 24-hour mode",
            source = "launch",
            publisher = "TechBlog",
            date = "2026-12-16",
            url = "https://example.com/gpt63/?utm_source=feed",
            summary = "New persistent agent runtime.",
            tier = 2,
        )
        val first = StoryDeduplicator.ingest(base, emptyList(), 1000L)
        assertTrue(first is IngestOutcome.New)
        val created = (first as IngestOutcome.New).story

        val duplicate = base.copy(
            id = "s-2",
            publisher = "Hugging Face Official",
            url = "https://example.com/gpt63#section",
        )
        val second = StoryDeduplicator.ingest(duplicate, listOf(created), 2000L)
        assertTrue(second is IngestOutcome.Duplicate)
        val merged = (second as IngestOutcome.Duplicate).story
        assertEquals(2, merged.sourceRefs.size)
        assertEquals("Confirmed", merged.verificationStatus)
    }

    @Test
    fun `deduplicator triggers material update when benchmark or pricing info arrives`() {
        val initial = Story(
            id = "q-1",
            title = "Qwen4-35B-A3B Open Weight Model Announced",
            source = "launch",
            publisher = "Qwen",
            date = "2026-12-04",
            url = "https://huggingface.co/Qwen/Qwen4-35B-A3B",
            summary = "Initial teaser post.",
            tier = 1,
        )
        val s1 = (StoryDeduplicator.ingest(initial, emptyList(), 1000L) as IngestOutcome.New).story

        val updated = initial.copy(
            id = "q-2",
            summary = "New SWE-bench benchmark and open-weight pricing release: 128k context confirmed with 18GB RAM parameters.",
        )
        val res = StoryDeduplicator.ingest(updated, listOf(s1), 5000L)
        assertTrue(res is IngestOutcome.Updated)
        assertEquals("UPDATED", (res as IngestOutcome.Updated).story.status)
        assertTrue((res.novelty) >= 75)
    }

    @Test
    fun `deduplicator protects archived stories from resurfacing`() {
        val archived = Story(
            id = "a-1",
            title = "Old Benchmark Update",
            source = "papers",
            publisher = "arXiv",
            date = "2026-11-01",
            url = "https://huggingface.co/papers/2611.00001",
            summary = "Initial paper.",
            tier = 1,
        )
        val s1 = (StoryDeduplicator.ingest(archived, emptyList(), 1000L) as IngestOutcome.New).story.copy(status = "ARCHIVED")
        val incoming = archived.copy(
            id = "a-2",
            summary = "New benchmark SWE-bench pricing update with 128k context.",
        )
        val outcome = StoryDeduplicator.ingest(incoming, listOf(s1), 2000L)
        assertTrue(outcome is IngestOutcome.Duplicate)
    }

    @Test
    fun `reporter assignment routes stories to the right specialized agent`() {
        assertEquals("A", StoryDeduplicator.inferReporterId(Story(id = "1", title = "Scaling Laws", source = "papers", publisher = "arXiv", date = "")))
        assertEquals("H", StoryDeduplicator.inferReporterId(Story(id = "2", title = "Critical CVE vulnerability in MCP server", source = "news", publisher = "HN", date = "")))
        assertEquals("G", StoryDeduplicator.inferReporterId(Story(id = "3", title = "NVIDIA Rubin GPU cluster", source = "news", publisher = "Blog", date = "")))
        assertEquals("C", StoryDeduplicator.inferReporterId(Story(id = "4", title = "org/agent-ide", source = "github", publisher = "GitHub", date = "")))
    }

    @Test
    fun `theme resolution supports all 6 dual Light and Dark themes including VS Code and JOYRIDE`() {
        assertEquals(6, NoirThemeId.entries.size)
        // Legacy saved IDs migrate cleanly
        assertEquals(NoirThemeId.NOIR_OBSIDIAN, NoirThemeId.fromId("ivory-editorial"))
        assertEquals(NoirThemeId.NOIR_OBSIDIAN, NoirThemeId.fromId("oxblood-noir"))
        assertEquals(NoirThemeId.VS_CODE_MODERN, NoirThemeId.fromId("graphite-silver"))

        // Switching Light/Dark never hijacks the chosen theme
        for (theme in NoirThemeId.entries) {
            assertEquals(theme, resolveActiveTheme(AppearanceMode.LIGHT, theme, isSystemDark = true))
            assertEquals(theme, resolveActiveTheme(AppearanceMode.DARK, theme, isSystemDark = false))
            assertEquals(theme, resolveActiveTheme(AppearanceMode.SYSTEM, theme, isSystemDark = true))
            assertEquals(theme, resolveActiveTheme(AppearanceMode.SYSTEM, theme, isSystemDark = false))
            assertTrue(paletteForTheme(theme, isLight = true).isLight)
            assertFalse(paletteForTheme(theme, isLight = false).isLight)
        }
        assertTrue(com.aioutofbox.radar.presentation.theme.resolveIsLightMode(AppearanceMode.LIGHT, isSystemDark = true))
        assertFalse(com.aioutofbox.radar.presentation.theme.resolveIsLightMode(AppearanceMode.DARK, isSystemDark = false))
        assertTrue(com.aioutofbox.radar.presentation.theme.resolveIsLightMode(AppearanceMode.SYSTEM, isSystemDark = false))
        assertFalse(com.aioutofbox.radar.presentation.theme.resolveIsLightMode(AppearanceMode.SYSTEM, isSystemDark = true))

        val joyrideDark = paletteForTheme(NoirThemeId.JOYRIDE, isLight = false)
        assertTrue(joyrideDark.isChromatic)
        assertFalse(joyrideDark.isLight)
        val joyrideLight = paletteForTheme(NoirThemeId.JOYRIDE, isLight = true)
        assertTrue(joyrideLight.isChromatic)
        assertTrue(joyrideLight.isLight)
    }

    @Test
    fun `editorial briefing generator builds non-empty outputs`() {
        val sampleStories = listOf(
            Story(id = "1", title = "Lead Launch", source = "launch", publisher = "OpenAI", date = "2026-12-16", breaking = true, summary = "Launch summary", feedScore = 95),
            Story(id = "2", title = "Top Repo", source = "github", publisher = "GitHub", date = "2026-12-16", summary = "Repo summary", feedScore = 88),
            Story(id = "3", title = "Paper X", source = "papers", publisher = "HF Papers", date = "2026-12-16", summary = "Paper summary", feedScore = 84),
        )
        val sections = EditorialEngines.buildBriefing(sampleStories, 5)
        assertTrue(sections.isNotEmpty())
        assertTrue(EditorialEngines.buildBriefingSpeechScript(sampleStories.first()).contains("Lead Launch"))
    }
}
