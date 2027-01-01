package com.aioutofbox.radar

import com.aioutofbox.radar.domain.engine.SearchHistoryHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchHistoryTest {

    @Test
    fun capsHistoryAtSevenNewestFirstAndDropsOldest() {
        var history = emptyList<String>()
        listOf("one", "two", "three", "four", "five", "six", "seven", "eight").forEach { q ->
            history = SearchHistoryHelper.record(history, q)
        }
        assertEquals(7, history.size)
        assertEquals("eight", history.first())
        assertEquals("two", history.last())
        assertTrue("Oldest entry should drop off", "one" !in history)
    }

    @Test
    fun deduplicatesCaseInsensitivelyAndPromotesToTop() {
        var history = listOf("DeepSeek", "Claude", "Qwen")
        history = SearchHistoryHelper.record(history, "  qwen  ")
        assertEquals(listOf("qwen", "DeepSeek", "Claude"), history)
    }

    @Test
    fun ignoresBlankOrSingleCharacterQueries() {
        val initial = listOf("Gemini", "Llama")
        assertEquals(initial, SearchHistoryHelper.record(initial, ""))
        assertEquals(initial, SearchHistoryHelper.record(initial, "   "))
        assertEquals(initial, SearchHistoryHelper.record(initial, "a"))
    }

    @Test
    fun removesIndividualItemAndClearsAll() {
        val initial = listOf("Gemini", "DeepSeek", "Llama")
        assertEquals(listOf("Gemini", "Llama"), SearchHistoryHelper.remove(initial, "deepseek"))
        assertTrue(SearchHistoryHelper.clear().isEmpty())
    }
}
