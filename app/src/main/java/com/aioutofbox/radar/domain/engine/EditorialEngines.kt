package com.aioutofbox.radar.domain.engine

import com.aioutofbox.radar.domain.model.Story

data class BriefingSection(
    val number: String,
    val title: String,
    val subtitle: String,
    val stories: List<Story>,
)

object EditorialEngines {

    fun buildBriefing(stories: List<Story>, durationMinutes: Int): List<BriefingSection> {
        val active = stories.filter { !it.isDismissed && it.status != "ARCHIVED" }
            .sortedByDescending { it.feedScore }
        val maxPerSection = when (durationMinutes) {
            2 -> 1
            5 -> 2
            else -> 3
        }
        val breaking = active.filter { it.breaking || it.status == "BREAKING" }.take(maxPerSection)
            .ifEmpty { active.take(1) }
        val models = active.filter { it.source == "launch" || it.source == "huggingface" }.take(maxPerSection)
        val dev = active.filter { it.source == "github" }.take(maxPerSection)
        val papers = active.filter { it.source == "papers" }.take(maxPerSection)
        val industry = active.filter { it.source == "news" }.take(maxPerSection)
        val emerging = active.filter { s -> s.tags.any { it.contains("local", true) || it.contains("edge", true) || it.contains("agent", true) } }.take(maxPerSection)
        val watch = active.takeLast(maxPerSection)

        return listOf(
            BriefingSection("01", "Executive Summary", "Top developments defining this cycle", breaking),
            BriefingSection("02", "Model Launches & Hub Pulse", "Frontier and open-weight releases", models),
            BriefingSection("03", "Developer & GitHub Signal", "Fast-rising repos and agent tooling", dev),
            BriefingSection("04", "Research Frontier", "Verified arXiv & HF Daily Papers", papers),
            BriefingSection("05", "Ecosystem & Community", "Engineering scrutiny across HN, DEV & Reddit", industry),
            BriefingSection("06", "Emerging Patterns", "Edge inference, local SLMs & agentic workflows", emerging),
            BriefingSection("07", "What To Watch Next", "Signals still forming confirmation", watch),
        ).filter { it.stories.isNotEmpty() }
    }

    fun buildBriefingSpeechScript(story: Story): String = buildString {
        append(story.title)
        append(". ")
        if (story.publisher.isNotBlank()) {
            append("Reported by ${story.publisher.substringBefore('·').trim()}. ")
        }
        if (story.summary.isNotBlank()) {
            append(story.summary)
            append(" ")
        }
        if (story.whyItMatters.isNotBlank()) {
            append("Why it matters: ")
            append(story.whyItMatters)
        }
    }
}
