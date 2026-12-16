package com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SymbolCatalogTest {

    @Test
    fun allCategoriesHaveExpectedNonEmptyGenresWithoutDuplicates() {
        assertEquals(
            listOf(
                "表情・感情",
                "人・手",
                "動物・自然",
                "食べ物・飲み物",
                "乗り物・場所",
                "趣味・イベント",
                "物・ツール",
                "ハート・マーク"
            ),
            SymbolCatalog.EMOJI_GENRES.map { it.label }
        )
        val totalEmojis = SymbolCatalog.EMOJI_GENRES.sumOf { it.items.size }
        assertTrue("Expected rich curated emoji catalog (>= 700), got $totalEmojis", totalEmojis >= 700)
        assertEquals(
            listOf("挨拶・お辞儀", "喜び・笑顔", "驚き・照れ", "泣き・困り", "怒り", "応援・文字装飾"),
            SymbolCatalog.KAOMOJI_GENRES.map { it.label }
        )
        assertEquals(
            listOf("括弧", "句読点・約物", "矢印", "数式・単位", "星・装飾"),
            SymbolCatalog.SYMBOL_GENRES.map { it.label }
        )

        for (category in SymbolCategory.entries) {
            val genres = SymbolCatalog.fixedGenresFor(category)
            assertTrue(genres.isNotEmpty())
            val ids = genres.map { it.id }
            assertEquals(ids.size, ids.distinct().size)

            for (genre in genres) {
                assertTrue("Genre ${genre.id} should not be empty", genre.items.isNotEmpty())
                assertTrue("Genre ${genre.id} should have no blank entries", genre.items.none { it.isBlank() })
                assertEquals("Genre ${genre.id} should have no duplicate entries", genre.items.size, genre.items.distinct().size)
            }
        }
    }

    @Test
    fun symbolGenresContainCoreJapaneseBracketsPunctuationArrowsMathAndStars() {
        val byId = SymbolCatalog.SYMBOL_GENRES.associateBy { it.id }
        assertTrue(byId.getValue("symbol_brackets").items.containsAll(listOf("「", "」", "【", "】", "（", "）")))
        assertTrue(byId.getValue("symbol_punctuation").items.containsAll(listOf("…", "・", "※", "〒", "々", "！", "？")))
        assertTrue(byId.getValue("symbol_arrows").items.containsAll(listOf("→", "←", "↑", "↓", "⇒")))
        assertTrue(byId.getValue("symbol_math").items.containsAll(listOf("±", "×", "÷", "℃", "％")))
        assertTrue(byId.getValue("symbol_stars").items.containsAll(listOf("★", "☆", "♪", "◆", "●")))
    }

    @Test
    fun buildGenresAppendsNovelDictionaryItemsIntoOtherAndDeduplicates() {
        val baseOnly = SymbolCatalog.buildGenres(
            SymbolCategory.SYMBOL,
            extraDictionaryItems = listOf("「", "→", "★", "   ", "")
        )
        assertEquals(SymbolCatalog.SYMBOL_GENRES.size, baseOnly.size)

        val augmented = SymbolCatalog.buildGenres(
            SymbolCategory.SYMBOL,
            extraDictionaryItems = listOf("「", "⌘", "⌥", "⌘", "", "␣")
        )
        assertEquals(SymbolCatalog.SYMBOL_GENRES.size + 1, augmented.size)
        val other = augmented.last()
        assertEquals(SymbolCatalog.OTHER_GENRE_LABEL, other.label)
        assertEquals(listOf("⌘", "⌥", "␣"), other.items)
    }

    @Test
    fun wideDisplayTextHelperHandlesKaomojiEmojiAndSymbols() {
        assertTrue(SymbolCatalog.isWideDisplayText("m(_ _)m", SymbolCategory.KAOMOJI))
        assertTrue(SymbolCatalog.isWideDisplayText("(´∀｀)", SymbolCategory.KAOMOJI))
        assertFalse(SymbolCatalog.isWideDisplayText("😀", SymbolCategory.EMOJI))
        assertFalse(SymbolCatalog.isWideDisplayText("🧑‍💻", SymbolCategory.EMOJI))
        assertFalse(SymbolCatalog.isWideDisplayText("「", SymbolCategory.SYMBOL))
        assertFalse(SymbolCatalog.isWideDisplayText("！？", SymbolCategory.SYMBOL))
        assertTrue(SymbolCatalog.isWideDisplayText("km/h", SymbolCategory.SYMBOL))
    }
}
