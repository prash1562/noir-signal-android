package com.aioutofbox.radar.data.remote

data class ExtractedArticle(
    val title: String = "",
    val description: String = "",
    val ogImage: String = "",
    val author: String = "",
    val publishedDate: String = "",
    val leadParagraphs: List<String> = emptyList(),
)

data class ExtractedMarkdownBrief(
    val paragraphs: List<String> = emptyList(),
    val bullets: List<String> = emptyList(),
    val frontmatter: Map<String, String> = emptyMap(),
) {
    fun combinedIntro(maxChars: Int = 1400): String {
        if (paragraphs.isEmpty()) return ""
        val sb = StringBuilder()
        for (p in paragraphs) {
            if (sb.isNotEmpty()) {
                if (sb.length + 2 + p.length > maxChars) break
                sb.append("\n\n")
            }
            sb.append(p)
            if (sb.length >= maxChars) break
        }
        return ArticleExtractor.trimAtSentenceBoundary(sb.toString(), maxChars)
    }
}

/**
 * Lightweight, pure-Kotlin HTML & Markdown extractor for brief-to-moderate editorial summaries
 * (web articles, GitHub READMEs, Hugging Face model cards, and DEV.to posts).
 * Never executes JS; strips scripts/styles/navigation/badges/code blocks safely.
 */
object ArticleExtractor {

    private val REMOVE_BLOCKS_REGEX = Regex(
        """<(script|style|noscript|svg|nav|header|footer|aside|form|button|figure|figcaption)\b[^>]*>.*?</\1>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
    )
    private val META_TAG_REGEX = Regex("""<meta\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val TITLE_REGEX = Regex("""<title\b[^>]*>(.*?)</title>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val PARAGRAPH_REGEX = Regex("""<p\b[^>]*>(.*?)</p>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val ATTR_REGEX = Regex("""([a-zA-Z0-9:_-]+)\s*=\s*["']([^"']*)["']""")
    private val YAML_FRONTMATTER_REGEX = Regex("""\A---\s*\r?\n([\s\S]*?)\r?\n---\s*(?:\r?\n|$)""")
    private val HTML_COMMENT_REGEX = Regex("""<!--[\s\S]*?-->""")
    private val FENCED_CODE_REGEX = Regex("""```[\s\S]*?```|~~~[\s\S]*?~~~""")
    private val HTML_TAG_REGEX = Regex("""<[^>]+>""")
    private val MD_IMAGE_LINK_REGEX = Regex("""\[!\[[^\]]*]\([^)]*\)]\([^)]*\)""")
    private val MD_IMAGE_REGEX = Regex("""!\[[^\]]*]\([^)]*\)""")
    private val MD_LINK_REGEX = Regex("""\[([^\]]+)]\([^)]*\)""")
    private val MD_REF_LINK_REGEX = Regex("""\[([^\]]+)]\[[^\]]*]""")
    private val MD_REF_DEF_REGEX = Regex("""(?m)^\s*\[[^\]]+]:\s*\S+.*$""")
    private val MD_BULLET_REGEX = Regex("""^\s*(?:[-*+]|\d+\.)\s+(.+)$""")
    private val MD_HEADING_REGEX = Regex("""^\s*#+\s+""")
    private val MD_TABLE_ROW_REGEX = Regex("""^\s*\|.*\|\s*$""")
    private val MD_HR_REGEX = Regex("""^\s*[-*_]{3,}\s*$""")
    private val INLINE_FMT_REGEX = Regex("""[*_`~]+""")
    private val MULTI_SPACE_REGEX = Regex("""[ \t]+""")

    private val BOILERPLATE_HINTS = listOf(
        "cookie", "subscribe", "newsletter", "sign up", "all rights reserved",
        "javascript is disabled", "terms of service", "privacy policy",
        "accept all", "manage preferences", "follow us on", "share this article",
        "click here to", "read our full", "sponsored by", "table of contents",
    )

    private val README_NOISE_HINTS = listOf(
        "star history", "shields.io", "badge", "citation", "bibtex",
        "copyright", "all rights reserved", "buy me a coffee", "discord server",
        "follow us on twitter", "follow us on x", "join our slack",
    )

    fun extract(html: String): ExtractedArticle {
        if (html.isBlank()) return ExtractedArticle()
        val metas = mutableMapOf<String, String>()
        for (match in META_TAG_REGEX.findAll(html.take(48_000))) {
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
                p.length in 55..950 &&
                    BOILERPLATE_HINTS.none { hint -> p.contains(hint, ignoreCase = true) } &&
                    !p.startsWith("http://") && !p.startsWith("https://")
            }
            .distinct()
            .take(6)
            .toList()

        return ExtractedArticle(
            title = title.take(180),
            description = description.take(500),
            ogImage = ogImage,
            author = author,
            publishedDate = publishedDate,
            leadParagraphs = paragraphs,
        )
    }

    /**
     * Parses a GitHub README, Hugging Face model card, or DEV.to markdown body into clean
     * brief-to-moderate prose paragraphs, feature bullets, and optional YAML frontmatter metadata.
     */
    fun extractMarkdownBrief(
        markdown: String,
        maxParagraphs: Int = 4,
        maxBullets: Int = 5,
        maxChars: Int = 1500,
    ): ExtractedMarkdownBrief {
        if (markdown.isBlank()) return ExtractedMarkdownBrief()

        val frontmatter = LinkedHashMap<String, String>()
        var body = markdown.replace("\r\n", "\n")
        val fmMatch = YAML_FRONTMATTER_REGEX.find(body)
        if (fmMatch != null) {
            parseSimpleYamlFrontmatter(fmMatch.groupValues[1], frontmatter)
            body = body.substring(fmMatch.range.last + 1)
        }

        // Remove HTML comments, code blocks, linked badges, images, ref definitions
        body = HTML_COMMENT_REGEX.replace(body, "\n")
        body = FENCED_CODE_REGEX.replace(body, "\n")
        body = MD_IMAGE_LINK_REGEX.replace(body, "")
        body = MD_IMAGE_REGEX.replace(body, "")
        body = MD_REF_DEF_REGEX.replace(body, "")

        val paragraphs = ArrayList<String>()
        val bullets = ArrayList<String>()
        val paraBuf = StringBuilder()
        var totalParaChars = 0

        fun flushPara() {
            if (paraBuf.isEmpty()) return
            val cleaned = cleanMarkdownInline(paraBuf.toString())
            paraBuf.clear()
            if (cleaned.length < 48) return
            if (README_NOISE_HINTS.any { cleaned.contains(it, ignoreCase = true) }) return
            if (BOILERPLATE_HINTS.any { cleaned.contains(it, ignoreCase = true) }) return
            if (paragraphs.size < maxParagraphs && totalParaChars < maxChars) {
                val clipped = trimAtSentenceBoundary(cleaned, 560)
                if (paragraphs.none { it.equals(clipped, ignoreCase = true) }) {
                    paragraphs.add(clipped)
                    totalParaChars += clipped.length
                }
            }
        }

        for (rawLine in body.lineSequence()) {
            val line = rawLine.trim()
            if (line.isBlank() || MD_HR_REGEX.matches(line) || MD_TABLE_ROW_REGEX.matches(line)) {
                flushPara()
                continue
            }
            if (MD_HEADING_REGEX.containsMatchIn(line)) {
                flushPara()
                continue
            }
            // Skip pure HTML wrapper/badge lines
            val withoutTags = HTML_TAG_REGEX.replace(line, " ").trim()
            if (withoutTags.isBlank()) {
                flushPara()
                continue
            }
            val bulletMatch = MD_BULLET_REGEX.find(line)
            if (bulletMatch != null) {
                flushPara()
                val cleanedBullet = cleanMarkdownInline(bulletMatch.groupValues[1])
                if (
                    bullets.size < maxBullets &&
                    cleanedBullet.length in 24..220 &&
                    README_NOISE_HINTS.none { cleanedBullet.contains(it, ignoreCase = true) } &&
                    !cleanedBullet.startsWith("http") &&
                    bullets.none { it.equals(cleanedBullet, ignoreCase = true) }
                ) {
                    bullets.add(cleanedBullet)
                }
                continue
            }
            // Skip lines that are just bare URLs or badge separators
            if (withoutTags.startsWith("http://") || withoutTags.startsWith("https://")) {
                flushPara()
                continue
            }
            if (withoutTags.count { it == '|' } >= 2 && withoutTags.length < 120) {
                flushPara()
                continue
            }
            if (paraBuf.isNotEmpty()) paraBuf.append(' ')
            paraBuf.append(withoutTags)
            if (paragraphs.size >= maxParagraphs && bullets.size >= maxBullets) break
        }
        flushPara()

        return ExtractedMarkdownBrief(
            paragraphs = paragraphs,
            bullets = bullets,
            frontmatter = frontmatter,
        )
    }

    private fun parseSimpleYamlFrontmatter(yaml: String, out: MutableMap<String, String>) {
        var activeListKey: String? = null
        val listItems = mutableListOf<String>()
        fun flushList() {
            if (activeListKey != null && listItems.isNotEmpty() && activeListKey !in out) {
                out[activeListKey!!] = listItems.take(5).joinToString(", ")
            }
            activeListKey = null
            listItems.clear()
        }
        for (rawLine in yaml.lineSequence()) {
            if (rawLine.isBlank() || rawLine.trimStart().startsWith('#')) continue
            val isIndentedList = rawLine.startsWith(" ") && rawLine.trimStart().startsWith("-")
            if (isIndentedList && activeListKey != null) {
                val item = rawLine.trimStart().removePrefix("-").trim().trim('"', '\'')
                if (item.isNotBlank() && item.length <= 64) listItems.add(item)
                continue
            }
            flushList()
            val idx = rawLine.indexOf(':')
            if (idx <= 0 || rawLine.startsWith(" ")) continue
            val key = rawLine.substring(0, idx).trim().lowercase()
            val value = rawLine.substring(idx + 1).trim().trim('"', '\'')
            if (key in setOf("license", "base_model", "pipeline_tag", "library_name", "datasets", "language", "model_name")) {
                if (value.isBlank()) {
                    activeListKey = key
                } else if (!value.startsWith("[")) {
                    out[key] = value.take(90)
                } else {
                    val inner = value.removePrefix("[").removeSuffix("]")
                        .split(',')
                        .map { it.trim().trim('"', '\'') }
                        .filter { it.isNotBlank() }
                        .take(5)
                        .joinToString(", ")
                    if (inner.isNotBlank()) out[key] = inner.take(90)
                }
            }
        }
        flushList()
    }

    private fun cleanMarkdownInline(text: String): String {
        var s = MD_LINK_REGEX.replace(text, "$1")
        s = MD_REF_LINK_REGEX.replace(s, "$1")
        s = HTML_TAG_REGEX.replace(s, " ")
        s = INLINE_FMT_REGEX.replace(s, "")
        s = s.replace("> ", "").trimStart('>').trim()
        s = RssFeedEngine.unescapeEntities(s)
        return MULTI_SPACE_REGEX.replace(s, " ").trim()
    }

    /**
     * Strips markdown formatting to extract crisp plain-text lead paragraphs from DEV.to bodies.
     */
    fun extractMarkdownExcerpt(markdown: String, maxChars: Int = 1400): String {
        val brief = extractMarkdownBrief(markdown, maxParagraphs = 4, maxBullets = 0, maxChars = maxChars)
        val combined = brief.combinedIntro(maxChars)
        if (combined.isNotBlank()) return combined
        if (markdown.isBlank()) return ""
        return trimAtSentenceBoundary(
            markdown
                .replace(FENCED_CODE_REGEX, " ")
                .replace(MD_IMAGE_REGEX, " ")
                .replace(MD_LINK_REGEX, "$1")
                .replace(Regex("""(?m)^#+\s+.*$"""), " ")
                .replace(INLINE_FMT_REGEX, "")
                .replace(Regex("""\s+"""), " ")
                .trim(),
            maxChars,
        )
    }

    /**
     * Trims long text cleanly at the last sentence boundary before [maxChars] when possible.
     */
    fun trimAtSentenceBoundary(text: String, maxChars: Int): String {
        val clean = text.trim()
        if (clean.length <= maxChars) return clean
        val slice = clean.substring(0, maxChars)
        val lastPeriod = maxOf(slice.lastIndexOf(". "), slice.lastIndexOf("! "), slice.lastIndexOf("? "))
        return if (lastPeriod >= maxChars / 2) {
            slice.substring(0, lastPeriod + 1).trim()
        } else {
            val lastSpace = slice.lastIndexOf(' ')
            if (lastSpace >= maxChars / 2) "${slice.substring(0, lastSpace).trim()}…"
            else "${slice.trim()}…"
        }
    }

    /**
     * Returns true when [detail] provides substantial new context beyond the short card [summary].
     */
    fun isDistinctFromSummary(detail: String, summary: String): Boolean {
        val d = detail.trim()
        if (d.isBlank()) return false
        val s = summary.trim()
        if (s.isBlank()) return true
        val normD = d.lowercase().replace(Regex("""[^a-z0-9]+"""), " ").trim()
        val normS = s.lowercase().replace(Regex("""[^a-z0-9]+"""), " ").trim()
        if (normD == normS) return false
        if (normS.length >= 24 && normD.startsWith(normS) && normD.length < normS.length + 40) return false
        if (normD.length >= normS.length + 55) return true
        return !normS.contains(normD)
    }
}
