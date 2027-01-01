package com.aioutofbox.radar.data.remote

import com.aioutofbox.radar.domain.model.Story
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max

data class RssFeedSource(
    val key: String,
    val name: String,
    val url: String,
    val storySource: String, // "launch", "papers", "news"
    val tier: Int = 1,
    val defaultTag: String = "AI",
    val maxItems: Int = 6,
    val baseHotScore: Int = 86,
    val isAggregator: Boolean = false,
)

/**
 * Pure Kotlin RSS 2.0 + Atom feed parser & curated AI intelligence source registry.
 * Combines primary AI lab feeds, major AI breaking-news publications (incl. MarkTechPost & TestingCatalog),
 * and focused Google News RSS queries for real-time highlights with zero third-party XML bloat.
 */
object RssFeedEngine {

    val PRIMARY_FEEDS: List<RssFeedSource> = listOf(
        RssFeedSource("openai", "OpenAI Blog", "https://openai.com/news/rss.xml", "launch", tier = 1, defaultTag = "OpenAI", maxItems = 6, baseHotScore = 92),
        RssFeedSource("deepmind", "Google DeepMind", "https://deepmind.google/blog/rss.xml", "launch", tier = 1, defaultTag = "DeepMind", maxItems = 6, baseHotScore = 91),
        RssFeedSource("hf_blog", "Hugging Face Blog", "https://huggingface.co/blog/feed.xml", "launch", tier = 1, defaultTag = "Hugging Face", maxItems = 6, baseHotScore = 88),
        RssFeedSource("simonwillison", "Simon Willison", "https://simonwillison.net/atom/everything/", "news", tier = 1, defaultTag = "Engineering", maxItems = 6, baseHotScore = 86),
        RssFeedSource("arstechnica", "Ars Technica", "https://feeds.arstechnica.com/arstechnica/technology-lab", "news", tier = 1, defaultTag = "Tech News", maxItems = 5, baseHotScore = 82),
        RssFeedSource("techcrunch", "TechCrunch AI", "https://techcrunch.com/category/artificial-intelligence/feed/", "news", tier = 2, defaultTag = "Industry", maxItems = 6, baseHotScore = 80),
        RssFeedSource("arxiv_ai", "arXiv cs.AI", "https://rss.arxiv.org/rss/cs.AI", "papers", tier = 1, defaultTag = "arXiv", maxItems = 6, baseHotScore = 83),
        RssFeedSource("arxiv_cl", "arXiv cs.CL", "https://rss.arxiv.org/rss/cs.CL", "papers", tier = 1, defaultTag = "NLP", maxItems = 5, baseHotScore = 82),
    )

    val HIGHLIGHT_FEEDS: List<RssFeedSource> = listOf(
        RssFeedSource("marktechpost", "MarkTechPost", "https://www.marktechpost.com/feed/", "news", tier = 1, defaultTag = "AI Models", maxItems = 6, baseHotScore = 89),
        RssFeedSource("testingcatalog", "TestingCatalog", "https://www.testingcatalog.com/rss/", "news", tier = 1, defaultTag = "Benchmarks", maxItems = 6, baseHotScore = 90),
        RssFeedSource("thedecoder", "The Decoder", "https://the-decoder.com/feed/", "news", tier = 1, defaultTag = "AI News", maxItems = 6, baseHotScore = 87),
        RssFeedSource("venturebeat_ai", "VentureBeat AI", "https://venturebeat.com/category/ai/feed/", "news", tier = 2, defaultTag = "Industry", maxItems = 5, baseHotScore = 84),
        RssFeedSource("theverge_ai", "The Verge AI", "https://www.theverge.com/rss/ai-artificial-intelligence/index.xml", "news", tier = 1, defaultTag = "Tech News", maxItems = 5, baseHotScore = 85),
        RssFeedSource("mit_tr_ai", "MIT Technology Review", "https://www.technologyreview.com/topic/artificial-intelligence/feed", "news", tier = 1, defaultTag = "Research", maxItems = 5, baseHotScore = 86),
        RssFeedSource("google_ai_blog", "Google AI Blog", "https://blog.google/technology/ai/rss/", "launch", tier = 1, defaultTag = "Google AI", maxItems = 5, baseHotScore = 91),
        RssFeedSource("nvidia_ai", "NVIDIA AI Blog", "https://blogs.nvidia.com/blog/category/deep-learning/feed/", "launch", tier = 1, defaultTag = "NVIDIA", maxItems = 5, baseHotScore = 88),
    )

    val GOOGLE_NEWS_AI_FEEDS: List<RssFeedSource> = listOf(
        RssFeedSource(
            key = "gnews_frontier",
            name = "Google AI Wire",
            url = "https://news.google.com/rss/search?q=(OpenAI+OR+Anthropic+OR+Gemini+OR+Claude+OR+Grok+OR+DeepSeek+OR+Qwen+OR+Llama+OR+Mistral)+AI+when:2d&hl=en-US&gl=US&ceid=US:en",
            storySource = "news",
            tier = 2,
            defaultTag = "Highlight",
            maxItems = 8,
            baseHotScore = 90,
            isAggregator = true,
        ),
        RssFeedSource(
            key = "gnews_models",
            name = "Google AI Models",
            url = "https://news.google.com/rss/search?q=(%22AI+model%22+OR+%22reasoning+model%22+OR+%22Artificial+Analysis%22+OR+%22SWE-bench%22+OR+%22open+weights%22+OR+Superintelligence)+when:2d&hl=en-US&gl=US&ceid=US:en",
            storySource = "news",
            tier = 2,
            defaultTag = "Models",
            maxItems = 8,
            baseHotScore = 89,
            isAggregator = true,
        ),
    )

    val ALL_HIGHLIGHT_FEEDS: List<RssFeedSource> = HIGHLIGHT_FEEDS + GOOGLE_NEWS_AI_FEEDS
    val ALL_FEEDS: List<RssFeedSource> = PRIMARY_FEEDS + ALL_HIGHLIGHT_FEEDS

    private val RSS_ITEM_REGEX = Regex("""<item\b[^>]*>(.*?)</item>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val ATOM_ENTRY_REGEX = Regex("""<entry\b[^>]*>(.*?)</entry>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val CDATA_REGEX = Regex("""<!\[CDATA\[(.*?)]]>\s*""", setOf(RegexOption.DOT_MATCHES_ALL))
    private val HTML_TAG_REGEX = Regex("""<[^>]+>""")
    private val WHITESPACE_REGEX = Regex("""\s+""")
    private val ATOM_LINK_REGEX = Regex("""<link\b[^>]*href=["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
    private val MEDIA_URL_REGEX = Regex("""<(?:media:content|media:thumbnail|enclosure)\b[^>]*url=["'](https://[^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
    private val IMG_SRC_REGEX = Regex("""<img\b[^>]*src=["'](https://[^"']+)["']""", RegexOption.IGNORE_CASE)
    private val NUMERIC_ENTITY_REGEX = Regex("""&#(x?[0-9a-fA-F]+);""")
    private val ARXIV_ID_REGEX = Regex("""arxiv\.org/abs/([0-9]+\.[0-9]+)""", RegexOption.IGNORE_CASE)
    private val RSS_SOURCE_TAG_REGEX = Regex("""<source\b[^>]*url=["']([^"']+)["'][^>]*>(.*?)</source>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val ARXIV_PREFIX_REGEX = Regex("""^arXiv:[0-9.]+v?[0-9]*\s*Announce Type:\s*\w+\s*Abstract:\s*""", RegexOption.IGNORE_CASE)

    private val RFC822_FORMATS = listOf(
        "EEE, dd MMM yyyy HH:mm:ss Z",
        "EEE, dd MMM yyyy HH:mm:ss zzz",
        "dd MMM yyyy HH:mm:ss Z",
    )

    fun parseFeedXml(xml: String, feed: RssFeedSource): List<Story> {
        if (xml.isBlank()) return emptyList()
        val isAtom = !RSS_ITEM_REGEX.containsMatchIn(xml) && ATOM_ENTRY_REGEX.containsMatchIn(xml)
        val blocks = (if (isAtom) ATOM_ENTRY_REGEX else RSS_ITEM_REGEX)
            .findAll(xml)
            .map { it.groupValues[1] }
            .take(feed.maxItems * 2)
            .toList()

        val out = ArrayList<Story>(feed.maxItems)
        for (block in blocks) {
            val rawTitle = extractTag(block, "title")
            var title = cleanText(rawTitle)
            if (title.isBlank()) continue

            val link = if (isAtom) {
                extractAtomLink(block).ifBlank { cleanText(extractTag(block, "id")) }
            } else {
                cleanText(extractTag(block, "link")).ifBlank { cleanText(extractTag(block, "guid")) }
            }.trim()
            if (!link.startsWith("https://") && !link.startsWith("http://")) continue
            val secureLink = if (link.startsWith("http://")) "https://" + link.removePrefix("http://") else link

            // Extract real publisher name for aggregator feeds (e.g. Google News RSS <source>)
            val sourceTagMatch = if (feed.isAggregator) RSS_SOURCE_TAG_REGEX.find(block) else null
            val realPublisher = sourceTagMatch?.groupValues?.get(2)?.let(::cleanText)?.takeIf { it.isNotBlank() }
            val realSourceUrl = sourceTagMatch?.groupValues?.get(1)?.trim()?.takeIf { it.startsWith("https://") }
            val displayPublisher = realPublisher ?: feed.name

            if (feed.isAggregator && realPublisher != null) {
                val suffix = " - $realPublisher"
                if (title.endsWith(suffix, ignoreCase = true) && title.length > suffix.length + 12) {
                    title = title.dropLast(suffix.length).trim()
                }
            }

            val rawBody = extractTag(block, "content:encoded")
                .ifBlank { extractTag(block, "description") }
                .ifBlank { extractTag(block, "summary") }
                .ifBlank { extractTag(block, "content") }
            val rawSummary = if (feed.isAggregator) {
                "Highlighted by Google News · Reported by $displayPublisher."
            } else {
                cleanText(rawBody)
                    .replace(ARXIV_PREFIX_REGEX, "")
                    .take(320)
            }

            val rawDate = extractTag(block, "pubDate")
                .ifBlank { extractTag(block, "published") }
                .ifBlank { extractTag(block, "updated") }
                .ifBlank { extractTag(block, "dc:date") }
            val cleanDate = cleanText(rawDate)
            val dateStr = normalizeDateToIso(cleanDate)
            val publishedMs = parseTimestampMs(cleanDate) ?: System.currentTimeMillis()

            val poster = extractImageUrl(block, unescapeEntities(rawBody))
            val readMins = if (feed.isAggregator) 3 else max(2, cleanText(rawBody).split(' ').size / 140)
            val stableId = buildStableId(feed.key, secureLink, title)
            val arxivMatch = ARXIV_ID_REGEX.find(secureLink)?.groupValues?.get(1)
            val metaStat = buildList {
                if (feed.tier == 1) add("Primary Source")
                if (feed.isAggregator) add("AI Highlight")
                if (arxivMatch != null) add("arXiv:$arxivMatch")
                add("${readMins}m read")
            }.joinToString(" · ")

            val sourceRefs = if (realSourceUrl != null && realPublisher != null) {
                listOf(com.aioutofbox.radar.domain.model.SourceRef(realPublisher, realSourceUrl, dateStr))
            } else {
                emptyList()
            }

            out.add(
                Story(
                    id = stableId,
                    title = title.take(180),
                    source = feed.storySource,
                    publisher = displayPublisher,
                    date = dateStr,
                    hotScore = feed.baseHotScore,
                    breaking = feed.storySource == "launch" && feed.tier == 1,
                    readTime = "$readMins min read",
                    metaStat = metaStat,
                    summary = rawSummary.ifBlank { "Published by $displayPublisher." },
                    whyItMatters = "",
                    url = secureLink,
                    poster = poster,
                    tags = listOfNotNull(
                        feed.defaultTag,
                        if (feed.tier == 1) "Official" else null,
                        if (feed.isAggregator) "Google News" else null,
                    ).distinct(),
                    reason = "",
                    tier = feed.tier,
                    sourceRefs = sourceRefs,
                    firstDetectedAt = publishedMs,
                    lastUpdatedAt = publishedMs,
                ),
            )
            if (out.size >= feed.maxItems) break
        }
        return out
    }

    private fun extractTag(block: String, tag: String): String {
        val escaped = Regex.escape(tag)
        val regex = Regex("""<$escaped(?:\s[^>]*)?>(.*?)</$escaped>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        return regex.find(block)?.groupValues?.get(1).orEmpty()
    }

    private fun extractAtomLink(block: String): String {
        // Prefer rel="alternate" link when present
        val altRegex = Regex("""<link\b[^>]*rel=["']alternate["'][^>]*href=["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
        altRegex.find(block)?.groupValues?.get(1)?.let { return unescapeEntities(it) }
        val altRev = Regex("""<link\b[^>]*href=["']([^"']+)["'][^>]*rel=["']alternate["'][^>]*>""", RegexOption.IGNORE_CASE)
        altRev.find(block)?.groupValues?.get(1)?.let { return unescapeEntities(it) }
        return ATOM_LINK_REGEX.find(block)?.groupValues?.get(1)?.let(::unescapeEntities).orEmpty()
    }

    private fun extractImageUrl(block: String, htmlBody: String): String {
        MEDIA_URL_REGEX.find(block)?.groupValues?.get(1)?.let { return unescapeEntities(it) }
        IMG_SRC_REGEX.find(htmlBody)?.groupValues?.get(1)?.let { return unescapeEntities(it) }
        return ""
    }

    fun cleanText(raw: String): String {
        if (raw.isBlank()) return ""
        val noCdata = CDATA_REGEX.replace(raw) { it.groupValues[1] }
        val unescapedOnce = unescapeEntities(noCdata)
        val stripped = HTML_TAG_REGEX.replace(unescapedOnce, " ")
        return unescapeEntities(stripped).replace(WHITESPACE_REGEX, " ").trim()
    }

    fun unescapeEntities(input: String): String {
        if (!input.contains('&')) return input
        var s = input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#39;", "'")
            .replace("&#039;", "'")
            .replace("&nbsp;", " ")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace("&rsquo;", "’")
            .replace("&lsquo;", "‘")
            .replace("&rdquo;", "”")
            .replace("&ldquo;", "“")
            .replace("&hellip;", "…")
        s = NUMERIC_ENTITY_REGEX.replace(s) { m ->
            val raw = m.groupValues[1]
            val code = if (raw.startsWith("x", ignoreCase = true)) {
                raw.substring(1).toIntOrNull(16)
            } else {
                raw.toIntOrNull(10)
            }
            if (code != null && code in 32..0x10FFFF) code.toChar().toString() else m.value
        }
        return s
    }

    fun normalizeDateToIso(raw: String): String {
        val trimmed = raw.trim()
        val isoPrefix = Regex("""^(\d{4}-\d{2}-\d{2})""").find(trimmed)?.groupValues?.get(1)
        if (isoPrefix != null) return isoPrefix

        for (pattern in RFC822_FORMATS) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(trimmed)
            }.getOrNull()
            if (parsed != null) {
                return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsed)
            }
        }
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
    }

    fun parseTimestampMs(raw: String): Long? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        val isoFormats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd",
        )
        for (pattern in isoFormats) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(trimmed)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        for (pattern in RFC822_FORMATS) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(trimmed)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun buildStableId(feedKey: String, url: String, title: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$feedKey|$url|$title".toByteArray(Charsets.UTF_8))
        val hex = digest.take(6).joinToString("") { "%02x".format(it) }
        return "rss-$feedKey-$hex"
    }
}
