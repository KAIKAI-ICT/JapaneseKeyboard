package com.kazumaproject.markdownhelperkeyboard.clipboard_history

import com.kazumaproject.markdownhelperkeyboard.clipboard_history.database.ItemType
import com.kazumaproject.markdownhelperkeyboard.clipboard_history.dto.ClipboardHistoryDto
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardHistoryDtoTest {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    @Test
    fun roundTripPreservesPinnedStateAndContent() {
        val original = listOf(
            ClipboardHistoryDto(
                itemType = ItemType.TEXT,
                textData = "固定されたメモ",
                imageDataBase64 = null,
                timestamp = 1700000000000L,
                isPinned = true
            ),
            ClipboardHistoryDto(
                itemType = ItemType.TEXT,
                textData = "通常メモ",
                imageDataBase64 = null,
                timestamp = 1700000005000L,
                isPinned = false
            )
        )

        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<List<ClipboardHistoryDto>>(encoded)

        assertEquals(original, decoded)
        assertTrue(decoded[0].isPinned)
        assertFalse(decoded[1].isPinned)
    }

    @Test
    fun decodesLegacyJsonWithoutIsPinnedOrWithExtraKeys() {
        val legacyJson = """
            [
              {
                "itemType": "TEXT",
                "textData": "古いバックアップ",
                "timestamp": 1600000000000,
                "unknownLegacyField": "ignored"
              }
            ]
        """.trimIndent()

        val decoded = json.decodeFromString<List<ClipboardHistoryDto>>(legacyJson)

        assertEquals(1, decoded.size)
        assertEquals(ItemType.TEXT, decoded[0].itemType)
        assertEquals("古いバックアップ", decoded[0].textData)
        assertEquals(1600000000000L, decoded[0].timestamp)
        assertFalse(decoded[0].isPinned)
    }
}
