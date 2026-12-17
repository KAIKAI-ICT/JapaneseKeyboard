package com.kazumaproject.markdownhelperkeyboard.data

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

data class MozcTsvImportResult(
    val entries: List<UserDictionaryBackupItem>,
    val skippedCount: Int,
    val formatLabel: String
)

/**
 * Codec for Google Japanese Input / Mozc / Gboard TSV user dictionary format:
 *   <reading>\t<word>\t<pos>(\t<comment>)?
 *
 * Also handles optional UTF-8 BOM, CRLF line endings, `#` comment lines, and automatic
 * detection between Sumire JSON user dictionary exports and TSV files.
 */
object MozcTsvDictionaryCodec {

    private val json = Json { ignoreUnknownKeys = true }

    private val POS_NORMALIZATION_MAP: Map<String, String> = mapOf(
        "名詞" to "名詞",
        "普通名詞" to "名詞",
        "固有名詞" to "名詞",
        "サ変名詞" to "名詞",
        "人名" to "人名",
        "姓" to "人名",
        "名" to "人名",
        "地名" to "地名",
        "組織" to "名詞",
        "短縮よみ" to "名詞",
        "顔文字" to "記号・その他",
        "記号" to "記号・その他",
        "記号・その他" to "記号・その他",
        "動詞" to "動詞",
        "一段動詞" to "動詞",
        "五段動詞" to "動詞",
        "形容詞" to "名詞",
        "副詞" to "名詞",
        "接続詞" to "名詞",
        "感動詞" to "記号・その他",
        "抑制単語" to "名詞",
        "noun" to "名詞",
        "person" to "人名",
        "place" to "地名",
        "verb" to "動詞",
        "symbol" to "記号・その他",
        "emoticon" to "記号・その他"
    )

    fun normalizePos(rawPos: String?): String {
        val cleaned = rawPos?.trim().orEmpty()
        if (cleaned.isEmpty()) return "名詞"
        return POS_NORMALIZATION_MAP[cleaned]
            ?: POS_NORMALIZATION_MAP[cleaned.lowercase()]
            ?: when {
                cleaned.contains("人名") || cleaned.contains("姓") || cleaned.contains("名") && !cleaned.contains("名詞") && !cleaned.contains("地名") -> "人名"
                cleaned.contains("地名") -> "地名"
                cleaned.contains("動詞") -> "動詞"
                cleaned.contains("記号") || cleaned.contains("顔文字") -> "記号・その他"
                else -> "名詞"
            }
    }

    fun parseTsv(raw: String): MozcTsvImportResult {
        val stripped = stripBom(raw)
        if (stripped.isBlank()) {
            return MozcTsvImportResult(emptyList(), skippedCount = 0, formatLabel = "Mozc/Gboard TSV")
        }

        val entries = ArrayList<UserDictionaryBackupItem>()
        val seen = HashSet<Pair<String, String>>()
        var skipped = 0

        val lines = stripped.split('\n')
        for (rawLine in lines) {
            val line = rawLine.trimEnd('\r')
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) {
                continue
            }

            val cols = line.split('\t')
            if (cols.size < 2) {
                skipped++
                continue
            }

            val reading = cols[0].trim()
            val word = cols[1].trim()
            if (reading.isEmpty() || word.isEmpty()) {
                skipped++
                continue
            }

            // Skip optional header row if present
            if (entries.isEmpty() &&
                (reading.equals("reading", ignoreCase = true) || reading == "よみ") &&
                (word.equals("word", ignoreCase = true) || word == "単語")
            ) {
                continue
            }

            val pos = normalizePos(cols.getOrNull(2))
            val key = reading to word
            if (seen.add(key)) {
                entries.add(UserDictionaryBackupItem(reading = reading, word = word, pos = pos))
            }
        }

        return MozcTsvImportResult(
            entries = entries,
            skippedCount = skipped,
            formatLabel = "Mozc/Gboard TSV"
        )
    }

    fun encodeTsv(entries: List<UserDictionaryBackupItem>): String {
        if (entries.isEmpty()) return ""
        return buildString {
            entries.forEachIndexed { index, item ->
                val cleanReading = item.reading.replace('\t', ' ').replace('\n', ' ').trim()
                val cleanWord = item.word.replace('\t', ' ').replace('\n', ' ').trim()
                val cleanPos = normalizePos(item.pos)
                if (cleanReading.isNotEmpty() && cleanWord.isNotEmpty()) {
                    if (index > 0 && isNotEmpty()) append('\n')
                    append(cleanReading)
                    append('\t')
                    append(cleanWord)
                    append('\t')
                    append(cleanPos)
                }
            }
        }
    }

    fun detectFormatAndParse(raw: String): MozcTsvImportResult {
        val stripped = stripBom(raw).trimStart()
        if (stripped.startsWith("[")) {
            val parsedJson = runCatching {
                json.decodeFromString<List<UserDictionaryBackupItem>>(stripped)
            }.getOrNull()
            if (parsedJson != null) {
                val valid = parsedJson.filter { it.reading.isNotBlank() && it.word.isNotBlank() }
                    .map {
                        UserDictionaryBackupItem(
                            reading = it.reading.trim(),
                            word = it.word.trim(),
                            pos = normalizePos(it.pos)
                        )
                    }
                val skipped = (parsedJson.size - valid.size).coerceAtLeast(0)
                return MozcTsvImportResult(
                    entries = valid,
                    skippedCount = skipped,
                    formatLabel = "JSON"
                )
            }
        }
        return parseTsv(raw)
    }

    private fun stripBom(raw: String): String =
        if (raw.startsWith("\uFEFF")) raw.substring(1) else raw
}
