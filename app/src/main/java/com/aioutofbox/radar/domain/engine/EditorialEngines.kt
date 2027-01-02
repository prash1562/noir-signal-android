package com.aioutofbox.radar.domain.engine

import com.aioutofbox.radar.data.remote.ArticleExtractor
import com.aioutofbox.radar.domain.model.EnrichedIntel
import com.aioutofbox.radar.domain.model.Story
import kotlin.math.ceil

data class BriefingSection(
    val number: String,
    val title: String,
    val subtitle: String,
    val stories: List<Story>,
)

object EditorialEngines {

    private const val WORDS_PER_MINUTE = 148f

    /**
     * Builds a strictly deduplicated 7-section Briefing edition.
     * - Every story appears in AT MOST ONE section (zero repeats).
     * - Section 07 ("Developing & Watchlist") prefers DEVELOPING / UPDATED / unconfirmed items
     *   instead of dumping the lowest-scoring stories.
     * - When [unreadOnly] is true, filters out stories already read.
     */
    fun buildBriefing(
        stories: List<Story>,
        durationMinutes: Int,
        unreadOnly: Boolean = false,
    ): List<BriefingSection> {
        val active = stories
            .filter { !it.isDismissed && it.status != "ARCHIVED" }
            .filter { !unreadOnly || !it.isRead }
            .sortedByDescending { it.feedScore }

        if (active.isEmpty()) return emptyList()

        val maxPerSection = when (durationMinutes) {
            2 -> 1
            5 -> 2
            else -> 3
        }
        val totalCap = when (durationMinutes) {
            2 -> 4
            5 -> 9
            else -> 16
        }

        val usedIds = HashSet<String>()
        var totalPicked = 0

        fun pick(limit: Int = maxPerSection, predicate: (Story) -> Boolean): List<Story> {
            if (totalPicked >= totalCap) return emptyList()
            val remaining = totalCap - totalPicked
            val chosen = active
                .asSequence()
                .filter { it.id !in usedIds && predicate(it) }
                .take(minOf(limit, remaining))
                .toList()
            chosen.forEach { usedIds.add(it.id) }
            totalPicked += chosen.size
            return chosen
        }

        val breaking = pick { it.breaking || it.status == "BREAKING" }
            .ifEmpty { pick(limit = 1) { true } }
        val models = pick { it.source == "launch" || it.source == "huggingface" }
        val dev = pick { it.source == "github" }
        val papers = pick { it.source == "papers" }
        val industry = pick { it.source == "news" || it.source == "hn" || it.source == "devto" || it.source == "reddit" }
        val emerging = pick { s ->
            s.tags.any {
                it.contains("local", true) ||
                    it.contains("edge", true) ||
                    it.contains("agent", true) ||
                    it.contains("open", true)
            }
        }
        val watch = pick { s ->
            s.status.equals("DEVELOPING", true) ||
                s.status.equals("UPDATED", true) ||
                s.verificationStatus.equals("Developing", true) ||
                s.verificationStatus.equals("Unverified", true)
        }.ifEmpty {
            // Only fill remaining slots from fresh unused stories sorted by recency (never lowest score)
            active
                .filter { it.id !in usedIds }
                .sortedByDescending { it.lastUpdatedAt }
                .take(minOf(maxPerSection, (totalCap - totalPicked).coerceAtLeast(0)))
                .also { list ->
                    list.forEach { usedIds.add(it.id) }
                    totalPicked += list.size
                }
        }

        return listOf(
            BriefingSection("01", "Executive Summary", "Top developments defining this cycle", breaking),
            BriefingSection("02", "Model Launches & Hub Pulse", "Frontier and open-weight releases", models),
            BriefingSection("03", "Developer & GitHub Signal", "Fast-rising repos and agent tooling", dev),
            BriefingSection("04", "Research Frontier", "Verified arXiv & HF Daily Papers", papers),
            BriefingSection("05", "Ecosystem & Community", "Reporting & engineering scrutiny", industry),
            BriefingSection("06", "Emerging Patterns", "Edge inference, local SLMs & agents", emerging),
            BriefingSection("07", "Developing & Watchlist", "Active stories awaiting full confirmation", watch),
        ).filter { it.stories.isNotEmpty() }
    }

    /**
     * Builds the full spoken script for a story, including the complete extended card
     * (README overview, HF model card prose, full paper abstract, article paragraphs, highlights)
     * when [enriched] is available.
     */
    fun buildBriefingSpeechScript(story: Story, enriched: EnrichedIntel? = null): String = buildString {
        append(story.title.trim())
        if (!endsWithPunctuation(this)) append('.')
        append(' ')

        val pub = story.publisher.substringBefore('·').trim()
        if (pub.isNotBlank()) {
            append("Reported by $pub. ")
        }

        val summary = story.summary.trim()
        if (summary.isNotBlank()) {
            append(summary)
            if (!endsWithPunctuation(this)) append('.')
            append(' ')
        }

        if (enriched != null) {
            val intro = enriched.intro.trim()
            if (intro.isNotBlank() && ArticleExtractor.isDistinctFromSummary(intro, summary)) {
                val cleanIntro = intro.replace(Regex("""\n+"""), " ").trim()
                append(cleanIntro)
                if (!endsWithPunctuation(this)) append('.')
                append(' ')
            }

            if (enriched.highlights.isNotEmpty()) {
                val sectionLead = when (enriched.subjectType) {
                    "Hacker News Discussion" -> "Top community perspectives: "
                    "Open-Source Repository" -> "Key repository details: "
                    "AI Model Card" -> "Model card highlights: "
                    "Research Paper" -> "Paper details: "
                    else -> "Key highlights: "
                }
                append(sectionLead)
                enriched.highlights.take(5).forEach { hl ->
                    val cleaned = hl.trim().replace(Regex("""\s+"""), " ")
                    if (cleaned.isNotBlank()) {
                        append(cleaned)
                        if (!cleaned.endsWith('.') && !cleaned.endsWith('!') && !cleaned.endsWith('?')) append('.')
                        append(' ')
                    }
                }
            }

            val latest = enriched.latestDev.trim()
            if (latest.isNotBlank() && ArticleExtractor.isDistinctFromSummary(latest, summary)) {
                append(latest)
                if (!endsWithPunctuation(this)) append('.')
                append(' ')
            }
        } else if (story.whyItMatters.isNotBlank() && ArticleExtractor.isDistinctFromSummary(story.whyItMatters, summary)) {
            append("Why it matters: ")
            append(story.whyItMatters.trim())
            if (!endsWithPunctuation(this)) append('.')
        }
    }.replace(Regex("""\s+"""), " ").trim()

    /**
     * Splits a long speech script on sentence boundaries for low-latency streaming playback:
     * - Chunk 0 targets [firstChunkWords] (~12–15s) so audio starts quickly.
     * - Chunks 1+ target [nextChunkWords] (~22–26s) synthesized in the background while playing.
     */
    fun splitSpeechIntoChunks(
        script: String,
        firstChunkWords: Int = 40,
        nextChunkWords: Int = 68,
    ): List<String> {
        val clean = script.replace(Regex("""\s+"""), " ").trim()
        if (clean.isBlank()) return emptyList()

        val sentences = clean
            .split(Regex("""(?<=[.!?…])\s+"""))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val chunks = ArrayList<String>()
        val buf = StringBuilder()
        var bufWords = 0

        fun flush() {
            val t = buf.toString().trim()
            if (t.isNotBlank()) chunks.add(t)
            buf.clear()
            bufWords = 0
        }

        for (sentence in sentences) {
            val sWords = countWords(sentence)
            val target = if (chunks.isEmpty()) firstChunkWords else nextChunkWords

            // Single ultra-long sentence without punctuation: split cleanly on word boundary
            if (sWords > target * 1.45f) {
                flush()
                val words = sentence.split(' ')
                var i = 0
                while (i < words.size) {
                    val segTarget = if (chunks.isEmpty()) firstChunkWords else nextChunkWords
                    val end = minOf(words.size, i + segTarget)
                    chunks.add(words.subList(i, end).joinToString(" ").trim())
                    i = end
                }
                continue
            }

            if (bufWords > 0 && bufWords + sWords > target) {
                flush()
            }
            if (buf.isNotEmpty()) buf.append(' ')
            buf.append(sentence)
            bufWords += sWords
        }
        flush()
        return chunks
    }

    fun estimateListenSeconds(story: Story, enriched: EnrichedIntel? = null): Int {
        val words = countWords(buildBriefingSpeechScript(story, enriched)).coerceAtLeast(18)
        return ceil(words / (WORDS_PER_MINUTE / 60f)).toInt()
    }

    fun formatBriefingDuration(sections: List<BriefingSection>): String {
        val unique = sections.flatMap { it.stories }.distinctBy { it.id }
        val totalSec = unique.sumOf { estimateListenSeconds(it) }
        val mins = (totalSec / 60).coerceAtLeast(1)
        val secs = totalSec % 60
        return if (totalSec < 60) "${totalSec}s" else if (secs >= 20) "${mins}m ${secs}s" else "${mins}m"
    }

    fun buildShareableBriefingText(sections: List<BriefingSection>, durationMinutes: Int): String {
        val est = formatBriefingDuration(sections)
        val totalStories = sections.flatMap { it.stories }.distinctBy { it.id }.size
        return buildString {
            appendLine("NOIR SIGNAL — $durationMinutes-Min Briefing ($totalStories stories · ~$est listen)")
            appendLine()
            sections.forEach { sec ->
                appendLine("${sec.number} · ${sec.title}")
                sec.stories.forEach { st ->
                    val pub = st.publisher.substringBefore('·').trim()
                    appendLine("• ${st.title} ($pub)")
                    if (st.summary.isNotBlank()) appendLine("  ${st.summary.take(140)}")
                    if (st.url.startsWith("https://")) appendLine("  ${st.url}")
                }
                appendLine()
            }
        }.trim()
    }

    private fun countWords(text: String): Int =
        if (text.isBlank()) 0 else text.trim().split(Regex("""\s+""")).size

    private fun endsWithPunctuation(sb: StringBuilder): Boolean {
        val last = sb.trimEnd().lastOrNull() ?: return true
        return last == '.' || last == '!' || last == '?' || last == '…'
    }
}
