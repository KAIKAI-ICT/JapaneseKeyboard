package com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentSymbolHistoryManagerTest {

    @Test
    fun recordUsageAddsNewItemsAtFrontAndMovesExistingToMruFront() {
        var list = emptyList<RecentSymbolEntry>()
        list = RecentSymbolHistoryManager.recordUsage(list, "😀", SymbolCategory.EMOJI, nowMillis = 100L)
        list = RecentSymbolHistoryManager.recordUsage(list, "(´∀｀)", SymbolCategory.KAOMOJI, nowMillis = 200L)
        list = RecentSymbolHistoryManager.recordUsage(list, "「", SymbolCategory.SYMBOL, nowMillis = 300L)

        assertEquals(listOf("「", "(´∀｀)", "😀"), list.map { it.text })
        assertEquals(1, list.last().useCount)

        // Re-tap existing entry -> moves to index 0, increments useCount, no duplicate
        list = RecentSymbolHistoryManager.recordUsage(list, "😀", SymbolCategory.EMOJI, nowMillis = 400L)
        assertEquals(listOf("😀", "「", "(´∀｀)"), list.map { it.text })
        assertEquals(2, list.first().useCount)
        assertEquals(400L, list.first().lastUsedAt)

        // Blank text is ignored
        val unchanged = RecentSymbolHistoryManager.recordUsage(list, "   ", SymbolCategory.SYMBOL, nowMillis = 500L)
        assertEquals(list, unchanged)
    }

    @Test
    fun recordUsageEnforcesMaxItemsCap() {
        var list = emptyList<RecentSymbolEntry>()
        for (i in 1..5) {
            list = RecentSymbolHistoryManager.recordUsage(
                current = list,
                text = "s$i",
                category = SymbolCategory.SYMBOL,
                nowMillis = i.toLong(),
                maxItems = 3
            )
        }
        assertEquals(listOf("s5", "s4", "s3"), list.map { it.text })
    }

    @Test
    fun removeItemAndClearAllWorkProperly() {
        val initial = listOf(
            RecentSymbolEntry("😀", SymbolCategory.EMOJI, 300L, 1),
            RecentSymbolEntry("m(_ _)m", SymbolCategory.KAOMOJI, 200L, 2),
            RecentSymbolEntry("★", SymbolCategory.SYMBOL, 100L, 1)
        )

        val afterRemove = RecentSymbolHistoryManager.removeItem(initial, "m(_ _)m")
        assertEquals(listOf("😀", "★"), afterRemove.map { it.text })

        val cleared = RecentSymbolHistoryManager.clearAll()
        assertTrue(cleared.isEmpty())
    }

    @Test
    fun encodeAndDecodeRoundTripPreservesEntries() {
        val original = listOf(
            RecentSymbolEntry("✨", SymbolCategory.EMOJI, 1000L, 4),
            RecentSymbolEntry("ヽ(=´▽`=)ﾉ", SymbolCategory.KAOMOJI, 900L, 2),
            RecentSymbolEntry("⇒", SymbolCategory.SYMBOL, 800L, 1)
        )

        val encoded = RecentSymbolHistoryManager.encodeJson(original)
        val decoded = RecentSymbolHistoryManager.decodeJson(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun decodeJsonFallsBackSafelyOnCorruptedOrBlankInput() {
        assertTrue(RecentSymbolHistoryManager.decodeJson(null).isEmpty())
        assertTrue(RecentSymbolHistoryManager.decodeJson("").isEmpty())
        assertTrue(RecentSymbolHistoryManager.decodeJson("   ").isEmpty())
        assertTrue(RecentSymbolHistoryManager.decodeJson("{not valid json").isEmpty())
        assertTrue(RecentSymbolHistoryManager.decodeJson("[{\"text\":123}]").isEmpty())
        assertTrue(RecentSymbolHistoryManager.decodeJson("12345").isEmpty())

        // Sanitizes blank and duplicate entries even inside valid JSON
        val mixedJson = """
            [
              {"text":"","category":"SYMBOL","lastUsedAt":1,"useCount":1},
              {"text":"★","category":"SYMBOL","lastUsedAt":2,"useCount":0},
              {"text":"★","category":"SYMBOL","lastUsedAt":3,"useCount":2}
            ]
        """.trimIndent()
        val sanitized = RecentSymbolHistoryManager.decodeJson(mixedJson)
        assertEquals(1, sanitized.size)
        assertEquals("★", sanitized.first().text)
        assertEquals(1, sanitized.first().useCount)
    }
}
