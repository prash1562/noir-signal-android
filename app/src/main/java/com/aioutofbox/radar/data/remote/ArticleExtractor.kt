package com.aioutofbox.radar.data.remote

data class ExtractedArticle(
    val title: String = "",
    val description: String = "",
    val ogImage: String = "",
    val author: String = "",
    val publishedDate: String = "",
    val leadParagraphs: List<String> = emptyList(),
)

/**
 * Lightweight, pure-Kotlin HTML metadata + lead-paragraph extractor for generic blog/news articles.
 * Never executes JS; strips scripts/styles/navigation safely before pulling readable prose.
 */
object ArticleExtractor {

    private val REMOVE_BLOCKS_REGEX = Regex(
        """<(script|style|noscript|svg|nav|header|footer|aside|form)\b[^>]*>.*?</\1>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
    )
    private val META_TAG_REGEX = Regex("""<meta\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val TITLE_REGEX = Regex("""<title\b[^>]*>(.*?)</title>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val PARAGRAPH_REGEX = Regex("""<p\b[^>]*>(.*?)</p>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val ATTR_REGEX = Regex("""([a-zA-Z0-9:_-]+)\s*=\s*["']([^"']*)["']""")
    private val BOILERPLATE_HINTS = listOf(
        "cookie", "subscribe", "sign up", "all rights reserved", "javascript is disabled", "terms of service", "privacy policy",
    )

    fun extract(html: String): ExtractedArticle {
        if (html.isBlank()) return ExtractedArticle()
        val metas = mutableMapOf<String, String>()
        for (match in META_TAG_REGEX.findAll(html.take(40_000))) {
            val attrs = ATTR_REGEX.findAll(match.value)
                .associate { it.groupValues[1].lowercase() to RssFeedEngine.unescapeEntities(it.groupValues[2]).trim() }
            val key = (attrs["property"] ?: attrs["name"] ?: "").lowercase()
            val content = attrs["content"].orEmpty()
            if (key.isNotBlank() && content.isNotBlank() && key !in metas) {
                metas[key] = content
            }
        }

        val ogImage = listOf("og:image", "og:image:secure_url", "twitter:image", "twitter:image:src")
            .firstNotNullOfOrNull { k -> metas[k]?.takeIf { it.startsWith("https://") } }
            .orEmpty()

        val title = metas["og:title"]
            ?: metas["twitter:title"]
            ?: TITLE_REGEX.find(html.take(20_000))?.groupValues?.get(1)?.let(RssFeedEngine::cleanText)
            ?: ""

        val description = (metas["og:description"]
            ?: metas["description"]
            ?: metas["twitter:description"]
            ?: "").let(RssFeedEngine::cleanText)

        val author = (metas["article:author"] ?: metas["author"] ?: "").take(80)
        val rawDate = metas["article:published_time"] ?: metas["pubdate"] ?: metas["date"] ?: ""
        val publishedDate = if (rawDate.isNotBlank()) RssFeedEngine.normalizeDateToIso(rawDate) else ""

        val cleanedHtml = REMOVE_BLOCKS_REGEX.replace(html, " ")
        val paragraphs = PARAGRAPH_REGEX.findAll(cleanedHtml)
            .map { RssFeedEngine.cleanText(it.groupValues[1]) }
            .filter { p ->
                p.length in 70..700 &&
                    BOILERPLATE_HINTS.none { hint -> p.contains(hint, ignoreCase = true) }
            }
            .distinct()
            .take(3)
            .toList()

        return ExtractedArticle(
            title = title.take(180),
            description = description.take(400),
            ogImage = ogImage,
            author = author,
            publishedDate = publishedDate,
            leadParagraphs = paragraphs,
        )
    }

    /**
     * Strips markdown formatting to extract crisp plain-text lead paragraphs from DEV.to bodies.
     */
    fun extractMarkdownExcerpt(markdown: String, maxChars: Int = 460): String {
        if (markdown.isBlank()) return ""
        return markdown
            .replace(Regex("""```[\s\S]*?```"""), " ")
            .replace(Regex("""!\[[^]]*]\([^)]*\)"""), " ")
            .replace(Regex("""\[([^]]+)]\([^)]*\)"""), "$1")
            .replace(Regex("""(?m)^#+\s+.*$"""), " ")
            .replace(Regex("""[*_`>#~]+"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(maxChars)
    }
}
