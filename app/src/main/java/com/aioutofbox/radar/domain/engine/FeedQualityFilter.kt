package com.aioutofbox.radar.domain.engine

import com.aioutofbox.radar.domain.model.Story
import java.util.Locale

/**
 * Pure Kotlin signal-quality gate preventing amateur, empty, test, and low-traction
 * Hugging Face models, GitHub repositories, and community posts from entering or
 * cluttering the NOIR SIGNAL feed.
 */
object FeedQualityFilter {

    const val MIN_GH_STARS = 75
    const val MIN_GH_FORKS = 8
    const val MIN_GH_VIRAL_STARS = 200
    const val MIN_GH_NO_DESC_STARS = 500

    const val MIN_HF_LIKES = 15
    const val MIN_HF_DOWNLOADS = 500L
    const val MIN_HF_TRUSTED_LIKES = 5
    const val MIN_HF_TRUSTED_DOWNLOADS = 100L
    const val MIN_HF_EMPTY_META_LIKES = 40
    const val MIN_HF_EMPTY_META_DOWNLOADS = 1_500L

    const val MIN_PAPER_UPVOTES = 5
    const val MIN_HN_POINTS = 15
    const val MIN_HN_COMMENTS = 8
    const val MIN_DEV_REACTIONS = 10
    const val MIN_REDDIT_UPS = 30
    const val MIN_REDDIT_COMMENTS = 15

    private val TRUSTED_HF_ORGS = setOf(
        "openai", "google", "meta-llama", "qwen", "deepseek-ai", "mistralai",
        "anthropic", "nvidia", "microsoft", "stabilityai", "black-forest-labs",
        "allenai", "bytedance", "zai-org", "thudm", "cohere", "01-ai",
        "minimaxai", "tencent", "alibaba", "baai", "xai-org", "huggingface",
        "ibm-granite", "apple", "moonshotai", "stepfun-ai", "baichuan-inc",
    )

    private val HF_JUNK_NAME_REGEX = Regex(
        """(?i)(?:^|[-_/])(test|testing|debug|temp|tmp|draft|untitled|my[-_]?model|lora[-_]?test|checkpoint[-_]?\d+|epoch[-_]?\d+|copy[-_]?of|clone[-_]?of|sandbox|sample|demo[-_]?test|gguf[-_]?test|experiment\d*|merge[-_]?test|finetune[-_]?test|practice|trash|delete[-_]?me)(?:$|[-_/])""",
    )

    private val GH_AMATEUR_NAME_REGEX = Regex(
        """(?i)(?:^|[-_/])(awesome|homework|assignment|bootcamp|tutorial|cheatsheet|cheat[-_]?sheet|my[-_]?first|learning|study|notes|playground|hello[-_]?world|test[-_]?repo|demo[-_]?app|interview|leetcode|roadmap|practice|starter[-_]?kit|coursework|capstone|mini[-_]?project)(?:$|[-_/])""",
    )

    private val DEV_AMATEUR_REGEX = Regex(
        """(?i)\b(for beginners|day\s+\d+\s+of|my first\s+(?:ai|llm|agent|chatbot|rag)|learn\s+ai\s+in\s+\d+|101\s+guide|hello world)\b""",
    )

    private val REDDIT_HELP_REGEX = Regex(
        """(?i)(?:question\s*\|\s*help|\bhelp me\b|\bbeginner\b|\bnewbie\b|\bnoob\b|\bwhat laptop\b|\bwhich gpu should i buy\b|\bcan my pc run\b)""",
    )

    private val REGEX_STARS = Regex("""★\s*([\d,]+)""")
    private val REGEX_FORKS = Regex("""Forks\s*([\d,]+)""", RegexOption.IGNORE_CASE)
    private val REGEX_LIKES = Regex("""♥\s*([\d,]+)""")
    private val REGEX_DOWNLOADS = Regex("""DL\s*([\d,]+)""", RegexOption.IGNORE_CASE)
    private val REGEX_POINTS = Regex("""▲\s*([\d,]+)""")
    private val REGEX_COMMENTS = Regex("""([\d,]+)\s*(?:comments|replies)""", RegexOption.IGNORE_CASE)

    fun isQualityGitHubRepo(
        fullName: String,
        description: String?,
        stars: Int,
        forks: Int,
    ): Boolean {
        val cleanName = fullName.trim()
        if (cleanName.isBlank()) return false
        val hasTraction = (stars >= MIN_GH_STARS && forks >= MIN_GH_FORKS) || stars >= MIN_GH_VIRAL_STARS
        if (!hasTraction) return false
        val desc = description?.trim().orEmpty()
        if (desc.length < 15 && stars < MIN_GH_NO_DESC_STARS) return false
        if (stars < 400 && GH_AMATEUR_NAME_REGEX.containsMatchIn(cleanName)) return false
        return true
    }

    fun isQualityHfModel(
        modelId: String,
        likes: Int,
        downloads: Long,
        pipelineTag: String?,
        hasSafetensors: Boolean,
    ): Boolean {
        val cleanId = modelId.trim()
        if (cleanId.isBlank()) return false
        val org = cleanId.substringBefore('/', missingDelimiterValue = "").lowercase(Locale.US)
        val isTrusted = org in TRUSTED_HF_ORGS

        if (HF_JUNK_NAME_REGEX.containsMatchIn(cleanId) && likes < 100) return false

        val passesTraction = if (isTrusted) {
            likes >= MIN_HF_TRUSTED_LIKES || downloads >= MIN_HF_TRUSTED_DOWNLOADS
        } else {
            likes >= MIN_HF_LIKES || downloads >= MIN_HF_DOWNLOADS
        }
        if (!passesTraction) return false

        // Reject bare empty repos that lack both task tag and model weights metadata unless very popular
        val hasMetadata = !pipelineTag.isNullOrBlank() || hasSafetensors
        if (!hasMetadata && !isTrusted && likes < MIN_HF_EMPTY_META_LIKES && downloads < MIN_HF_EMPTY_META_DOWNLOADS) {
            return false
        }
        return true
    }

    fun isQualityPaper(upvotes: Int, hasGithubRepo: Boolean): Boolean =
        upvotes >= MIN_PAPER_UPVOTES || hasGithubRepo

    fun isQualityHnStory(points: Int, comments: Int): Boolean =
        points >= MIN_HN_POINTS || comments >= MIN_HN_COMMENTS

    fun isQualityDevToArticle(title: String, reactions: Int): Boolean {
        if (reactions < MIN_DEV_REACTIONS) return false
        if (reactions < 50 && DEV_AMATEUR_REGEX.containsMatchIn(title)) return false
        return true
    }

    fun isQualityRedditPost(title: String, flair: String?, ups: Int, numComments: Int): Boolean {
        val passesTraction = ups >= MIN_REDDIT_UPS || numComments >= MIN_REDDIT_COMMENTS
        if (!passesTraction) return false
        if (ups < 100 && REDDIT_HELP_REGEX.containsMatchIn("${flair.orEmpty()} $title")) return false
        return true
    }

    /**
     * Retroactive quality check for stories already persisted in Room so amateur items
     * cached by earlier versions are filtered out immediately without touching saved stories.
     */
    fun isHighSignal(story: Story): Boolean {
        if (story.isSaved) return true
        // Preserve curated official seed/launch items (non-API ids like `gh-123` / `hf-org/name`)
        val id = story.id
        return when {
            story.source == "github" && id.startsWith("gh-") -> {
                val meta = "${story.publisher} ${story.metaStat}"
                val stars = extractInt(meta, REGEX_STARS) ?: 0
                val forks = extractInt(meta, REGEX_FORKS) ?: 0
                val desc = if (story.summary.startsWith("No repository description provided")) "" else story.summary
                isQualityGitHubRepo(story.title, desc, stars, forks)
            }
            story.source == "huggingface" && id.startsWith("hf-") -> {
                val meta = "${story.publisher} ${story.metaStat}"
                val likes = extractInt(meta, REGEX_LIKES) ?: 0
                val downloads = extractLong(meta, REGEX_DOWNLOADS) ?: 0L
                val hasMeta = story.summary.contains("Task:") || story.summary.contains("params")
                isQualityHfModel(story.title, likes, downloads, if (hasMeta) "ok" else null, hasMeta)
            }
            story.source == "papers" && id.startsWith("ppr-") -> {
                val upvotes = extractInt("${story.publisher} ${story.metaStat}", REGEX_POINTS) ?: 0
                val hasCode = story.metaStat.contains("Code linked", ignoreCase = true)
                isQualityPaper(upvotes, hasCode)
            }
            id.startsWith("hn-") -> {
                val pts = extractInt(story.metaStat, REGEX_POINTS) ?: 0
                val comments = extractInt(story.metaStat, REGEX_COMMENTS) ?: 0
                isQualityHnStory(pts, comments)
            }
            id.startsWith("dev-") -> {
                val reactions = extractInt(story.metaStat, REGEX_LIKES) ?: 0
                isQualityDevToArticle(story.title, reactions)
            }
            id.startsWith("rd-") -> {
                val ups = extractInt("${story.publisher} ${story.metaStat}", REGEX_POINTS) ?: 0
                val comments = extractInt(story.metaStat, REGEX_COMMENTS) ?: 0
                isQualityRedditPost(story.title, story.metaStat, ups, comments)
            }
            else -> true
        }
    }

    private fun extractInt(text: String, regex: Regex): Int? =
        regex.find(text)?.groupValues?.getOrNull(1)?.replace(",", "")?.toIntOrNull()

    private fun extractLong(text: String, regex: Regex): Long? =
        regex.find(text)?.groupValues?.getOrNull(1)?.replace(",", "")?.toLongOrNull()
}
