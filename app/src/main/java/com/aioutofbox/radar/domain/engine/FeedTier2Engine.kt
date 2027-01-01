package com.aioutofbox.radar.domain.engine

import com.aioutofbox.radar.domain.model.Story
import java.util.Locale

/**
 * Tier 2 Editorial Feed System:
 * 1. Separates fresh unseen intelligence from scrolled-past (seen) and opened (read) stories
 *    so already-watched items never stay frozen at the top for 3–4 days.
 * 2. Boosts genuine major AI highlights (frontier model releases, benchmarks, pre-launch leaks)
 *    within the same recency window so major AI news never gets buried.
 * 3. Enforces strict slot-level source diversity (e.g. max 1 GitHub repo per 4 slots, never
 *    consecutive GitHub cards, and an unread major AI news/launch/paper story at slot #1).
 */
object FeedTier2Engine {

    const val MAX_SEEN_IDS = 250
    private const val FRESH_HIGHLIGHT_WINDOW_MS = 36L * 3_600_000L
    private const val RECENT_WINDOW_MS = 48L * 3_600_000L
    private const val GITHUB_MIN_GAP = 4
    private const val HF_MIN_GAP = 3

    private val MAJOR_HIGHLIGHT_REGEX = Regex(
        """(?i)\b(gpt[-\s]?[0-9]|claude\s*[0-9]|gemini\s*[0-9]|grok\s*[0-9]|deepseek|qwen\s*[0-9]|llama\s*[0-9]|mistral|o3|o4|superintelligence|reasoning\s+model|artificial\s+analysis|swe[-\s]?bench|gpqa|mmlu|benchmark|open[-\s]?weight|weights?\s+released|before\s+launch|breakthrough|api\s+release|frontier\s+model|openai|anthropic|deepmind|spacex|xai)\b""",
    )

    fun isMajorHighlight(story: Story): Boolean {
        if (story.breaking || story.status == "BREAKING") return true
        if (story.source == "launch" && story.tier == 1) return true
        return MAJOR_HIGHLIGHT_REGEX.containsMatchIn("${story.title} ${story.summary}")
    }

    /**
     * Computes a Tier 2 priority score inside the story's freshness tier (higher = shown earlier).
     */
    fun computeTier2Priority(
        story: Story,
        nowMs: Long = System.currentTimeMillis(),
        isSeen: Boolean = false,
    ): Double {
        val pubMs = StoryDeduplicator.effectivePublishedMs(story, nowMs)
        val ageHours = ((nowMs - pubMs).coerceAtLeast(0L)) / 3_600_000.0

        val recencyScore = when {
            ageHours <= 4.0 -> 100.0
            ageHours <= 12.0 -> 95.0
            ageHours <= 24.0 -> 88.0
            ageHours <= 48.0 -> 72.0
            ageHours <= 72.0 -> 46.0
            ageHours <= 120.0 -> 26.0
            else -> (18.0 - (ageHours - 120.0) / 24.0).coerceAtLeast(2.0)
        }

        val highlightBoost = if (ageHours <= FRESH_HIGHLIGHT_WINDOW_MS / 3_600_000.0 && isMajorHighlight(story)) 16.0 else 0.0
        val sourceBoost = when {
            story.source == "launch" && story.tier == 1 -> 12.0
            story.source == "news" && story.tier == 1 -> 8.0
            story.source == "news" -> 6.0
            story.source == "papers" -> 4.0
            story.source == "huggingface" -> 1.0
            else -> -4.0 // Prevent repo pushes from crowding out breaking AI news
        }
        val hotBonus = (story.hotScore.coerceIn(0, 100)) * 0.14
        val seenPenalty = if (isSeen) 18.0 else 0.0
        val readPenalty = if (story.isRead) 45.0 else 0.0

        return recencyScore + highlightBoost + sourceBoost + hotBonus - seenPenalty - readPenalty
    }

    /**
     * Composes the Tier 2 ordered feed:
     * - Bucket 0: Unread & Unseen
     * - Bucket 1: Unread & Previously Seen (scrolled past in an earlier session)
     * - Bucket 2: Already Read / Opened
     * Within each bucket, applies major-highlight weighting and strict slot quotas so
     * no single repo/source dominates the screen.
     */
    fun composeTier2Feed(
        stories: List<Story>,
        seenIds: Set<String> = emptySet(),
        nowMs: Long = System.currentTimeMillis(),
    ): List<Story> {
        if (stories.size <= 1) return stories

        val unique = stories.distinctBy { it.id }
        val scored = unique.map { story ->
            val seen = story.id in seenIds
            val bucket = when {
                story.isRead -> 2
                seen -> 1
                else -> 0
            }
            val pubMs = StoryDeduplicator.effectivePublishedMs(story, nowMs)
            val priority = computeTier2Priority(story, nowMs, isSeen = seen)
            Triple(story, bucket, priority to pubMs)
        }

        val ordered = scored.sortedWith(
            compareBy<Triple<Story, Int, Pair<Double, Long>>> { it.second }
                .thenByDescending { it.third.first }
                .thenByDescending { it.third.second },
        ).map { it.first }

        return applyTier2SlotQuotas(ordered, nowMs)
    }

    /**
     * Enforces balanced editorial pacing:
     * - Lead slot (#1) prefers an unread recent news/launch/paper story over a GitHub repo.
     * - At most 1 GitHub repo every [GITHUB_MIN_GAP] slots (never back-to-back GitHub).
     * - At most 1 HF model every [HF_MIN_GAP] slots.
     * - Avoids back-to-back identical publishers when alternatives exist.
     */
    fun applyTier2SlotQuotas(
        ranked: List<Story>,
        nowMs: Long = System.currentTimeMillis(),
    ): List<Story> {
        if (ranked.size <= 2) return ranked

        val remaining = ranked.toMutableList()
        val result = ArrayList<Story>(ranked.size)
        var lastGithubIdx = -100
        var lastHfIdx = -100
        var lastPublisher = ""
        var lastSource = ""
        var sameSourceRun = 0

        while (remaining.isNotEmpty()) {
            val outIdx = result.size
            val curBucketRead = remaining.first().isRead

            // Only pick candidates from the same read/unread bucket so read items never jump ahead of unread ones
            val bucketLimit = remaining.indexOfFirst { it.isRead != curBucketRead }
                .let { if (it < 0) remaining.size else it }

            val pickIdx = if (outIdx == 0 && !curBucketRead) {
                // Slot #1: strongly prefer an unread recent AI launch/news/highlight over a GitHub repo
                val nonRepoIdx = (0 until bucketLimit).firstOrNull { i ->
                    val s = remaining[i]
                    val ageMs = (nowMs - StoryDeduplicator.effectivePublishedMs(s, nowMs)).coerceAtLeast(0L)
                    s.source != "github" && ageMs <= RECENT_WINDOW_MS
                } ?: (0 until bucketLimit).firstOrNull { remaining[it].source != "github" }
                nonRepoIdx ?: 0
            } else {
                findBestSlotIndex(
                    remaining = remaining,
                    bucketLimit = bucketLimit,
                    outIdx = outIdx,
                    lastGithubIdx = lastGithubIdx,
                    lastHfIdx = lastHfIdx,
                    lastPublisher = lastPublisher,
                    lastSource = lastSource,
                    sameSourceRun = sameSourceRun,
                )
            }

            val next = remaining.removeAt(pickIdx)
            val pub = next.publisher.substringBefore('·').trim().lowercase(Locale.US)
            if (next.source == "github") lastGithubIdx = outIdx
            if (next.source == "huggingface") lastHfIdx = outIdx
            if (next.source == lastSource) {
                sameSourceRun++
            } else {
                lastSource = next.source
                sameSourceRun = 1
            }
            lastPublisher = pub
            result.add(next)
        }
        return result
    }

    private fun findBestSlotIndex(
        remaining: List<Story>,
        bucketLimit: Int,
        outIdx: Int,
        lastGithubIdx: Int,
        lastHfIdx: Int,
        lastPublisher: String,
        lastSource: String,
        sameSourceRun: Int,
    ): Int {
        // Pass 1: Respect GitHub gap, HF gap, source run <= 2, and non-repeating publisher
        for (i in 0 until bucketLimit) {
            val s = remaining[i]
            val pub = s.publisher.substringBefore('·').trim().lowercase(Locale.US)
            if (s.source == "github" && outIdx - lastGithubIdx < GITHUB_MIN_GAP) continue
            if (s.source == "huggingface" && outIdx - lastHfIdx < HF_MIN_GAP) continue
            if (sameSourceRun >= 2 && s.source == lastSource) continue
            if (pub.isNotBlank() && pub == lastPublisher) continue
            return i
        }
        // Pass 2: Relax publisher match, keep source quotas
        for (i in 0 until bucketLimit) {
            val s = remaining[i]
            if (s.source == "github" && outIdx - lastGithubIdx < GITHUB_MIN_GAP) continue
            if (s.source == "huggingface" && outIdx - lastHfIdx < HF_MIN_GAP) continue
            if (sameSourceRun >= 2 && s.source == lastSource) continue
            return i
        }
        // Pass 3: Never place two GitHub repos back-to-back if any other item exists in bucket
        if (lastSource == "github") {
            val nonGh = (0 until bucketLimit).firstOrNull { remaining[it].source != "github" }
            if (nonGh != null) return nonGh
        }
        return 0
    }

    fun recordSeen(existing: List<String>, newIds: Collection<String>, maxItems: Int = MAX_SEEN_IDS): List<String> {
        if (newIds.isEmpty()) return existing.take(maxItems)
        val merged = LinkedHashSet<String>(minOf(maxItems, existing.size + newIds.size))
        for (id in newIds) {
            if (id.isNotBlank()) merged.add(id)
        }
        for (id in existing) {
            if (merged.size >= maxItems) break
            if (id.isNotBlank()) merged.add(id)
        }
        return merged.toList().take(maxItems)
    }
}
