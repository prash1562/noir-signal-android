package com.aioutofbox.radar.domain.engine

import com.aioutofbox.radar.domain.model.SourceRef
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.domain.model.StoryUpdate
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

sealed interface IngestOutcome {
    data class New(val story: Story) : IngestOutcome
    data class Updated(val story: Story, val novelty: Int) : IngestOutcome
    data class Duplicate(val story: Story, val novelty: Int) : IngestOutcome
}

/**
 * Port of NOIR SIGNAL v2.15's 4-level deduplication, entity clustering, novelty scoring,
 * reporter assignment, and weighted feed ranking engine in pure Kotlin.
 */
object StoryDeduplicator {

    private val STOP_WORDS = setOf(
        "the", "a", "an", "and", "or", "for", "to", "of", "in", "on",
        "with", "is", "are", "by", "from", "as", "new", "ai", "model", "models",
    )

    private val ENTITY_REGEX = Regex(
        """\b([A-Z][A-Za-z0-9.+-]{1,}|gpt-[0-9.]+|claude\s+[a-z0-9.]+|gemini\s+[0-9.]+|qwen[0-9.-]*|deepseek\s+[a-z0-9.-]+|llama\s*[0-9.]+)\b""",
        RegexOption.IGNORE_CASE,
    )

    private val MATERIAL_SIGNAL_REGEX = Regex(
        """(benchmark|swe-bench|gpqa|open.?weight|pricing|price cut|deprecat|correction|public availability|api release|128k|context|parameters|cve|patch)""",
        RegexOption.IGNORE_CASE,
    )

    private val TIER1_REGEX = Regex(
        """(official|arxiv|github\.com|huggingface\.co|openai|anthropic|deepmind|google)""",
        RegexOption.IGNORE_CASE,
    )

    fun normalizeUrl(url: String): String {
        val trimmed = url.trim().lowercase(Locale.US)
        if (trimmed.isBlank()) return ""
        return trimmed
            .substringBefore('#')
            .substringBefore('?')
            .removeSuffix("/")
    }

    fun normalizeTitle(title: String): String = title
        .lowercase(Locale.US)
        .replace(Regex("""[^a-z0-9\s]"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()

    fun computeFingerprint(title: String, summary: String): String {
        val input = "${normalizeTitle(title)}|${normalizeTitle(summary.take(160))}"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    fun extractEntities(text: String): List<String> =
        ENTITY_REGEX.findAll(text)
            .map { it.value.lowercase(Locale.US).trim() }
            .distinct()
            .take(10)
            .toList()

    fun tokenSet(text: String): Set<String> = text
        .lowercase(Locale.US)
        .replace(Regex("""[^a-z0-9\s]"""), " ")
        .split(Regex("""\s+"""))
        .filter { it.length > 2 && it !in STOP_WORDS }
        .toSet()

    fun jaccardSimilarity(a: String, b: String): Double {
        val sa = tokenSet(a)
        val sb = tokenSet(b)
        if (sa.isEmpty() || sb.isEmpty()) return 0.0
        val inter = sa.intersect(sb).size.toDouble()
        return inter / (sa.size + sb.size - inter).toDouble()
    }

    fun inferReporterId(story: Story): String {
        if (story.reporterId.isNotBlank() && story.reporterId != "F") return story.reporterId
        val t = "${story.title} ${story.summary} ${story.source}".lowercase(Locale.US)
        return when {
            story.source == "papers" || t.contains("arxiv") -> "A"
            t.contains("security") || t.contains("cve") || t.contains("vulnerability") || t.contains("jailbreak") -> "H"
            t.contains("nvidia") || t.contains("tpu") || t.contains("gpu") || t.contains("amd") -> "G"
            story.source == "github" -> "C"
            t.contains("agent") || t.contains("swe-bench") || t.contains("mcp") -> "D"
            t.contains("repo") || t.contains("ide") || t.contains("code") -> "C"
            t.contains("image") || t.contains("video") || t.contains("3d") || t.contains("speech") || t.contains("music") -> "E"
            t.contains("robot") || t.contains("quantum") || t.contains("edge") || t.contains("slm") -> "I"
            story.source == "launch" || t.contains("release") || t.contains("weights") || t.contains("llm") -> "B"
            else -> "F"
        }
    }

    fun computeVerificationStatus(story: Story): String {
        val refs = story.sourceRefs
        val hasTier1 = story.tier == 1 || refs.any { TIER1_REGEX.containsMatchIn("${it.url} ${it.source}") }
        val uniqueSources = refs.map { it.source.lowercase(Locale.US) }.toSet().size
        return when {
            hasTier1 && uniqueSources >= 2 -> "Confirmed"
            uniqueSources >= 2 -> "Independently Corroborated"
            hasTier1 -> "Confirmed"
            story.tier == 3 -> "Unverified"
            else -> "Single-Source Report"
        }
    }

    fun computeNoveltyScore(incoming: Story, existing: Story?): Int {
        if (existing == null) return 96
        val fpDiff = existing.fingerprint != computeFingerprint(incoming.title, incoming.summary)
        val hasMaterialSignal = MATERIAL_SIGNAL_REGEX.containsMatchIn(incoming.summary)
        return when {
            hasMaterialSignal && fpDiff -> 82
            fpDiff && incoming.summary.length > existing.summary.length + 40 -> 62
            else -> 18
        }
    }

    fun computeWeightedFeedScore(story: Story, nowMs: Long = System.currentTimeMillis()): Int {
        val importance = min(100, story.hotScore).toDouble()
        val novelty = story.noveltyScore.toDouble()
        val relevance = if (story.tags.any { it.contains("llm", true) || it.contains("agent", true) || it.contains("coding", true) || it.contains("open", true) }) 90.0 else 72.0
        val credibility = when (story.tier) {
            1 -> 98.0
            2 -> 84.0
            else -> 62.0
        }
        val ageHours = max(1.0, (nowMs - (if (story.firstDetectedAt > 0) story.firstDetectedAt else nowMs)) / 3_600_000.0)
        val recency = max(20.0, 100.0 - min(80.0, ageHours * 0.8))
        val impact = if (story.breaking) 96.0 else 74.0
        return (0.25 * importance + 0.20 * novelty + 0.20 * relevance + 0.15 * credibility + 0.10 * recency + 0.10 * impact).toInt()
    }

    private val ISO_PATTERNS = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd",
    )

    private val UTC_TZ = java.util.TimeZone.getTimeZone("UTC")
    private val PARSED_DATE_CACHE = java.util.concurrent.ConcurrentHashMap<String, Long>(256)
    private val FORMATTER_CACHE = ThreadLocal.withInitial {
        ISO_PATTERNS.map { pattern ->
            SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = false
                timeZone = UTC_TZ
            }
        }
    }

    /**
     * Parses ISO-8601 (`yyyy-MM-dd'T'HH:mm:ssZ`) or `yyyy-MM-dd` strings into UTC epoch millis.
     * Memoized + ThreadLocal formatters eliminate per-frame allocations during feed sorting.
     */
    fun parseStoryDateMs(dateStr: String, fallbackMs: Long): Long {
        val trimmed = dateStr.trim()
        if (trimmed.length < 10) return fallbackMs
        PARSED_DATE_CACHE[trimmed]?.let { return it }

        val formatters = FORMATTER_CACHE.get()!!
        val parsed = run {
            if (trimmed.length == 10 && trimmed[4] == '-' && trimmed[7] == '-') {
                runCatching { formatters.last().parse(trimmed)?.time }.getOrNull()
            } else {
                var hit: Long? = null
                for (fmt in formatters) {
                    hit = runCatching { fmt.parse(trimmed)?.time }.getOrNull()
                    if (hit != null) break
                }
                hit ?: runCatching { formatters.last().parse(trimmed.take(10))?.time }.getOrNull()
            }
        }
        if (parsed != null) {
            if (PARSED_DATE_CACHE.size > 1024) PARSED_DATE_CACHE.clear()
            PARSED_DATE_CACHE[trimmed] = parsed
            return parsed
        }
        return fallbackMs
    }

    /**
     * Returns the best known real publication timestamp (clamped <= [nowMs]) so newly
     * launched models, articles, papers, and repos strictly appear at the top of the feed.
     */
    fun effectivePublishedMs(story: Story, nowMs: Long = System.currentTimeMillis()): Long {
        val dateDayMs = parseStoryDateMs(story.date, 0L)
        val detected = story.firstDetectedAt.takeIf { it > 0L } ?: 0L
        val chosen = when {
            // If exact detected timestamp is within 36h of the story's calendar date, trust its exact hour/minute!
            dateDayMs > 0L && detected > 0L && kotlin.math.abs(detected - dateDayMs) <= 36L * 3_600_000L -> detected
            dateDayMs > 0L -> dateDayMs
            detected > 0L -> detected
            story.lastUpdatedAt > 0L -> story.lastUpdatedAt
            else -> 0L
        }
        return chosen.coerceAtMost(nowMs)
    }

    /**
     * Compact monospaced age label for the Live Wire chronological spine (e.g. "NOW", "14m",
     * "3h", "2d", "Dec 24"). Clamps minor timezone/clock skew safely to "NOW".
     */
    fun formatWireRelativeTime(story: Story, nowMs: Long = System.currentTimeMillis()): String {
        val pubMs = effectivePublishedMs(story, nowMs)
        if (pubMs <= 0L) return "—"
        val diffMs = (nowMs - pubMs).coerceAtLeast(0L)
        val mins = diffMs / 60_000L
        val hours = diffMs / 3_600_000L
        val days = diffMs / 86_400_000L
        return when {
            mins < 2L -> "NOW"
            mins < 60L -> "${mins}m"
            hours < 24L -> "${hours}h"
            days < 7L -> "${days}d"
            else -> SimpleDateFormat("MMM d", Locale.US).format(java.util.Date(pubMs))
        }
    }

    /**
     * Freshness-first ranking score used by the live feed so newly published models, launches,
     * papers, and articles ALWAYS outrank stale cached or older stories.
     */
    fun computeFreshFeedScore(story: Story, nowMs: Long = System.currentTimeMillis()): Int {
        val pubMs = effectivePublishedMs(story, nowMs)
        val ageHours = max(0.1, (nowMs - pubMs) / 3_600_000.0)
        val recency = when {
            ageHours <= 3.0 -> 100.0
            ageHours <= 12.0 -> 96.0
            ageHours <= 24.0 -> 90.0
            ageHours <= 48.0 -> 72.0
            ageHours <= 96.0 -> 48.0
            ageHours <= 168.0 -> 28.0
            else -> max(4.0, 22.0 - min(18.0, (ageHours - 168.0) / 24.0))
        }
        val importance = min(100, story.hotScore).toDouble()
        val novelty = story.noveltyScore.toDouble()
        val credibility = when (story.tier) {
            1 -> 96.0
            2 -> 84.0
            else -> 64.0
        }
        val impact = if (story.breaking) 96.0 else if (story.status == "UPDATED") 88.0 else 74.0
        return (0.58 * recency + 0.14 * importance + 0.10 * novelty + 0.10 * credibility + 0.08 * impact)
            .toInt()
            .coerceIn(0, 120)
    }

    /**
     * Softly interleaves sources so no single provider dominates more than [maxRun] consecutive
     * slots while keeping the freshest/highest-scoring stories near the top.
     */
    fun diversifyFeedOrder(stories: List<Story>, maxRun: Int = 2): List<Story> {
        if (stories.size <= maxRun + 1) return stories
        val remaining = stories.toMutableList()
        val result = ArrayList<Story>(stories.size)
        var lastSource = ""
        var runCount = 0

        while (remaining.isNotEmpty()) {
            val pickIdx = if (runCount >= maxRun) {
                remaining.indexOfFirst { it.source != lastSource }.takeIf { it >= 0 } ?: 0
            } else {
                0
            }
            val next = remaining.removeAt(pickIdx)
            if (next.source == lastSource) {
                runCount++
            } else {
                lastSource = next.source
                runCount = 1
            }
            result.add(next)
        }
        return result
    }

    fun ingest(
        incoming: Story,
        existingStories: List<Story>,
        nowMs: Long = System.currentTimeMillis(),
    ): IngestOutcome {
        val canon = normalizeUrl(incoming.url)
        val normTitle = normalizeTitle(incoming.title)
        val fp = computeFingerprint(incoming.title, incoming.summary)
        val entities = extractEntities("${incoming.title} ${incoming.summary}")
        val reporter = inferReporterId(incoming)

        // Level 1: Exact ID / Canonical URL / Fingerprint
        var existing = existingStories.firstOrNull {
            it.id == incoming.id ||
                (canon.isNotBlank() && it.canonicalUrl == canon) ||
                (it.fingerprint.isNotBlank() && it.fingerprint == fp)
        }

        // Level 2-4: Normalized title / Jaccard similarity / Entity overlap
        if (existing == null) {
            existing = existingStories.firstOrNull { s ->
                if (normTitle.length > 18 && s.normalizedTitle == normTitle) return@firstOrNull true
                val titleSim = jaccardSimilarity(incoming.title, s.title)
                if (titleSim >= 0.68) return@firstOrNull true
                val sEntities = s.entities.ifEmpty { extractEntities("${s.title} ${s.summary}") }
                val shared = entities.count { it in sEntities }
                shared >= 2 && titleSim >= 0.42
            }
        }

        if (existing != null) {
            val novelty = computeNoveltyScore(incoming, existing)
            val updatedRefs = if (existing.sourceRefs.none { it.url == incoming.url && incoming.url.isNotBlank() }) {
                existing.sourceRefs + SourceRef(incoming.publisher, incoming.url, incoming.date)
            } else {
                existing.sourceRefs
            }
            // Keep newer real publication date/timestamp when refreshed sources report a fresher update
            val newerDate = if (incoming.date > existing.date && incoming.date.length >= 10) incoming.date else existing.date
            val incomingPub = incoming.firstDetectedAt.takeIf { it > 0L } ?: 0L
            val newerDetected = max(existing.firstDetectedAt, incomingPub)
            val merged = existing.copy(
                date = newerDate,
                firstDetectedAt = newerDetected,
                sourceRefs = updatedRefs,
            )
            val verification = computeVerificationStatus(merged)

            return if (novelty >= 75 && existing.status != "ARCHIVED") {
                val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date(nowMs))
                val updated = merged.copy(
                    summary = incoming.summary.ifBlank { existing.summary },
                    fingerprint = fp,
                    noveltyScore = novelty,
                    lastUpdatedAt = nowMs,
                    status = if (incoming.breaking) "BREAKING" else "UPDATED",
                    hotScore = max(existing.hotScore, incoming.hotScore),
                    isDismissed = false,
                    verificationStatus = verification,
                    updateHistory = existing.updateHistory + StoryUpdate(
                        atIso = iso,
                        note = "Material development ($novelty/100) from ${incoming.publisher}",
                    ),
                )
                IngestOutcome.Updated(updated.copy(feedScore = computeFreshFeedScore(updated, nowMs)), novelty)
            } else {
                val freshScore = computeFreshFeedScore(merged, nowMs)
                IngestOutcome.Duplicate(
                    merged.copy(verificationStatus = verification, feedScore = freshScore),
                    novelty,
                )
            }
        }

        val tier = if (TIER1_REGEX.containsMatchIn("${incoming.publisher} ${incoming.url}")) 1 else incoming.tier
        val refs = incoming.sourceRefs.ifEmpty {
            listOf(SourceRef(incoming.publisher, incoming.url, incoming.date))
        }
        val created = incoming.copy(
            reporterId = reporter,
            tier = tier,
            canonicalUrl = canon,
            normalizedTitle = normTitle,
            fingerprint = fp,
            entities = entities,
            clusterId = incoming.id,
            sourceRefs = refs,
            firstDetectedAt = if (incoming.firstDetectedAt > 0) incoming.firstDetectedAt else nowMs,
            lastUpdatedAt = nowMs,
            noveltyScore = 96,
            status = if (incoming.breaking) "BREAKING" else "NEW",
        )
        val verified = created.copy(verificationStatus = computeVerificationStatus(created))
        return IngestOutcome.New(verified.copy(feedScore = computeFreshFeedScore(verified, nowMs)))
    }
}
