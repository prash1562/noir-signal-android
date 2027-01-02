package com.aioutofbox.radar

import com.aioutofbox.radar.data.remote.ArticleExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnrichmentBriefTest {

    @Test
    fun extractsGitHubReadmeProseAndBulletsWithoutBadgesOrCode() {
        val md = """
            # Awesome Agent Framework

            [![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
            ![Banner](docs/banner.png)

            Awesome Agent Framework is a lightweight runtime for orchestrating multi-step tool-calling workflows locally with deterministic replay and strict permission boundaries.

            It runs on consumer hardware without a dedicated GPU server and supports pluggable memory backends for long-running research tasks.

            ```bash
            pip install awesome-agent
            awesome-agent run --config demo.yaml
            ```

            ## Features

            - Deterministic step-by-step execution traces for debugging complex agent chains
            - Native sandboxed tool execution with per-capability allowlists and audit logs
            - Zero-dependency SQLite persistence for offline-first workflow recovery
            - Star history chart and Discord server links below
        """.trimIndent()

        val brief = ArticleExtractor.extractMarkdownBrief(md, maxParagraphs = 3, maxBullets = 4)
        assertTrue(brief.paragraphs.size >= 2)
        val combined = brief.combinedIntro()
        assertTrue(combined.contains("lightweight runtime"))
        assertTrue(combined.contains("consumer hardware"))
        assertFalse(combined.contains("pip install"))
        assertFalse(combined.contains("shields.io"))
        assertEquals(3, brief.bullets.size) // noise bullet ("Star history / Discord") filtered out
        assertTrue(brief.bullets.any { it.contains("Deterministic") })
    }

    @Test
    fun extractsHuggingFaceModelCardFrontmatterAndBody() {
        val card = """
            ---
            license: apache-2.0
            base_model: meta-llama/Llama-3.2-3B
            pipeline_tag: text-generation
            library_name: transformers
            datasets:
              - openassistant/oasst2
              - HuggingFaceH4/ultrachat_200k
            ---

            # NoirLM-3B-Instruct

            NoirLM-3B-Instruct is a compact instruction-tuned language model optimized for concise technical summarization, code explanation, and offline mobile inference.

            Evaluated across internal QA benchmarks, it retains strong reasoning quality at INT4 quantization while keeping latency low on ARM64 CPUs.

            | Benchmark | Score |
            | --- | --- |
            | MMLU | 64.2 |
            | GSM8K | 71.5 |

            - Supports 32K context windows with grouped-query attention for reduced KV memory
            - Ships GGUF and ONNX INT8 exports ready for on-device deployment
        """.trimIndent()

        val brief = ArticleExtractor.extractMarkdownBrief(card)
        assertEquals("apache-2.0", brief.frontmatter["license"])
        assertEquals("meta-llama/Llama-3.2-3B", brief.frontmatter["base_model"])
        assertEquals("text-generation", brief.frontmatter["pipeline_tag"])
        assertEquals("transformers", brief.frontmatter["library_name"])
        assertTrue(brief.frontmatter["datasets"]!!.contains("openassistant/oasst2"))
        assertTrue(brief.combinedIntro().contains("compact instruction-tuned"))
        assertFalse(brief.combinedIntro().contains("MMLU"))
        assertEquals(2, brief.bullets.size)
    }

    @Test
    fun extractsMultipleReadableHtmlParagraphsAndSkipsBoilerplate() {
        val html = """
            <html><head>
              <meta property="og:description" content="New open-weights release improves long-context accuracy." />
              <meta name="author" content="Jane Doe" />
            </head><body>
              <nav><p>Subscribe to our newsletter to receive daily breaking updates straight to your inbox.</p></nav>
              <p>Researchers have released a new sparse mixture-of-experts architecture aimed at cutting inference cost on edge workstations without sacrificing reasoning fidelity.</p>
              <p>The team trained the model on a curated multilingual and scientific corpus spanning twelve trillion tokens, introducing a refined routing objective to balance expert utilization.</p>
              <p>Independent evaluations show notable gains on coding and mathematical synthesis tasks compared with similarly sized dense baselines released earlier this year.</p>
              <p>Full training recipes, evaluation scripts, and quantized checkpoints are available under a permissive open license for academic and commercial experimentation.</p>
              <p>By clicking accept all you agree to our cookie policy and privacy policy preferences.</p>
            </body></html>
        """.trimIndent()

        val extracted = ArticleExtractor.extract(html)
        assertEquals("Jane Doe", extracted.author)
        assertEquals(4, extracted.leadParagraphs.size)
        assertTrue(extracted.leadParagraphs.first().contains("sparse mixture-of-experts"))
        assertFalse(extracted.leadParagraphs.any { it.contains("newsletter", ignoreCase = true) })
        assertFalse(extracted.leadParagraphs.any { it.contains("cookie", ignoreCase = true) })
    }

    @Test
    fun distinguishesRichBriefFromShortSummaryAndTrimsAtSentence() {
        val teaser = "A fast open-source agent runtime."
        val same = "A fast open-source agent runtime"
        val richer = "A fast open-source agent runtime designed for local deterministic tool execution, SQLite persistence, and sandboxed permissions across Linux and macOS."
        assertFalse(ArticleExtractor.isDistinctFromSummary(same, teaser))
        assertTrue(ArticleExtractor.isDistinctFromSummary(richer, teaser))

        val trimmed = ArticleExtractor.trimAtSentenceBoundary(
            "First sentence carries key technical context. Second sentence adds benchmark numbers. Third sentence goes well past the limit and should be dropped cleanly.",
            maxChars = 90,
        )
        assertTrue(trimmed.endsWith("."))
        assertTrue(trimmed.length <= 90)
    }
}
