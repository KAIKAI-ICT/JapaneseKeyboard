package com.kazumaproject.markdownhelperkeyboard.custom_extensions.datetime

import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_DATE
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_TIME
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate

enum class KanaDateTimeKind {
    DATE,
    TIME
}

data class KanaDateTimeItem(
    val text: String,
    val kind: KanaDateTimeKind
)

/**
 * Pure Kotlin converter mapping kana rows to digits and generating Date (D) and Time (D2) candidates.
 *
 * Rules:
 * - Kana mapping: あ=1, か/が=2, さ/ざ=3, た/だ=4, な=5, は/ば/ぱ=6, ま=7, や=8, ら=9, わ/を/ん=0.
 * - Any 'ー', small kana ('ぁぃぅぇぉっゃゅょゎ'), or unmapped character disables output.
 * - Date (D): 2..4 digits, no leading '0' on month or day, Feb always allows 1..29, 3-digit tries (1,2) and (2,1).
 *   Formats: "M/D", "M月D日".
 * - Time (D2): 3..4 digits ONLY, leading '0' allowed, hour 0..23, minute 00..59.
 *   3-digit formats: "H:MM", "H時MM分" (plus "H時" when MM == "00").
 *   4-digit formats: "HH:MM", "H時MM分" (plus "H時" when MM == "00").
 * - Ordering: Date items first, Time items second, deduplicated preserving insertion order.
 */
object KanaReadingDateTimeConverter {

    private val SMALL_OR_LONG_VOWEL_CHARS: Set<Char> = setOf(
        'ー',
        'ぁ', 'ぃ', 'ぅ', 'ぇ', 'ぉ', 'っ', 'ゃ', 'ゅ', 'ょ', 'ゎ',
        'ァ', 'ィ', 'ゥ', 'ェ', 'ォ', 'ッ', 'ャ', 'ュ', 'ョ', 'ヮ'
    )

    private val KANA_TO_DIGIT: Map<Char, Char> = buildMap {
        "あいうえお".forEach { put(it, '1') }
        "かきくけこがぎぐげご".forEach { put(it, '2') }
        "さしすせそざじずぜぞ".forEach { put(it, '3') }
        "たちつてとだぢづでど".forEach { put(it, '4') }
        "なにぬねの".forEach { put(it, '5') }
        "はひふへほばびぶべぼぱぴぷぺぽ".forEach { put(it, '6') }
        "まみむめも".forEach { put(it, '7') }
        "やゆよ".forEach { put(it, '8') }
        "らりるれろ".forEach { put(it, '9') }
        "わをん".forEach { put(it, '0') }
    }

    fun mapReadingToDigits(reading: String): String? {
        if (reading.length !in 2..4) return null
        val sb = StringBuilder(reading.length)
        for (i in 0 until reading.length) {
            val ch = reading[i]
            if (ch in SMALL_OR_LONG_VOWEL_CHARS) return null
            val digit = KANA_TO_DIGIT[ch] ?: return null
            sb.append(digit)
        }
        return sb.toString()
    }

    fun generateDateStrings(digits: String): List<String> {
        if (digits.length !in 2..4) return emptyList()
        val pairs: List<Pair<String, String>> = when (digits.length) {
            2 -> listOf(digits.substring(0, 1) to digits.substring(1, 2))
            3 -> listOf(
                digits.substring(0, 1) to digits.substring(1, 3),
                digits.substring(0, 2) to digits.substring(2, 3)
            )
            4 -> listOf(digits.substring(0, 2) to digits.substring(2, 4))
            else -> emptyList()
        }

        val out = LinkedHashSet<String>()
        for ((monthStr, dayStr) in pairs) {
            if (monthStr.startsWith('0') || dayStr.startsWith('0')) continue
            val month = monthStr.toIntOrNull() ?: continue
            val day = dayStr.toIntOrNull() ?: continue
            if (month !in 1..12) continue
            val maxDay = maxDayForMonth(month)
            if (day !in 1..maxDay) continue
            out.add("$month/$day")
            out.add("${month}月${day}日")
        }
        return out.toList()
    }

    fun generateTimeStrings(digits: String): List<String> {
        if (digits.length !in 3..4) return emptyList()
        val hourStr: String
        val minuteStr: String
        when (digits.length) {
            3 -> {
                hourStr = digits.substring(0, 1)
                minuteStr = digits.substring(1, 3)
            }
            4 -> {
                hourStr = digits.substring(0, 2)
                minuteStr = digits.substring(2, 4)
            }
            else -> return emptyList()
        }

        val hourInt = hourStr.toIntOrNull() ?: return emptyList()
        val minuteInt = minuteStr.toIntOrNull() ?: return emptyList()
        if (hourInt !in 0..23 || minuteInt !in 0..59) return emptyList()

        val out = LinkedHashSet<String>()
        val colonHour = if (digits.length == 3) hourInt.toString() else hourStr
        out.add("$colonHour:$minuteStr")
        out.add("${hourInt}時${minuteStr}分")
        if (minuteStr == "00") {
            out.add("${hourInt}時")
        }
        return out.toList()
    }

    fun generateItems(reading: String): List<KanaDateTimeItem> {
        val digits = mapReadingToDigits(reading) ?: return emptyList()
        val dates = generateDateStrings(digits)
        val times = generateTimeStrings(digits)
        if (dates.isEmpty() && times.isEmpty()) return emptyList()

        val seen = HashSet<String>(dates.size + times.size)
        val result = ArrayList<KanaDateTimeItem>(dates.size + times.size)
        for (d in dates) {
            if (seen.add(d)) {
                result.add(KanaDateTimeItem(text = d, kind = KanaDateTimeKind.DATE))
            }
        }
        for (t in times) {
            if (seen.add(t)) {
                result.add(KanaDateTimeItem(text = t, kind = KanaDateTimeKind.TIME))
            }
        }
        return result
    }

    fun buildCandidates(
        reading: String,
        baseScore: Int = 50_000
    ): List<Candidate> {
        val items = generateItems(reading)
        if (items.isEmpty()) return emptyList()
        val len = reading.length
        return items.mapIndexed { idx, item ->
            Candidate(
                string = item.text,
                type = when (item.kind) {
                    KanaDateTimeKind.DATE -> CANDIDATE_TYPE_DATE
                    KanaDateTimeKind.TIME -> CANDIDATE_TYPE_TIME
                },
                length = len.coerceAtMost(255).toUByte(),
                score = baseScore + idx,
                yomi = reading,
                fullLength = len
            )
        }
    }

    fun appendDateTimeAfterNormalCandidates(
        normalCandidates: List<Candidate>,
        reading: String,
        enabled: Boolean,
        isEnglishMode: Boolean
    ): List<Candidate> {
        if (!enabled || isEnglishMode) return normalCandidates
        val generated = buildCandidates(reading)
        if (generated.isEmpty()) return normalCandidates

        val seen = HashSet<String>(normalCandidates.size + generated.size)
        for (candidate in normalCandidates) {
            seen.add(candidate.string)
        }

        val additions = ArrayList<Candidate>(generated.size)
        for (candidate in generated) {
            if (seen.add(candidate.string)) {
                additions.add(candidate)
            }
        }
        if (additions.isEmpty()) return normalCandidates
        return normalCandidates + additions
    }

    private fun maxDayForMonth(month: Int): Int = when (month) {
        2 -> 29
        4, 6, 9, 11 -> 30
        else -> 31
    }
}
