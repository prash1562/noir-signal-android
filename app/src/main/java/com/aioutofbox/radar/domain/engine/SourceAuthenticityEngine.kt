package com.aioutofbox.radar.domain.engine

import com.aioutofbox.radar.domain.model.Story
import java.net.URI
import java.util.Locale

enum class SourceAuthenticityStatus {
    /** Official primary source (AI labs, GitHub, Hugging Face, arXiv, top tech publications) over HTTPS. */
    VERIFIED_OFFICIAL,

    /** Established community platform (Hacker News, DEV.to, Reddit) over HTTPS. */
    VERIFIED_COMMUNITY,

    /** Promotional, paid, advertorial, or affiliate content — overrides domain verification. */
    SPONSORED,

    /** Unknown domain, lookalike host, or insecure (non-HTTPS) link. */
    UNVERIFIED,
}

data class SourceAuthenticityResult(
    val status: SourceAuthenticityStatus,
    val isVerifiedSource: Boolean,
    val isSponsored: Boolean,
    val domain: String,
    val badgeLabel: String,
    val reason: String,
)

/**
 * Pure-Kotlin authenticity & sponsorship verification engine for intelligence sources.
 * Verification applies strictly to the **source / publisher domain**, never to the article headline.
 * Sponsored or promotional disclosures ALWAYS take precedence over allowlisted domains.
 */
object SourceAuthenticityEngine {

    private val OFFICIAL_DOMAINS: Set<String> = setOf(
        "github.com",
        "huggingface.co",
        "openai.com",
        "deepmind.google",
        "ai.google",
        "blog.google",
        "anthropic.com",
        "meta.com",
        "ai.meta.com",
        "mistral.ai",
        "x.ai",
        "arxiv.org",
        "rss.arxiv.org",
        "nvidia.com",
        "microsoft.com",
        "research.microsoft.com",
        "simonwillison.net",
        "arstechnica.com",
        "techcrunch.com",
        "theverge.com",
        "wired.com",
        "technologyreview.com",
        "nature.com",
        "science.org",
        "openreview.net",
        "llama.com",
        "stability.ai",
        "cohere.com",
        "perplexity.ai",
        "marktechpost.com",
        "testingcatalog.com",
        "the-decoder.com",
        "venturebeat.com",
        "blogs.nvidia.com",
        "aws.amazon.com",
    )

    private val COMMUNITY_DOMAINS: Set<String> = setOf(
        "news.ycombinator.com",
        "dev.to",
        "reddit.com",
    )

    private val SPONSORED_PATH_HINTS: List<String> = listOf(
        "/sponsored/",
        "/sponsor/",
        "/partner-content/",
        "/partnercontent/",
        "/branded-content/",
        "/brandedcontent/",
        "/advertorial/",
        "/promoted/",
        "/native-ad/",
        "/paid-post/",
        "/paid-content/",
        "/sponsor-content/",
    )

    private val SPONSORED_QUERY_REGEX = Regex(
        """(?:^|&)(?:utm_source=sponsored|utm_medium=(?:cpc|ppc|paid|paid-social|affiliate|sponsored)|sponsored=(?:1|true|yes)|is_sponsored=(?:1|true)|ref=sponsor(?:ed)?|aff_id=)""",
        RegexOption.IGNORE_CASE,
    )

    private val SPONSORED_PREFIX_REGEX = Regex(
        """^\s*[\[\(]?\s*(?:sponsored|advertisement|advertorial|promoted|partner\s+content|paid\s+post|paid\s+content|ad)\s*[\]\):\-|]""",
        RegexOption.IGNORE_CASE,
    )

    private val SPONSORED_PHRASE_REGEX = Regex(
        """\b(?:sponsored\s+(?:post|article|story|content|feature)|(?:this|our)\s+(?:post|article|story|guide|piece)\s+(?:is|was)\s+sponsored\s+by|sponsored\s+by\s*:|paid\s+(?:partnership|promotion|post|article|content)|in\s+partnership\s+with|partner\s+content|branded\s+content|advertorial|presented\s+by|brought\s+to\s+you\s+by|affiliate\s+(?:links?|disclosure|post)|#sponsored|#ad)\b""",
        RegexOption.IGNORE_CASE,
    )

    private val SPONSORED_TAGS: Set<String> = setOf(
        "sponsored", "sponsor", "ad", "advertisement", "advertorial", "promoted", "partner content", "paid",
    )

    fun evaluate(story: Story): SourceAuthenticityResult = evaluateRaw(
        url = story.url,
        publisher = story.publisher,
        title = story.title,
        summary = story.summary,
        tags = story.tags,
        verificationStatus = story.verificationStatus,
    )

    fun evaluateRaw(
        url: String,
        publisher: String,
        title: String = "",
        summary: String = "",
        tags: List<String> = emptyList(),
        verificationStatus: String = "",
    ): SourceAuthenticityResult {
        val parsed = parseHttpsUri(url)
        val domain = parsed?.host?.lowercase(Locale.US)?.removePrefix("www.") ?: ""
        val path = parsed?.path?.lowercase(Locale.US).orEmpty().let { if (it.isNotEmpty() && !it.endsWith('/')) "$it/" else it }
        val query = parsed?.rawQuery?.lowercase(Locale.US).orEmpty()

        // 1. Sponsorship check ALWAYS wins — even on allowlisted domains
        val sponsorReason = detectSponsorship(path, query, publisher, title, summary, tags, verificationStatus)
        if (sponsorReason != null) {
            return SourceAuthenticityResult(
                status = SourceAuthenticityStatus.SPONSORED,
                isVerifiedSource = false,
                isSponsored = true,
                domain = domain,
                badgeLabel = "Sponsored article",
                reason = sponsorReason,
            )
        }

        // 2. Non-HTTPS or invalid URL cannot be verified
        if (parsed == null || domain.isBlank()) {
            return SourceAuthenticityResult(
                status = SourceAuthenticityStatus.UNVERIFIED,
                isVerifiedSource = false,
                isSponsored = false,
                domain = "",
                badgeLabel = "Unverified source",
                reason = if (url.startsWith("http://", ignoreCase = true)) {
                    "Insecure HTTP link (HTTPS required)"
                } else {
                    "Source URL could not be verified"
                },
            )
        }

        // 3. Exact or subdomain suffix match on allowlists (blocks evil-github.com and github.com.evil.net)
        val matchedOfficial = OFFICIAL_DOMAINS.firstOrNull { domain == it || domain.endsWith(".$it") }
        if (matchedOfficial != null) {
            return SourceAuthenticityResult(
                status = SourceAuthenticityStatus.VERIFIED_OFFICIAL,
                isVerifiedSource = true,
                isSponsored = false,
                domain = domain,
                badgeLabel = "Verified source",
                reason = "Authenticated HTTPS domain ($matchedOfficial)",
            )
        }

        val matchedCommunity = COMMUNITY_DOMAINS.firstOrNull { domain == it || domain.endsWith(".$it") }
        if (matchedCommunity != null) {
            return SourceAuthenticityResult(
                status = SourceAuthenticityStatus.VERIFIED_COMMUNITY,
                isVerifiedSource = true,
                isSponsored = false,
                domain = domain,
                badgeLabel = "Verified platform",
                reason = "Authenticated community source ($matchedCommunity)",
            )
        }

        return SourceAuthenticityResult(
            status = SourceAuthenticityStatus.UNVERIFIED,
            isVerifiedSource = false,
            isSponsored = false,
            domain = domain,
            badgeLabel = "Unverified source",
            reason = "External domain not in verified source registry ($domain)",
        )
    }

    private fun detectSponsorship(
        pathLower: String,
        queryLower: String,
        publisher: String,
        title: String,
        summary: String,
        tags: List<String>,
        verificationStatus: String,
    ): String? {
        if (SPONSORED_PATH_HINTS.any { pathLower.contains(it) }) {
            return "Promotional URL path detected"
        }
        if (queryLower.isNotBlank() && SPONSORED_QUERY_REGEX.containsMatchIn(queryLower)) {
            return "Sponsored or affiliate tracking parameters detected"
        }
        if (tags.any { it.trim().lowercase(Locale.US) in SPONSORED_TAGS }) {
            return "Tagged as sponsored content"
        }
        if (verificationStatus.contains("sponsored", ignoreCase = true) ||
            verificationStatus.contains("promoted", ignoreCase = true)
        ) {
            return "Marked as sponsored by feed metadata"
        }
        if (SPONSORED_PREFIX_REGEX.containsMatchIn(title) || SPONSORED_PREFIX_REGEX.containsMatchIn(publisher)) {
            return "Explicit sponsored label detected"
        }
        if (SPONSORED_PHRASE_REGEX.containsMatchIn(publisher) ||
            SPONSORED_PHRASE_REGEX.containsMatchIn(title) ||
            SPONSORED_PHRASE_REGEX.containsMatchIn(summary)
        ) {
            return "Sponsorship disclosure detected in source metadata"
        }
        return null
    }

    private fun parseHttpsUri(raw: String): URI? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return null
        return runCatching {
            val u = URI(trimmed)
            if (u.scheme.equals("https", ignoreCase = true) && !u.host.isNullOrBlank()) u else null
        }.getOrNull()
    }
}
