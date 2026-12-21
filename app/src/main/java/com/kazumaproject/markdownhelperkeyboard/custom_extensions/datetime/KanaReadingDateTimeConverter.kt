package com.kazumaproject.markdownhelperkeyboard.custom_extensions.datetime

import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_DATE
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_KANA_LITERAL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_TIME
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate
import java.util.Locale

enum class KanaDateTimeKind {
    DATE,
    TIME
}

data class KanaDateTimeItem(
    val text: String,
    val kind: KanaDateTimeKind
)

/**
 * Pure Kotlin converter mapping kana rows (1..4 chars) and direct half/full-width digits
 * (1..4 or 6..8 digits) to Date (D) and Time (D2) candidates.
 *
 * Rules:
 * - Kana mapping: あ=1, か/が=2, さ/ざ=3, た/だ=4, な=5, は/ば/ぱ=6, ま=7, や=8, ら=9, わ/を/ん=0.
 * - Any 'ー', small kana ('ぁぃぅぇぉっゃゅょゎ'), or unmapped character disables kana output.
 * - Date (D):
 *   - 1 digit (1..9): "M月", "D日".
 *   - 2 digits (no leading '0'): valid "M/D", "M月D日", plus whole "M月" (10..12) and "D日" (10..31).
 *   - 3 digits: tries (1,2) and (2,1) without leading '0' (Feb allows 1..29).
 *   - 4 digits: (2,2) without leading '0' (Feb allows 1..29).
 *   - 6 digits (YYMMDD as 20YY), 7 digits ((4,1,2)/(4,2,1)), 8 digits (YYYYMMDD) for direct digits:
 *     strict calendar & leap-year validation (year 1900..2199), emits "YYYY/MM/DD", "YYYY-MM-DD",
 *     "YYYY年M月D日", plus "令和N年M月D日" for dates on or after 2019-05-01.
 * - Time (D2):
 *   - 1 digit (0..9): "H時", "M分".
 *   - 2 digits (no leading '0'): "H時" (10..23), "M分" (10..59).
 *   - 3 digits (leading '0' allowed, H=0..9, MM=00..59): "H:MM", "H時MM分", "H時" (MM=="00"), "H時半" (MM=="30").
 *   - 4 digits (leading '0' allowed, HH=00..23, MM=00..59): "HH:MM", "H時MM分", "H時" (MM=="00"), "H時半" (MM=="30").
 * - Length 5 and 9+ produce no date/time candidates.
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

    private const val MIN_FULL_YEAR = 1900
    private const val MAX_FULL_YEAR = 2199

    fun isHalfOrFullDigit(ch: Char): Boolean = ch in '0'..'9' || ch in '０'..'９'

    fun normalizeDigits(input: String): String? {
        if (input.isEmpty()) return null
        val sb = StringBuilder(input.length)
        for (i in 0 until input.length) {
            val ch = input[i]
            when (ch) {
                in '0'..'9' -> sb.append(ch)
                in '０'..'９' -> sb.append(('0'.code + (ch.code - '０'.code)).toChar())
                else -> return null
            }
        }
        return sb.toString()
    }

    fun isPureDigitString(input: String): Boolean = normalizeDigits(input) != null

    fun mapReadingToDigits(reading: String): String? {
        if (reading.length !in 1..4) return null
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
        val norm = normalizeDigits(digits) ?: return emptyList()
        return when (norm.length) {
            1 -> {
                val value = norm.toIntOrNull() ?: return emptyList()
                if (value in 1..9) listOf("${value}月", "${value}日") else emptyList()
            }
            2 -> generateTwoDigitDates(norm)
            3, 4 -> generateMonthDayPairs(norm)
            6 -> generateSixDigitFullDates(norm)
            7 -> generateSevenDigitFullDates(norm)
            8 -> generateEightDigitFullDates(norm)
            else -> emptyList()
        }
    }

    private fun generateTwoDigitDates(digits: String): List<String> {
        if (digits.startsWith('0')) return emptyList()
        val out = LinkedHashSet<String>()
        val month = digits[0] - '0'
        val day = digits[1] - '0'
        if (month in 1..12 && day in 1..maxDayForMonth(month)) {
            out.add("$month/$day")
            out.add("${month}月${day}日")
        }
        val value = digits.toIntOrNull()
        if (value != null) {
            if (value in 10..12) {
                out.add("${value}月")
            }
            if (value in 10..31) {
                out.add("${value}日")
            }
        }
        return out.toList()
    }

    private fun generateMonthDayPairs(digits: String): List<String> {
        val pairs: List<Pair<String, String>> = when (digits.length) {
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
            if (day !in 1..maxDayForMonth(month)) continue
            out.add("$month/$day")
            out.add("${month}月${day}日")
        }
        return out.toList()
    }

    private fun generateSixDigitFullDates(digits: String): List<String> {
        val yy = digits.substring(0, 2).toIntOrNull() ?: return emptyList()
        val year = 2000 + yy
        val month = digits.substring(2, 4).toIntOrNull() ?: return emptyList()
        val day = digits.substring(4, 6).toIntOrNull() ?: return emptyList()
        return formatValidatedFullDate(year, month, day)
    }

    private fun generateSevenDigitFullDates(digits: String): List<String> {
        val year = digits.substring(0, 4).toIntOrNull() ?: return emptyList()
        if (year !in MIN_FULL_YEAR..MAX_FULL_YEAR) return emptyList()

        val splits = listOf(
            digits.substring(4, 5) to digits.substring(5, 7),
            digits.substring(4, 6) to digits.substring(6, 7)
        )
        val out = LinkedHashSet<String>()
        for ((monthStr, dayStr) in splits) {
            if (monthStr.length == 1 && monthStr == "0") continue
            if (dayStr.length == 1 && dayStr == "0") continue
            val month = monthStr.toIntOrNull() ?: continue
            val day = dayStr.toIntOrNull() ?: continue
            out.addAll(formatValidatedFullDate(year, month, day))
        }
        return out.toList()
    }

    private fun generateEightDigitFullDates(digits: String): List<String> {
        val year = digits.substring(0, 4).toIntOrNull() ?: return emptyList()
        val month = digits.substring(4, 6).toIntOrNull() ?: return emptyList()
        val day = digits.substring(6, 8).toIntOrNull() ?: return emptyList()
        return formatValidatedFullDate(year, month, day)
    }

    private fun formatValidatedFullDate(year: Int, month: Int, day: Int): List<String> {
        if (year !in MIN_FULL_YEAR..MAX_FULL_YEAR) return emptyList()
        if (month !in 1..12) return emptyList()
        if (day !in 1..maxDayForYearMonth(year, month)) return emptyList()

        val out = LinkedHashSet<String>(4)
        out.add(String.format(Locale.US, "%04d/%02d/%02d", year, month, day))
        out.add(String.format(Locale.US, "%04d-%02d-%02d", year, month, day))
        out.add("${year}年${month}月${day}日")
        if (isReiwaOrLater(year, month, day)) {
            val reiwaYear = year - 2018
            out.add("令和${reiwaYear}年${month}月${day}日")
        }
        return out.toList()
    }

    private fun isReiwaOrLater(year: Int, month: Int, day: Int): Boolean {
        return when {
            year > 2019 -> true
            year < 2019 -> false
            month > 5 -> true
            month < 5 -> false
            else -> day >= 1
        }
    }

    fun generateTimeStrings(digits: String): List<String> {
        val norm = normalizeDigits(digits) ?: return emptyList()
        when (norm.length) {
            1 -> {
                val value = norm.toIntOrNull() ?: return emptyList()
                return if (value in 0..9) listOf("${value}時", "${value}分") else emptyList()
            }
            2 -> {
                if (norm.startsWith('0')) return emptyList()
                val value = norm.toIntOrNull() ?: return emptyList()
                val out = LinkedHashSet<String>(2)
                if (value in 10..23) {
                    out.add("${value}時")
                }
                if (value in 10..59) {
                    out.add("${value}分")
                }
                return out.toList()
            }
            3, 4 -> Unit
            else -> return emptyList()
        }

        val hourStr: String
        val minuteStr: String
        when (norm.length) {
            3 -> {
                hourStr = norm.substring(0, 1)
                minuteStr = norm.substring(1, 3)
            }
            4 -> {
                hourStr = norm.substring(0, 2)
                minuteStr = norm.substring(2, 4)
            }
            else -> return emptyList()
        }

        val hourInt = hourStr.toIntOrNull() ?: return emptyList()
        val minuteInt = minuteStr.toIntOrNull() ?: return emptyList()
        if (hourInt !in 0..23 || minuteInt !in 0..59) return emptyList()

        val out = LinkedHashSet<String>(3)
        val colonHour = if (norm.length == 3) hourInt.toString() else hourStr
        out.add("$colonHour:$minuteStr")
        out.add("${hourInt}時${minuteStr}分")
        if (minuteStr == "00") {
            out.add("${hourInt}時")
        }
        if (minuteStr == "30") {
            out.add("${hourInt}時半")
        }
        return out.toList()
    }

    fun generateItems(reading: String): List<KanaDateTimeItem> {
        val digits = mapReadingToDigits(reading) ?: return emptyList()
        return buildItemsFromDigits(digits)
    }

    private fun buildItemsFromDigits(digits: String): List<KanaDateTimeItem> {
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
        return toCandidates(items, reading, baseScore)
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

    /**
     * Generates Date (D) and Time (D2) candidates from direct half-width or full-width digits
     * (lengths 1..4 and 6..8). Length 5 and 9+ return empty.
     * Leaves [generateItems] strict (kana-only) so kana converter contracts stay explicit.
     */
    fun buildNumericCandidates(
        digits: String,
        baseScore: Int = 4_500
    ): List<Candidate> {
        val normalized = normalizeDigits(digits) ?: return emptyList()
        if (normalized.length !in 1..4 && normalized.length !in 6..8) return emptyList()
        val items = buildItemsFromDigits(normalized)
        if (items.isEmpty()) return emptyList()
        return toCandidates(items, digits, baseScore)
    }

    /**
     * Merges kana-reading or direct-digit date/time candidates into the engine's final candidate list.
     *
     * - For kana readings with an exact lexical hit (real words such as "あ", "な", "かさ", "あか"),
     *   keeps normal candidates first and appends date/time at the tail (accessible via right-swipe).
     * - For kana readings with NO exact lexical hit (such as "なあか", "らさわ", "あわあか")
     *   and for pure half/full-width digit strings (such as "5", "30", "930", "20260512"),
     *   places the literal input first followed immediately by the date/time candidates.
     */
    fun mergeDateTimeCandidates(
        normalCandidates: List<Candidate>,
        reading: String,
        enabled: Boolean,
        isEnglishMode: Boolean,
        hasExactLexicalHit: Boolean
    ): List<Candidate> {
        if (!enabled || isEnglishMode) return normalCandidates
        val isPureDigits = isPureDigitString(reading)
        val generated = if (isPureDigits) {
            buildNumericCandidates(reading)
        } else {
            buildCandidates(reading)
        }
        if (generated.isEmpty()) return normalCandidates

        if (!isPureDigits && hasExactLexicalHit) {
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
            return if (additions.isEmpty()) normalCandidates else normalCandidates + additions
        }

        // Surface right after the literal reading (so accidental Enter keeps raw text under Live Conversion).
        val literal = normalCandidates.firstOrNull { it.string == reading }
            ?: if (isPureDigits) {
                Candidate(
                    string = reading,
                    type = CANDIDATE_TYPE_KANA_LITERAL,
                    length = reading.length.coerceAtMost(255).toUByte(),
                    score = 0,
                    yomi = reading,
                    fullLength = reading.length
                )
            } else {
                null
            }
        val seen = HashSet<String>(normalCandidates.size + generated.size)
        val merged = ArrayList<Candidate>(normalCandidates.size + generated.size)
        if (literal != null && seen.add(literal.string)) {
            merged.add(literal)
        }
        for (candidate in generated) {
            if (seen.add(candidate.string)) {
                merged.add(candidate)
            }
        }
        for (candidate in normalCandidates) {
            if (seen.add(candidate.string)) {
                merged.add(candidate)
            }
        }
        return merged
    }

    private fun toCandidates(
        items: List<KanaDateTimeItem>,
        reading: String,
        baseScore: Int
    ): List<Candidate> {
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

    private fun maxDayForMonth(month: Int): Int = when (month) {
        2 -> 29
        4, 6, 9, 11 -> 30
        else -> 31
    }

    private fun maxDayForYearMonth(year: Int, month: Int): Int = when (month) {
        2 -> if (isLeapYear(year)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

    private fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
}
