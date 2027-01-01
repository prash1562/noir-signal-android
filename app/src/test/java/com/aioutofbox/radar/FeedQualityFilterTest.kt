package com.aioutofbox.radar

import com.aioutofbox.radar.domain.engine.FeedQualityFilter
import com.aioutofbox.radar.domain.model.Story
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedQualityFilterTest {

    @Test
    fun rejectsZeroLikeAndAmateurHuggingFaceModels() {
        assertFalse(FeedQualityFilter.isQualityHfModel("randomuser/my-test-model", 0, 12, "text-generation", true))
        assertFalse(FeedQualityFilter.isQualityHfModel("randomuser/llama-checkpoint-1000", 2, 40, "text-generation", true))
        assertFalse(FeedQualityFilter.isQualityHfModel("randomuser/untitled-lora", 8, 90, null, false))
        assertFalse(FeedQualityFilter.isQualityHfModel("randomuser/empty-repo", 20, 600, null, false))

        assertTrue(FeedQualityFilter.isQualityHfModel("Qwen/Qwen3-32B", 12, 320, "text-generation", true))
        assertTrue(FeedQualityFilter.isQualityHfModel("indie-lab/vision-pro", 48, 2_400, "image-text-to-text", true))
        assertTrue(FeedQualityFilter.isQualityHfModel("indie-lab/cool-gguf", 4, 2_200, "text-generation", true))
    }

    @Test
    fun rejectsLowStarAndAmateurGitHubRepos() {
        assertFalse(FeedQualityFilter.isQualityGitHubRepo("user/ai-chatbot-tutorial", "My first AI chatbot tutorial", 12, 2))
        assertFalse(FeedQualityFilter.isQualityGitHubRepo("user/serious-agent", "Solid production agent framework", 30, 5))
        assertFalse(FeedQualityFilter.isQualityGitHubRepo("user/no-desc-repo", "", 110, 20))
        assertFalse(FeedQualityFilter.isQualityGitHubRepo("user/awesome-ai-notes", "Curated list of AI study notes and links", 150, 30))

        assertTrue(FeedQualityFilter.isQualityGitHubRepo("acme/fast-mcp-server", "High-throughput MCP runtime with streaming tool routing.", 140, 24))
        assertTrue(FeedQualityFilter.isQualityGitHubRepo("acme/viral-inference", "Zero-copy speculative decoding engine in Rust.", 320, 6))
    }

    @Test
    fun rejectsLowTractionCommunityPostsAndRespectsSavedStories() {
        assertFalse(FeedQualityFilter.isQualityHnStory(points = 2, comments = 0))
        assertTrue(FeedQualityFilter.isQualityHnStory(points = 25, comments = 4))
        assertFalse(FeedQualityFilter.isQualityDevToArticle("My first AI agent for beginners", 12))
        assertTrue(FeedQualityFilter.isQualityDevToArticle("Structured outputs in production", 28))
        assertFalse(FeedQualityFilter.isQualityRedditPost("Question | Help: what laptop for LLM?", "Question | Help", 8, 3))
        assertTrue(FeedQualityFilter.isQualityRedditPost("New quantization benchmark on RTX 4090", "Benchmark", 85, 22))
        assertFalse(FeedQualityFilter.isQualityPaper(upvotes = 1, hasGithubRepo = false))
        assertTrue(FeedQualityFilter.isQualityPaper(upvotes = 1, hasGithubRepo = true))

        val savedJunk = Story(
            id = "hf-user/test",
            title = "user/test",
            source = "huggingface",
            publisher = "Hugging Face · ♥ 0",
            date = "2026-12-27",
            metaStat = "♥ 0 · DL 3",
            summary = "Open weights",
            isSaved = true,
        )
        assertTrue("Saved items must never be hidden", FeedQualityFilter.isHighSignal(savedJunk))
    }
}
