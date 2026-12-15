package com.kazumaproject.core.domain.extensions

fun String.toHankakuAlphabet(): String = buildString(length) {
    for (ch in this@toHankakuAlphabet) {
        when (ch) {
            in 'Ａ'..'Ｚ' -> append((ch.code - 'Ａ'.code + 'A'.code).toChar())
            in 'ａ'..'ｚ' -> append((ch.code - 'ａ'.code + 'a'.code).toChar())
            in '０'..'９' -> append((ch.code - '０'.code + '0'.code).toChar())
            '　' -> append(' ')
            else -> append(ch)
        }
    }
}

fun String.toZenkakuAlphabet(): String = buildString(length) {
    for (ch in this@toZenkakuAlphabet) {
        when (ch) {
            in 'A'..'Z' -> append((ch.code - 'A'.code + 'Ａ'.code).toChar())
            in 'a'..'z' -> append((ch.code - 'a'.code + 'ａ'.code).toChar())
            in '0'..'9' -> append((ch.code - '0'.code + '０'.code).toChar())
            ' ' -> append('　')
            else -> append(ch)
        }
    }
}

fun Char.isFullWidthNumericSymbol(): Boolean =
    this in '０'..'９' || this in setOf('＋', '－', '＊', '／', '＝', '％', '．', '，', '￥', '＃', '＠')

fun Char.isHalfWidthNumericSymbol(): Boolean =
    this in '0'..'9' || this in setOf('+', '-', '*', '/', '=', '%', '.', ',', '$', '#', '@')

fun String.hiraganaToKatakana(): String = buildString(length) {
    for (ch in this@hiraganaToKatakana) {
        when (ch) {
            'ゔ' -> append('ヴ')
            'ゐ' -> append('ヰ')
            'ゑ' -> append('ヱ')
            in 'ぁ'..'ん' -> append((ch.code + 0x60).toChar())
            else -> append(ch)
        }
    }
}

private val HALF_WIDTH_KATAKANA_MAP = mapOf(
    'あ' to "ｱ", 'い' to "ｲ", 'う' to "ｳ", 'え' to "ｴ", 'お' to "ｵ",
    'ぁ' to "ｧ", 'ぃ' to "ｨ", 'ぅ' to "ｩ", 'ぇ' to "ｪ", 'ぉ' to "ｫ",
    'か' to "ｶ", 'き' to "ｷ", 'く' to "ｸ", 'け' to "ｹ", 'こ' to "ｺ",
    'が' to "ｶﾞ", 'ぎ' to "ｷﾞ", 'ぐ' to "ｸﾞ", 'げ' to "ｹﾞ", 'ご' to "ｺﾞ",
    'さ' to "ｻ", 'し' to "ｼ", 'す' to "ｽ", 'せ' to "ｾ", 'そ' to "ｿ",
    'ざ' to "ｻﾞ", 'じ' to "ｼﾞ", 'ず' to "ｽﾞ", 'ぜ' to "ｾﾞ", 'ぞ' to "ｿﾞ",
    'た' to "ﾀ", 'ち' to "ﾁ", 'つ' to "ﾂ", 'て' to "ﾃ", 'と' to "ﾄ",
    'だ' to "ﾀﾞ", 'ぢ' to "ﾁﾞ", 'づ' to "ﾂﾞ", 'で' to "ﾃﾞ", 'ど' to "ﾄﾞ",
    'っ' to "ｯ",
    'な' to "ﾅ", 'に' to "ﾆ", 'ぬ' to "ﾇ", 'ね' to "ﾈ", 'の' to "ﾉ",
    'は' to "ﾊ", 'ひ' to "ﾋ", 'ふ' to "ﾌ", 'へ' to "ﾍ", 'ほ' to "ﾎ",
    'ば' to "ﾊﾞ", 'び' to "ﾋﾞ", 'ぶ' to "ﾌﾞ", 'べ' to "ﾍﾞ", 'ぼ' to "ﾎﾞ",
    'ぱ' to "ﾊﾟ", 'ぴ' to "ﾋﾟ", 'ぷ' to "ﾌﾟ", 'ぺ' to "ﾍﾟ", 'ぽ' to "ﾎﾟ",
    'ま' to "ﾏ", 'み' to "ﾐ", 'む' to "ﾑ", 'め' to "ﾒ", 'も' to "ﾓ",
    'や' to "ﾔ", 'ゆ' to "ﾕ", 'よ' to "ﾖ",
    'ゃ' to "ｬ", 'ゅ' to "ｭ", 'ょ' to "ｮ",
    'ら' to "ﾗ", 'り' to "ﾘ", 'る' to "ﾙ", 'れ' to "ﾚ", 'ろ' to "ﾛ",
    'わ' to "ﾜ", 'を' to "ｦ", 'ん' to "ﾝ",
    'ゔ' to "ｳﾞ", 'ー' to "ｰ", '、' to "､", '。' to "｡", '「' to "｢", '」' to "｣", '・' to "･",
)

fun String.hiraganaToHalfWidthKatakana(): String = buildString(length * 2) {
    for (ch in this@hiraganaToHalfWidthKatakana) {
        append(HALF_WIDTH_KATAKANA_MAP[ch] ?: ch.toString())
    }
}

private val KANA_CYCLE_MAP = mapOf(
    'あ' to 'ぁ', 'ぁ' to 'あ',
    'い' to 'ぃ', 'ぃ' to 'い',
    'う' to 'ぅ', 'ぅ' to 'ヴ'.let { 'ゔ' }, 'ゔ' to 'う',
    'え' to 'ぇ', 'ぇ' to 'え',
    'お' to 'ぉ', 'ぉ' to 'お',
    'か' to 'が', 'が' to 'か',
    'き' to 'ぎ', 'ぎ' to 'き',
    'く' to 'ぐ', 'ぐ' to 'く',
    'け' to 'げ', 'げ' to 'け',
    'こ' to 'ご', 'ご' to 'こ',
    'さ' to 'ざ', 'ざ' to 'さ',
    'し' to 'じ', 'じ' to 'し',
    'す' to 'ず', 'ず' to 'す',
    'せ' to 'ぜ', 'ぜ' to 'せ',
    'そ' to 'ぞ', 'ぞ' to 'そ',
    'た' to 'だ', 'だ' to 'た',
    'ち' to 'ぢ', 'ぢ' to 'ち',
    'つ' to 'っ', 'っ' to 'づ', 'づ' to 'つ',
    'て' to 'で', 'で' to 'て',
    'と' to 'ど', 'ど' to 'と',
    'は' to 'ば', 'ば' to 'ぱ', 'ぱ' to 'は',
    'ひ' to 'び', 'び' to 'ぴ', 'ぴ' to 'ひ',
    'ふ' to 'ぶ', 'ぶ' to 'ぷ', 'ぷ' to 'ふ',
    'へ' to 'べ', 'べ' to 'ぺ', 'ぺ' to 'へ',
    'ほ' to 'ぼ', 'ぼ' to 'ぽ', 'ぽ' to 'ほ',
    'や' to 'ゃ', 'ゃ' to 'や',
    'ゆ' to 'ゅ', 'ゅ' to 'ゆ',
    'よ' to 'ょ', 'ょ' to 'よ',
    'わ' to 'ゎ', 'ゎ' to 'わ',
)

fun Char.cycleKanaModifier(): Char = KANA_CYCLE_MAP[this] ?: this
