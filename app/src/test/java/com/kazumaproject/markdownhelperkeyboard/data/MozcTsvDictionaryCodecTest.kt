package com.kazumaproject.markdownhelperkeyboard.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MozcTsvDictionaryCodecTest {

    @Test
    fun parsesMozcTsvWithBomCommentsCrlfAndPosMapping() {
        val raw = buildString {
            append("\uFEFF")
            append("# Mozc User Dictionary\r\n")
            append("\r\n")
            append("よみ\t単語\t品詞\r\n")
            append("すみれ\tSumire\t固有名詞\tcomment ignored\r\n")
            append("やまだ\t山田太郎\t人名\r\n")
            append("とうきょう\t東京駅\t地名\r\n")
            append("ばずる\tバズる\t一段動詞\r\n")
            append("おつかれ\t(´・ω・｀)\t顔文字\r\n")
            append("すみれ\tSumire\t名詞\r\n") // duplicate reading+word should be deduped
            append("invalid_line_without_tab\r\n")
            append("\tmissing_reading\t名詞\r\n")
        }

        val result = MozcTsvDictionaryCodec.parseTsv(raw)

        assertEquals("Mozc/Gboard TSV", result.formatLabel)
        assertEquals(2, result.skippedCount)
        assertEquals(5, result.entries.size)
        assertEquals("名詞", result.entries[0].pos)
        assertEquals("人名", result.entries[1].pos)
        assertEquals("地名", result.entries[2].pos)
        assertEquals("動詞", result.entries[3].pos)
        assertEquals("記号・その他", result.entries[4].pos)
    }

    @Test
    fun roundTripsEncodedTsv() {
        val items = listOf(
            UserDictionaryBackupItem(reading = "すみれ", word = "Sumire IME", pos = "名詞"),
            UserDictionaryBackupItem(reading = "かいはつ", word = "開発チーム", pos = "人名")
        )
        val encoded = MozcTsvDictionaryCodec.encodeTsv(items)
        val decoded = MozcTsvDictionaryCodec.detectFormatAndParse(encoded)

        assertEquals("Mozc/Gboard TSV", decoded.formatLabel)
        assertEquals(0, decoded.skippedCount)
        assertEquals(items, decoded.entries)
    }

    @Test
    fun autoDetectsJsonDictionaryArray() {
        val jsonRaw = """
            [
              {"reading": "てすと", "word": "テスト項目", "pos": "固有名詞"},
              {"reading": "", "word": "無効", "pos": "名詞"}
            ]
        """.trimIndent()

        val result = MozcTsvDictionaryCodec.detectFormatAndParse(jsonRaw)
        assertEquals("JSON", result.formatLabel)
        assertEquals(1, result.skippedCount)
        assertEquals(1, result.entries.size)
        assertTrue(result.entries[0].pos == "名詞")
    }
}
