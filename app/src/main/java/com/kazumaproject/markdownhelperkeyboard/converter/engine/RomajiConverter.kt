package com.kazumaproject.markdownhelperkeyboard.converter.engine

/**
 * Stateful Japanese Romaji-to-Hiragana converter supporting standard Hepburn/Kunrei,
 * small kana (`x`/`l`), double-consonant `っ`, `nn`/`n'` -> `ん`, and punctuation.
 */
object RomajiConverter {

    private val ROMAJI_TABLE: Map<String, String> = buildMap {
        put("a", "あ"); put("i", "い"); put("u", "う"); put("e", "え"); put("o", "お")
        put("ka", "か"); put("ki", "き"); put("ku", "く"); put("ke", "け"); put("ko", "こ")
        put("sa", "さ"); put("si", "し"); put("shi", "し"); put("su", "す"); put("se", "せ"); put("so", "そ")
        put("ta", "た"); put("ti", "ち"); put("chi", "ち"); put("tu", "つ"); put("tsu", "つ"); put("te", "て"); put("to", "と")
        put("na", "な"); put("ni", "に"); put("nu", "ぬ"); put("ne", "ね"); put("no", "の")
        put("ha", "は"); put("hi", "ひ"); put("hu", "ふ"); put("fu", "ふ"); put("he", "へ"); put("ho", "ほ")
        put("ma", "ま"); put("mi", "み"); put("mu", "む"); put("me", "め"); put("mo", "も")
        put("ya", "や"); put("yu", "ゆ"); put("yo", "よ")
        put("ra", "ら"); put("ri", "り"); put("ru", "る"); put("re", "れ"); put("ro", "ろ")
        put("wa", "わ"); put("wi", "うぃ"); put("we", "うぇ"); put("wo", "を")
        put("ga", "が"); put("gi", "ぎ"); put("gu", "ぐ"); put("ge", "げ"); put("go", "ご")
        put("za", "ざ"); put("zi", "じ"); put("ji", "じ"); put("zu", "ず"); put("ze", "ぜ"); put("zo", "ぞ")
        put("da", "だ"); put("di", "ぢ"); put("du", "づ"); put("de", "で"); put("do", "ど")
        put("ba", "ば"); put("bi", "び"); put("bu", "ぶ"); put("be", "べ"); put("bo", "ぼ")
        put("pa", "ぱ"); put("pi", "ぴ"); put("pu", "ぷ"); put("pe", "ぺ"); put("po", "ぽ")
        put("va", "ゔぁ"); put("vi", "ゔぃ"); put("vu", "ゔ"); put("ve", "ゔぇ"); put("vo", "ゔぉ")

        // Y-compounds
        put("kya", "きゃ"); put("kyi", "きぃ"); put("kyu", "きゅ"); put("kye", "きぇ"); put("kyo", "きょ")
        put("gya", "ぎゃ"); put("gyi", "ぎぃ"); put("gyu", "ぎゅ"); put("gye", "ぎぇ"); put("gyo", "ぎょ")
        put("sya", "しゃ"); put("syi", "しぃ"); put("syu", "しゅ"); put("sye", "しぇ"); put("syo", "しょ")
        put("sha", "しゃ"); put("shu", "しゅ"); put("she", "しぇ"); put("sho", "しょ")
        put("ja", "じゃ"); put("jya", "じゃ"); put("jyi", "じぃ"); put("ju", "じゅ"); put("jyu", "じゅ"); put("je", "じぇ"); put("jye", "じぇ"); put("jo", "じょ"); put("jyo", "じょ")
        put("zya", "じゃ"); put("zyi", "じぃ"); put("zyu", "じゅ"); put("zye", "じぇ"); put("zyo", "じょ")
        put("tya", "ちゃ"); put("tyi", "ちぃ"); put("tyu", "ちゅ"); put("tye", "ちぇ"); put("tyo", "ちょ")
        put("cha", "ちゃ"); put("chu", "ちゅ"); put("che", "ちぇ"); put("cho", "ちょ")
        put("cya", "ちゃ"); put("cyi", "ちぃ"); put("cyu", "ちゅ"); put("cye", "ちぇ"); put("cyo", "ちょ")
        put("dya", "ぢゃ"); put("dyi", "ぢぃ"); put("dyu", "ぢゅ"); put("dye", "ぢぇ"); put("dyo", "ぢょ")
        put("nya", "にゃ"); put("nyi", "にぃ"); put("nyu", "にゅ"); put("nye", "にぇ"); put("nyo", "にょ")
        put("hya", "ひゃ"); put("hyi", "ひぃ"); put("hyu", "ひゅ"); put("hye", "ひぇ"); put("hyo", "ひょ")
        put("bya", "びゃ"); put("byi", "びぃ"); put("byu", "びゅ"); put("bye", "びぇ"); put("byo", "びょ")
        put("pya", "ぴゃ"); put("pyi", "ぴぃ"); put("pyu", "ぴゅ"); put("pye", "ぴぇ"); put("pyo", "ぴょ")
        put("mya", "みゃ"); put("myi", "みぃ"); put("myu", "みゅ"); put("mye", "みぇ"); put("myo", "みょ")
        put("rya", "りゃ"); put("ryi", "りぃ"); put("ryu", "りゅ"); put("rye", "りぇ"); put("ryo", "りょ")

        // Foreign / extended
        put("fa", "ふぁ"); put("fi", "ふぃ"); put("fe", "ふぇ"); put("fo", "ふぉ")
        put("fya", "ふゃ"); put("fyu", "ふゅ"); put("fyo", "ふょ")
        put("vya", "ゔゃ"); put("vyu", "ゔゅ"); put("vyo", "ゔょ")
        put("tsa", "つぁ"); put("tsi", "つぃ"); put("tse", "つぇ"); put("tso", "つぉ")
        put("tha", "てゃ"); put("thi", "てぃ"); put("thu", "てゅ"); put("the", "てぇ"); put("tho", "てょ")
        put("dha", "でゃ"); put("dhi", "でぃ"); put("dhu", "でゅ"); put("dhe", "でぇ"); put("dho", "でょ")
        put("twu", "とぅ"); put("dwu", "どぅ")
        put("wha", "うぁ"); put("whi", "うぃ"); put("whu", "う"); put("whe", "うぇ"); put("who", "うぉ")
        put("wyi", "ゐ"); put("wye", "ゑ")

        // Small kana
        put("xa", "ぁ"); put("xi", "ぃ"); put("xu", "ぅ"); put("xe", "ぇ"); put("xo", "ぉ")
        put("la", "ぁ"); put("li", "ぃ"); put("lu", "ぅ"); put("le", "ぇ"); put("lo", "ぉ")
        put("xya", "ゃ"); put("xyi", "ぃ"); put("xyu", "ゅ"); put("xye", "ぇ"); put("xyo", "ょ")
        put("lya", "ゃ"); put("lyi", "ぃ"); put("lyu", "ゅ"); put("lye", "ぇ"); put("lyo", "ょ")
        put("xtu", "っ"); put("xtsu", "っ"); put("ltu", "っ"); put("ltsu", "っ")
        put("xwa", "ゎ"); put("lwa", "ゎ")
        put("xka", "ヵ"); put("lka", "ヵ"); put("xke", "ヶ"); put("lke", "ヶ")

        // N & Punctuation
        put("nn", "ん"); put("n'", "ん"); put("xn", "ん")
        put("-", "ー"); put(",", "、"); put(".", "。"); put("[", "「"); put("]", "」")
        put("/", "・")
    }

    private val VOWELS = setOf('a', 'i', 'u', 'e', 'o', 'y')

    data class RomajiStepResult(
        val committedKana: String,
        val pendingRomaji: String
    )

    fun processChar(pending: String, ch: Char): RomajiStepResult {
        val lower = ch.lowercaseChar()
        val combined = pending + lower

        // Direct punctuation or full match
        ROMAJI_TABLE[combined]?.let { kana ->
            return RomajiStepResult(kana, "")
        }

        // 'n' followed by consonant (not n, y, vowel, ') -> 'ん' + consonant
        if (pending == "n" && lower !in VOWELS && lower != 'n' && lower != '\'') {
            val nextRes = processChar("", lower)
            return RomajiStepResult("ん" + nextRes.committedKana, nextRes.pendingRomaji)
        }

        // Double consonant (e.g., kk, tt, ss, pp) -> 'っ' + single consonant
        if (pending.length == 1 && pending[0] == lower && lower in 'a'..'z' && lower !in VOWELS && lower != 'n') {
            return RomajiStepResult("っ", lower.toString())
        }

        // Check if combined is a prefix of any entry in ROMAJI_TABLE
        val isPrefix = ROMAJI_TABLE.keys.any { it.startsWith(combined) }
        if (isPrefix) {
            return RomajiStepResult("", combined)
        }

        // Otherwise flush pending or retry just the new char
        val retry = ROMAJI_TABLE[lower.toString()]
        return if (retry != null) {
            RomajiStepResult(pending + retry, "")
        } else if (lower in 'a'..'z') {
            val singlePrefix = ROMAJI_TABLE.keys.any { it.startsWith(lower.toString()) }
            if (singlePrefix) RomajiStepResult(pending, lower.toString())
            else RomajiStepResult(pending + lower, "")
        } else {
            RomajiStepResult(pending + ch, "")
        }
    }
}
