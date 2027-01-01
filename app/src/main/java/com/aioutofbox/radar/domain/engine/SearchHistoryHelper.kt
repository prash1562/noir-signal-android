package com.aioutofbox.radar.domain.engine

/**
 * Pure Kotlin helper managing recent search queries (strictly capped at [MAX_HISTORY],
 * case-insensitive deduplication, newest-first ordering).
 */
object SearchHistoryHelper {
    const val MAX_HISTORY = 7
    const val MIN_QUERY_LENGTH = 2

    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    fun normalize(rawQuery: String): String =
        rawQuery.trim().replace(MULTI_SPACE_REGEX, " ")

    fun record(
        history: List<String>,
        rawQuery: String,
        maxItems: Int = MAX_HISTORY,
    ): List<String> {
        val clean = normalize(rawQuery)
        if (clean.length < MIN_QUERY_LENGTH) return history.take(maxItems)
        val filtered = history.filterNot { it.equals(clean, ignoreCase = true) }
        return (listOf(clean) + filtered).take(maxItems)
    }

    fun remove(history: List<String>, query: String): List<String> {
        val clean = normalize(query)
        return history.filterNot { it.equals(clean, ignoreCase = true) }
    }

    fun clear(): List<String> = emptyList()
}
