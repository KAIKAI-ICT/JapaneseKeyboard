package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

data class KanaTypoVariant(
    val reading: String,
    val penalty: Int
)

/**
 * Pure Kotlin near-miss kana corrector for common flick / dakuten / youon / sokuon slips
 * (e.g., "きよう" -> "きょう", "ありがと" -> "ありがとう", "こんにちわ" -> "こんにちは",
 * missing initial dakuten "かっこう" -> "がっこう").
 *
 * Protected user-dictionary / learned candidates are preserved via [KanaTypoUserProtection].
 */
object KanaTypoCorrector {

    private val COMMON_SLIPS: Map<String, List<Pair<String, Int>>> = mapOf(
        "ありがと" to listOf("ありがとう" to 650),
        "こんにちわ" to listOf("こんにちは" to 550),
        "こんばんわ" to listOf("こんばんは" to 550),
        "すいません" to listOf("すみません" to 700),
        "おねかい" to listOf("おねがい" to 650),
        "さよなら" to listOf("さようなら" to 750),
        "きよう" to listOf("きょう" to 600),
        "きようは" to listOf("きょうは" to 650),
        "にゆうりよく" to listOf("にゅうりょく" to 750),
        "びよういん" to listOf("びょういん" to 750),
        "りよう" to listOf("りょう" to 750),
        "しゆみ" to listOf("しゅみ" to 700),
        "ちよつと" to listOf("ちょっと" to 650),
        "ちよっと" to listOf("ちょっと" to 600),
        "やつぱり" to listOf("やっぱり" to 700),
        "きつと" to listOf("きっと" to 700),
        "がつこう" to listOf("がっこう" to 650),
        "かっこう" to listOf("がっこう" to 800),
        "しゆうまつ" to listOf("しゅうまつ" to 750),
        "りゆう" to listOf("りゅう" to 750),
        "きゆう" to listOf("きゅう" to 750),
        "じゆう" to listOf("じゅう" to 750),
        "びようき" to listOf("びょうき" to 750),
        "しやしん" to listOf("しゃしん" to 700),
        "しやかい" to listOf("しゃかい" to 700),
        "かいしや" to listOf("かいしゃ" to 700),
        "でんしや" to listOf("でんしゃ" to 700)
    )

    private val LARGE_TO_SMALL_YOUON: Map<Char, Char> = mapOf(
        'や' to 'ゃ',
        'ゆ' to 'ゅ',
        'よ' to 'ょ'
    )

    private val YOUON_BASE_CONSONANTS: Set<Char> = setOf(
        'き', 'ぎ', 'し', 'じ', 'ち', 'ぢ', 'に', 'ひ', 'び', 'ぴ', 'み', 'り'
    )

    private val INITIAL_VOICING_MAP: Map<Char, List<Char>> = mapOf(
        'か' to listOf('が'), 'き' to listOf('ぎ'), 'く' to listOf('ぐ'), 'け' to listOf('げ'), 'こ' to listOf('ご'),
        'さ' to listOf('ざ'), 'し' to listOf('じ'), 'す' to listOf('ず'), 'せ' to listOf('ぜ'), 'そ' to listOf('ぞ'),
        'た' to listOf('だ'), 'ち' to listOf('ぢ'), 'つ' to listOf('づ', 'っ'), 'て' to listOf('で'), 'と' to listOf('ど'),
        'は' to listOf('ば', 'ぱ'), 'ひ' to listOf('び', 'ぴ'), 'ふ' to listOf('ぶ', 'ぷ'), 'へ' to listOf('べ', 'ぺ'), 'ほ' to listOf('ぼ', 'ぽ'),
        'が' to listOf('か'), 'ざ' to listOf('さ'), 'じ' to listOf('し'), 'だ' to listOf('た'), 'ば' to listOf('は'), 'ぱ' to listOf('は')
    )

    fun generateVariants(
        reading: String,
        maxVariants: Int = 4
    ): List<KanaTypoVariant> {
        if (reading.length < 2) return emptyList()

        val results = LinkedHashMap<String, Int>()

        fun addVariant(candidate: String, penalty: Int) {
            if (candidate != reading && candidate.isNotEmpty()) {
                val existing = results[candidate]
                if (existing == null || penalty < existing) {
                    results[candidate] = penalty
                }
            }
        }

        COMMON_SLIPS[reading]?.forEach { (alt, penalty) ->
            addVariant(alt, penalty)
        }

        // Normalize large や/ゆ/よ following an i-column kana into small ゃ/ゅ/ょ
        if (reading.length >= 2) {
            val sb = StringBuilder(reading.length)
            var changed = false
            for (i in reading.indices) {
                val ch = reading[i]
                val small = if (i > 0 && reading[i - 1] in YOUON_BASE_CONSONANTS) {
                    LARGE_TO_SMALL_YOUON[ch]
                } else null
                if (small != null) {
                    sb.append(small)
                    changed = true
                } else {
                    sb.append(ch)
                }
            }
            if (changed) {
                addVariant(sb.toString(), 850)
            }
        }

        // Normalize large つ in medial position (e.g. かつの -> かっの / かつこう -> かっこう)
        if (reading.length >= 3) {
            val medialTsuIdx = reading.indexOf('つ', startIndex = 1)
            if (medialTsuIdx in 1 until reading.lastIndex) {
                val withSokuon = reading.substring(0, medialTsuIdx) + 'っ' + reading.substring(medialTsuIdx + 1)
                addVariant(withSokuon, 950)
            }
        }

        // Missing initial dakuten/handakuten for 2+ char words
        if (reading.length >= 2) {
            INITIAL_VOICING_MAP[reading[0]]?.forEach { altFirst ->
                addVariant(altFirst + reading.substring(1), 1300)
            }
        }

        return results.entries
            .sortedBy { it.value }
            .take(maxVariants)
            .map { KanaTypoVariant(it.key, it.value) }
    }
}
