package com.aioutofbox.radar

import com.aioutofbox.radar.domain.engine.SourceAuthenticityEngine
import com.aioutofbox.radar.domain.engine.SourceAuthenticityStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceAuthenticityEngineTest {

    @Test
    fun officialSourcesOverHttpsAreVerified() {
        val gh = SourceAuthenticityEngine.evaluateRaw(
            url = "https://github.com/ggml-org/llama.cpp",
            publisher = "GitHub · ★ 75,000",
            title = "ggml-org/llama.cpp",
        )
        assertEquals(SourceAuthenticityStatus.VERIFIED_OFFICIAL, gh.status)
        assertTrue(gh.isVerifiedSource)
        assertFalse(gh.isSponsored)

        val arxiv = SourceAuthenticityEngine.evaluateRaw(
            url = "https://arxiv.org/abs/2612.12345",
            publisher = "arXiv cs.AI",
        )
        assertEquals(SourceAuthenticityStatus.VERIFIED_OFFICIAL, arxiv.status)
        assertTrue(arxiv.isVerifiedSource)

        val sub = SourceAuthenticityEngine.evaluateRaw(
            url = "https://huggingface.co/blog/example",
            publisher = "Hugging Face Blog",
        )
        assertEquals(SourceAuthenticityStatus.VERIFIED_OFFICIAL, sub.status)
        assertTrue(sub.isVerifiedSource)
    }

    @Test
    fun lookalikeDomainsAndHttpLinksAreRejected() {
        val prefixSpoof = SourceAuthenticityEngine.evaluateRaw(
            url = "https://evil-github.com/repo",
            publisher = "GitHub",
        )
        assertEquals(SourceAuthenticityStatus.UNVERIFIED, prefixSpoof.status)
        assertFalse(prefixSpoof.isVerifiedSource)

        val suffixSpoof = SourceAuthenticityEngine.evaluateRaw(
            url = "https://github.com.attacker.net/repo",
            publisher = "GitHub",
        )
        assertEquals(SourceAuthenticityStatus.UNVERIFIED, suffixSpoof.status)
        assertFalse(suffixSpoof.isVerifiedSource)

        val insecure = SourceAuthenticityEngine.evaluateRaw(
            url = "http://github.com/org/repo",
            publisher = "GitHub",
        )
        assertEquals(SourceAuthenticityStatus.UNVERIFIED, insecure.status)
        assertFalse(insecure.isVerifiedSource)
    }

    @Test
    fun communityPlatformsAreVerifiedAsCommunity() {
        val hn = SourceAuthenticityEngine.evaluateRaw(
            url = "https://news.ycombinator.com/item?id=12345",
            publisher = "Hacker News",
        )
        assertEquals(SourceAuthenticityStatus.VERIFIED_COMMUNITY, hn.status)
        assertTrue(hn.isVerifiedSource)
        assertFalse(hn.isSponsored)
    }

    @Test
    fun sponsoredContentOverridesAllowlistedDomainVerification() {
        val sponsoredUrl = SourceAuthenticityEngine.evaluateRaw(
            url = "https://techcrunch.com/partner-content/some-ai-tool/",
            publisher = "TechCrunch AI",
            title = "How Acme Cloud Scales LLMs",
        )
        assertEquals(SourceAuthenticityStatus.SPONSORED, sponsoredUrl.status)
        assertTrue(sponsoredUrl.isSponsored)
        assertFalse(sponsoredUrl.isVerifiedSource)
        assertEquals("Sponsored article", sponsoredUrl.badgeLabel)

        val sponsoredQuery = SourceAuthenticityEngine.evaluateRaw(
            url = "https://dev.to/author/ai-guide?utm_source=sponsored",
            publisher = "DEV.to",
        )
        assertTrue(sponsoredQuery.isSponsored)
        assertFalse(sponsoredQuery.isVerifiedSource)

        val sponsoredPrefix = SourceAuthenticityEngine.evaluateRaw(
            url = "https://openai.com/news/something",
            publisher = "OpenAI Blog",
            title = "Sponsored: Try Our New GPU Cluster",
        )
        assertTrue(sponsoredPrefix.isSponsored)
        assertFalse(sponsoredPrefix.isVerifiedSource)

        val sponsoredPhrase = SourceAuthenticityEngine.evaluateRaw(
            url = "https://theverge.com/2026/12/25/test",
            publisher = "The Verge",
            summary = "This is a paid partnership with Acme AI.",
        )
        assertTrue(sponsoredPhrase.isSponsored)
        assertFalse(sponsoredPhrase.isVerifiedSource)
    }

    @Test
    fun editorialMentionOfSponsoredResearchDoesNotFalsePositive() {
        val legitimate = SourceAuthenticityEngine.evaluateRaw(
            url = "https://arxiv.org/abs/2612.99999",
            publisher = "arXiv cs.AI",
            title = "Evaluating Industry-Sponsored Benchmarks in LLMs",
            summary = "A peer-reviewed study measuring variance in datasets sponsored by hardware vendors.",
        )
        assertEquals(SourceAuthenticityStatus.VERIFIED_OFFICIAL, legitimate.status)
        assertTrue(legitimate.isVerifiedSource)
        assertFalse(legitimate.isSponsored)
    }
}
