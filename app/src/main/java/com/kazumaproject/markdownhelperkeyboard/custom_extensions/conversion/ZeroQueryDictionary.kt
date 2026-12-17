package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import java.nio.ByteBuffer
import java.nio.ByteOrder

data class ZeroQueryEntry(
    val value: String,
    val type: Int
)

/**
 * Pure Kotlin reader for Mozc's bundled Zero-Query prediction tables:
 * - `mozc/zero_query/zero_query_string.data` + `zero_query_token.data`
 * - `mozc/zero_query/zero_query_number_string.data` + `zero_query_number_token.data`
 *
 * Type codes observed in Mozc Zero-Query binary data:
 * - 0: Standard continuation (e.g. "@" -> "gmail.com")
 * - 1: Number counter / suffix (e.g. "0" -> "円", "時", "人", "分")
 * - 2: Emoticon / Kaomoji
 * - 3: Emoji
 */
class ZeroQueryDictionary(
    private val generalMap: Map<String, List<ZeroQueryEntry>>,
    private val numberMap: Map<String, List<ZeroQueryEntry>>
) {
    /**
     * Predicts next-word candidates immediately following [previousWord].
     * Also checks trailing numeric digits against [numberMap] for counter completions (e.g. 2026 -> 年/円/時).
     */
    fun predictNext(
        previousWord: String,
        includeEmojiAndEmoticon: Boolean,
        maxResults: Int = 8
    ): List<String> {
        val key = previousWord.trim()
        if (key.isEmpty() || maxResults <= 0) return emptyList()

        val out = LinkedHashSet<String>(maxResults * 2)
        generalMap[key]?.forEach { entry ->
            if (includeEmojiAndEmoticon || (entry.type != TYPE_EMOTICON && entry.type != TYPE_EMOJI)) {
                if (entry.value.isNotEmpty() && entry.value != key) {
                    out.add(entry.value)
                }
            }
        }

        val normalizedKey = normalizeFullWidthDigits(key)
        numberMap[normalizedKey]?.forEach { entry ->
            if (entry.value.isNotEmpty() && entry.value != key) {
                out.add(entry.value)
            }
        }

        // If the previous token ends with digits (e.g. "15", "2026"), offer counter continuations from the last digit.
        val lastChar = normalizedKey.lastOrNull()
        if (lastChar != null && lastChar in '0'..'9') {
            numberMap[lastChar.toString()]?.forEach { entry ->
                if (entry.value.isNotEmpty() && entry.value != key) {
                    out.add(entry.value)
                }
            }
        }

        return out.take(maxResults)
    }

    /**
     * Looks up Zero-Query emoji and emoticon entries keyed by an input reading or word.
     */
    fun lookupMediaForReading(reading: String, maxResults: Int = 6): List<ZeroQueryEntry> {
        if (reading.isEmpty() || maxResults <= 0) return emptyList()
        return generalMap[reading]
            ?.filter { it.type == TYPE_EMOTICON || it.type == TYPE_EMOJI }
            ?.take(maxResults)
            .orEmpty()
    }

    companion object {
        const val TYPE_NONE = 0
        const val TYPE_NUMBER = 1
        const val TYPE_EMOTICON = 2
        const val TYPE_EMOJI = 3

        fun load(
            generalStrings: ByteArray,
            generalTokens: ByteArray,
            numberStrings: ByteArray?,
            numberTokens: ByteArray?
        ): ZeroQueryDictionary {
            val generalMap = parseTable(generalStrings, generalTokens)
            val numberMap = if (numberStrings != null && numberTokens != null) {
                parseTable(numberStrings, numberTokens)
            } else {
                emptyMap()
            }
            return ZeroQueryDictionary(generalMap, numberMap)
        }

        fun parseTable(stringBytes: ByteArray, tokenBytes: ByteArray): Map<String, List<ZeroQueryEntry>> {
            val strings = parseStringArray(stringBytes)
            if (strings.isEmpty() || tokenBytes.size < 16) return emptyMap()

            val buf = ByteBuffer.wrap(tokenBytes).order(ByteOrder.LITTLE_ENDIAN)
            val tokenCount = tokenBytes.size / 16
            val map = HashMap<String, MutableList<ZeroQueryEntry>>()
            for (i in 0 until tokenCount) {
                val base = i * 16
                val keyIdx = buf.getInt(base)
                val valIdx = buf.getInt(base + 4)
                val type = buf.getInt(base + 8)
                if (keyIdx in strings.indices && valIdx in strings.indices) {
                    val k = strings[keyIdx]
                    val v = strings[valIdx]
                    if (k.isNotEmpty() && v.isNotEmpty()) {
                        map.getOrPut(k) { ArrayList(4) }.add(ZeroQueryEntry(value = v, type = type))
                    }
                }
            }
            return map
        }

        private fun parseStringArray(bytes: ByteArray): Array<String> {
            if (bytes.size < 4) return emptyArray()
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val count = buf.getInt(0)
            if (count <= 0 || 4 + count * 8 > bytes.size) return emptyArray()
            return Array(count) { idx ->
                val offset = buf.getInt(4 + idx * 8)
                if (offset < 0 || offset >= bytes.size) {
                    ""
                } else {
                    var end = offset
                    while (end < bytes.size && bytes[end] != 0.toByte()) {
                        end++
                    }
                    String(bytes, offset, end - offset, Charsets.UTF_8)
                }
            }
        }

        private fun normalizeFullWidthDigits(text: String): String {
            var changed = false
            val sb = StringBuilder(text.length)
            for (ch in text) {
                if (ch in '０'..'９') {
                    sb.append(('0'.code + (ch.code - '０'.code)).toChar())
                    changed = true
                } else {
                    sb.append(ch)
                }
            }
            return if (changed) sb.toString() else text
        }
    }
}
