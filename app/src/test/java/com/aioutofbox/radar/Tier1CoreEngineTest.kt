package com.aioutofbox.radar

import com.aioutofbox.radar.data.remote.ArticleExtractor
import com.aioutofbox.radar.data.remote.ConditionalFetchClient
import com.aioutofbox.radar.data.remote.OpenRouterModelDto
import com.aioutofbox.radar.data.remote.OpenRouterPricingDto
import com.aioutofbox.radar.data.remote.RssFeedEngine
import com.aioutofbox.radar.data.remote.RssFeedSource
import com.aioutofbox.radar.data.repository.OpenRouterPricingSync
import com.aioutofbox.radar.domain.model.RankedModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Tier1CoreEngineTest {

    @Test
    fun rss2ParserExtractsCdataDateImageAndStripsArxivPrefix() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0" xmlns:media="http://search.yahoo.com/mrss/">
              <channel>
                <item>
                  <title><![CDATA[Efficient Reasoning &amp; Verification]]></title>
                  <link>http://arxiv.org/abs/2612.12345</link>
                  <pubDate>Thu, 24 Dec 2026 08:30:00 +0000</pubDate>
                  <media:content url="https://cdn.example.com/paper-hero.png" />
                  <description><![CDATA[arXiv:2612.12345v1 Announce Type: new Abstract: We propose a compact verifier that reduces hallucinated tool calls by 42% on multi-step benchmarks.]]></description>
                </item>
                <item>
                  <title>Second Entry</title>
                  <link>https://arxiv.org/abs/2612.99999</link>
                  <description><![CDATA[<p>Clean summary with <b>bold</b> tags.</p>]]></description>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val feed = RssFeedSource("arxiv_ai", "arXiv cs.AI", "https://rss.arxiv.org/rss/cs.AI", "papers", tier = 1, defaultTag = "arXiv", maxItems = 5)
        val parsed = RssFeedEngine.parseFeedXml(xml, feed)

        assertEquals(2, parsed.size)
        val first = parsed[0]
        assertEquals("Efficient Reasoning & Verification", first.title)
        assertEquals("https://arxiv.org/abs/2612.12345", first.url)
        assertEquals("2026-12-24", first.date)
        assertEquals("https://cdn.example.com/paper-hero.png", first.poster)
        assertTrue(first.summary.startsWith("We propose a compact verifier"))
        assertTrue(first.metaStat.contains("arXiv:2612.12345"))
        assertTrue(first.id.startsWith("rss-arxiv_ai-"))
        assertNotEquals(first.id, parsed[1].id)
        assertEquals("Clean summary with bold tags.", parsed[1].summary)
    }

    @Test
    fun atomParserPrefersAlternateLinkAndDecodesEntities() {
        val atom = """
            <?xml version="1.0" encoding="utf-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <entry>
                <title>Tool Calling &#8212; Notes from Production</title>
                <link rel="self" href="https://example.com/self" />
                <link rel="alternate" href="https://simonwillison.net/2026/Dec/24/tool-calling/" />
                <updated>2026-12-24T19:12:00Z</updated>
                <summary type="html">&lt;p&gt;Practical takeaways from running &lt;strong&gt;structured agents&lt;/strong&gt; reliably.&lt;/p&gt;</summary>
              </entry>
            </feed>
        """.trimIndent()

        val feed = RssFeedSource("simonwillison", "Simon Willison", "https://simonwillison.net/atom/everything/", "news", tier = 1, defaultTag = "Engineering", maxItems = 5)
        val parsed = RssFeedEngine.parseFeedXml(atom, feed)

        assertEquals(1, parsed.size)
        assertEquals("https://simonwillison.net/2026/Dec/24/tool-calling/", parsed[0].url)
        assertEquals("2026-12-24", parsed[0].date)
        assertEquals(RssFeedEngine.parseTimestampMs("2026-12-24T19:12:00Z"), parsed[0].firstDetectedAt)
        assertEquals("Tool Calling — Notes from Production", parsed[0].title)
        assertEquals("Practical takeaways from running structured agents reliably.", parsed[0].summary)
    }

    @Test
    fun primaryFeedsRegistryContainsCoreAiSourcesOverHttps() {
        assertEquals(8, RssFeedEngine.PRIMARY_FEEDS.size)
        assertTrue(RssFeedEngine.PRIMARY_FEEDS.all { it.url.startsWith("https://") })
        val keys = RssFeedEngine.PRIMARY_FEEDS.map { it.key }.toSet()
        assertTrue(keys.containsAll(setOf("openai", "deepmind", "hf_blog", "simonwillison", "arxiv_ai")))
    }

    @Test
    fun articleExtractorStripsNoiseAndPullsOgMetaAndLeadParagraphs() {
        val html = """
            <html>
              <head>
                <title>Fallback Title</title>
                <meta property="og:title" content="Deep Research Launch" />
                <meta property="og:description" content="New autonomous research workflow announced." />
                <meta property="og:image" content="https://example.com/hero.jpg" />
                <meta name="author" content="Research Team" />
                <meta property="article:published_time" content="2026-12-25T02:00:00Z" />
              </head>
              <body>
                <nav><p>Subscribe to our newsletter for weekly updates and manage your cookie preferences here.</p></nav>
                <script>var secret = "should never appear in extracted text content at all";</script>
                <p>The new release integrates citation-grounded synthesis with parallel browsing across peer-reviewed repositories.</p>
                <p>Independent engineers can inspect intermediate reasoning traces and export structured references directly to Markdown.</p>
              </body>
            </html>
        """.trimIndent()

        val extracted = ArticleExtractor.extract(html)
        assertEquals("Deep Research Launch", extracted.title)
        assertEquals("New autonomous research workflow announced.", extracted.description)
        assertEquals("https://example.com/hero.jpg", extracted.ogImage)
        assertEquals("Research Team", extracted.author)
        assertEquals("2026-12-25", extracted.publishedDate)
        assertEquals(2, extracted.leadParagraphs.size)
        assertTrue(extracted.leadParagraphs.none { it.contains("cookie", ignoreCase = true) })
        assertTrue(extracted.leadParagraphs.none { it.contains("secret", ignoreCase = true) })
    }

    @Test
    fun markdownExcerptRemovesCodeBlocksAndFormatting() {
        val md = """
            # Heading
            ```kotlin
            val ignored = 42
            ```
            Read [the full notes](https://example.com) for **live** latency numbers on `H100` nodes.
        """.trimIndent()

        val excerpt = ArticleExtractor.extractMarkdownExcerpt(md)
        assertEquals("Read the full notes for live latency numbers on H100 nodes.", excerpt)
    }

    @Test
    fun conditionalFetchBackoffScalesAndCapsByHttpClass() {
        assertEquals(5L * 60_000L, ConditionalFetchClient.computeBackoffMs(1, 429))
        assertEquals(10L * 60_000L, ConditionalFetchClient.computeBackoffMs(2, 403))
        assertEquals(30L * 60_000L, ConditionalFetchClient.computeBackoffMs(20, 429))

        assertEquals(2L * 60_000L, ConditionalFetchClient.computeBackoffMs(1, 503))
        assertEquals(15L * 60_000L, ConditionalFetchClient.computeBackoffMs(20, 500))

        assertEquals(60_000L, ConditionalFetchClient.computeBackoffMs(1, 0))
        assertEquals(10L * 60_000L, ConditionalFetchClient.computeBackoffMs(20, 0))
    }

    @Test
    fun openRouterPricingSyncParsesPerMillionAndSkipsFreeAliases() {
        assertEquals(3.0, OpenRouterPricingSync.parsePerMillionUsd("0.000003")!!, 0.0001)
        assertEquals(15.0, OpenRouterPricingSync.parsePerMillionUsd("0.000015")!!, 0.0001)
        assertNull(OpenRouterPricingSync.parsePerMillionUsd("-0.001"))
        assertNull(OpenRouterPricingSync.parsePerMillionUsd("bad"))
        assertNull(OpenRouterPricingSync.parsePerMillionUsd("0.99")) // > $500 / 1M outlier rejected

        val seedModels = listOf(
            RankedModel(id = "claude-sonnet-4-5", name = "Claude Sonnet 4.5", provider = "Anthropic", openWeight = false, priceInputUsd = 4.0, priceOutputUsd = 20.0, priceDisplay = "$4 / 1M"),
            RankedModel(id = "qwen3-32b", name = "Qwen3 32B", provider = "Alibaba", openWeight = true, priceInputUsd = 0.2, priceOutputUsd = 0.6, priceDisplay = "$0.20 / 1M"),
        )
        val remote = listOf(
            OpenRouterModelDto(
                id = "anthropic/claude-sonnet-4.5:free",
                name = "Claude Sonnet 4.5 (free)",
                contextLength = 200_000,
                pricing = OpenRouterPricingDto(prompt = "0", completion = "0"),
            ),
            OpenRouterModelDto(
                id = "anthropic/claude-sonnet-4.5",
                name = "Claude Sonnet 4.5",
                contextLength = 200_000,
                pricing = OpenRouterPricingDto(prompt = "0.000003", completion = "0.000015"),
            ),
            OpenRouterModelDto(
                id = "qwen/qwen3-32b",
                name = "Qwen3 32B",
                contextLength = 128_000,
                pricing = OpenRouterPricingDto(prompt = "0", completion = "0"),
            ),
        )

        val (updated, changes) = OpenRouterPricingSync.applyLivePricing(seedModels, remote)
        assertEquals(2, changes)

        val claude = updated[0]
        assertEquals(3.0, claude.priceInputUsd!!, 0.001)
        assertEquals(15.0, claude.priceOutputUsd!!, 0.001)
        assertEquals("$3.00 in · $15.00 out / 1M", claude.priceDisplay)
        assertEquals("200K", claude.contextWindow)

        val qwen = updated[1]
        assertEquals(0.0, qwen.priceInputUsd!!, 0.001)
        assertEquals("Free (OpenRouter)", qwen.priceDisplay)
        assertNotNull(qwen.contextWindow)
        assertEquals("128K", qwen.contextWindow)
    }
}
