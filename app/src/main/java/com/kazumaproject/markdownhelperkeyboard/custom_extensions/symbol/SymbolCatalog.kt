package com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol

import kotlinx.serialization.Serializable

@Serializable
enum class SymbolCategory(val label: String) {
    EMOJI("絵文字"),
    KAOMOJI("顔文字"),
    SYMBOL("記号")
}

data class SymbolGenre(
    val id: String,
    val label: String,
    val items: List<String>
)

object SymbolCatalog {

    const val OTHER_GENRE_LABEL = "その他"

    val EMOJI_GENRES: List<SymbolGenre> = listOf(
        SymbolGenre(
            id = "emoji_smile",
            label = "表情・感情",
            items = listOf(
                "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "😉",
                "😊", "😇", "🥰", "😍", "🤩", "😘", "😋", "😛", "😜", "🤪",
                "🤔", "🤨", "😐", "😑", "😶", "😏", "😒", "🙄", "😬", "😌",
                "😔", "😪", "😴", "😷", "🤒", "🤕", "🥹", "🥺", "😢", "😭",
                "😤", "😠", "😡", "🤯", "😳", "🥵", "🥶", "😱", "😨", "😰",
                "🤗", "🤭", "🤫", "🫡", "🫠", "🫤", "😮‍💨", "🥳", "😎", "🤓"
            )
        ),
        SymbolGenre(
            id = "emoji_people",
            label = "人・手",
            items = listOf(
                "👍", "👎", "👌", "🤌", "🤏", "✌️", "🤞", "🫰", "🤟", "🤘",
                "🤙", "👈", "👉", "👆", "👇", "☝️", "👋", "🤚", "🖐️", "✋",
                "👏", "🙌", "🫶", "👐", "🤲", "🤝", "🙏", "✍️", "💪", "👀",
                "🙇", "🙋", "💁", "🙆", "🙅", "🤷", "🤦", "🧑‍💻", "🧑‍🎨", "🎉"
            )
        ),
        SymbolGenre(
            id = "emoji_nature",
            label = "動物・自然",
            items = listOf(
                "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐨", "🐯",
                "🦁", "🐮", "🐷", "🐸", "🐵", "🐔", "🐧", "🐦", "🐤", "🦉",
                "🦋", "🐝", "🐞", "🐢", "🐬", "🐳", "🦈", "🐙", "🌸", "🌺",
                "🌻", "🌷", "🌹", "🍀", "🌿", "🍁", "🍂", "🌲", "🌈", "☀️",
                "🌤️", "⛅", "🌧️", "⛈️", "❄️", "🌙", "⭐", "🌟", "✨", "🔥"
            )
        ),
        SymbolGenre(
            id = "emoji_food",
            label = "食べ物",
            items = listOf(
                "🍎", "🍊", "🍋", "🍌", "🍉", "🍇", "🍓", "🍑", "🍒", "🥝",
                "🍅", "🥑", "🥦", "🌽", "🍞", "🥐", "🥖", "🧀", "🥚", "🍳",
                "🍔", "🍟", "🍕", "🌭", "🥪", "🍙", "🍚", "🍛", "🍜", "🍝",
                "🍣", "🍤", "🍥", "🍡", "🍢", "🍰", "🎂", "🍮", "🍩", "🍪",
                "🍫", "🍵", "☕", "🧋", "🍺", "🍻", "🥂", "🍷", "🧃", "🧊"
            )
        ),
        SymbolGenre(
            id = "emoji_travel",
            label = "乗り物・場所",
            items = listOf(
                "🚗", "🚕", "🚙", "🚌", "🚎", "🚑", "🚒", "🚓", "🚲", "🛵",
                "🚄", "🚅", "🚆", "🚇", "🚊", "🚉", "✈️", "🛫", "🛬", "🚀",
                "🛸", "⛵", "🚢", "🏠", "🏡", "🏢", "🏣", "🏥", "🏫", "🏬",
                "🏯", "🏰", "⛩️", "🗼", "🗽", "🗻", "🏖️", "🏕️", "🏞️", "🇯🇵"
            )
        ),
        SymbolGenre(
            id = "emoji_objects",
            label = "物・記号",
            items = listOf(
                "📱", "💻", "⌨️", "🖥️", "🖨️", "📷", "🎥", "🎧", "🎤", "🎵",
                "🎶", "🔔", "🔕", "📢", "💡", "🔦", "🔋", "🔌", "📝", "📖",
                "📚", "📅", "📆", "📌", "📍", "📎", "✂️", "✏️", "🖊️", "🔍",
                "🔒", "🔓", "🔑", "⚙️", "🛠️", "🎁", "🎈", "🏆", "✅", "❌",
                "⚠️", "ℹ️", "❓", "❗", "⭕", "❤️", "🧡", "💛", "💚", "💙",
                "💜", "🖤", "🤍", "💯", "💢", "💤", "💬", "💭", "⚡", "⏰"
            )
        )
    )

    val KAOMOJI_GENRES: List<SymbolGenre> = listOf(
        SymbolGenre(
            id = "kaomoji_greeting",
            label = "挨拶・お辞儀",
            items = listOf(
                "m(_ _)m",
                "(*･ω･)*_ _)ﾍﾟｺﾘ",
                "(o_ _)o",
                "( ´ ▽ ` )ﾉ",
                "(｡･ω･)ﾉﾞ",
                "ヾ(･ω･`｡)",
                "(*ﾟ▽ﾟ)ﾉ",
                "(｀・ω・´)ゞ",
                "お疲れ様です(o_ _)o",
                "よろしく( ´∀｀)"
            )
        ),
        SymbolGenre(
            id = "kaomoji_joy",
            label = "喜び・笑顔",
            items = listOf(
                "(´∀｀)",
                "(≧▽≦)",
                "(*^▽^*)",
                "＼(^o^)／",
                "ヽ(=´▽`=)ﾉ",
                "(*´ω｀*)",
                "٩(ˊᗜˋ*)و",
                "(・∀・)",
                "(*´∀`*)",
                "(*≧∀≦*)",
                "(ﾉ´∀｀*)",
                "(●´ω｀●)"
            )
        ),
        SymbolGenre(
            id = "kaomoji_surprise",
            label = "驚き・照れ",
            items = listOf(
                "(ﾟдﾟ)！",
                "(；ﾟДﾟ)",
                "Σ(ﾟДﾟ)",
                "(*/ω＼*)",
                "(//∇//)",
                "(*ﾉωﾉ)",
                "(゜o゜)",
                "∑(ﾟ◇ﾟ///)",
                "(･o･;)",
                "(*ﾟﾛﾟ)"
            )
        ),
        SymbolGenre(
            id = "kaomoji_cry",
            label = "泣き・困り",
            items = listOf(
                "(´；ω；｀)",
                "(；´Д｀)",
                "(>_<)",
                "(ToT)",
                "(ノД`)・゜・。",
                "(´・ω・｀)",
                "(´･_･`)",
                "( ；∀；)",
                "(｡•́︿•̀｡)",
                "(´-﹏-`；)"
            )
        ),
        SymbolGenre(
            id = "kaomoji_angry",
            label = "怒り",
            items = listOf(
                "(`・ω・´)",
                "(╬ﾟдﾟ)",
                "(#ﾟДﾟ)",
                "(｀Δ´)",
                "(`Д´)ﾉ",
                "(メ｀皿´)",
                "(-_-メ)",
                "( *｀ω´)",
                "(╬`益´)",
                "(#･∀･)"
            )
        ),
        SymbolGenre(
            id = "kaomoji_cheer",
            label = "応援・文字装飾",
            items = listOf(
                "(*•̀ᴗ•́*)و ̑̑",
                "٩( 'ω' )و",
                "(๑•̀ㅂ•́)و✧",
                "ヾ(｡･ω･｡)",
                "(￣ー￣)ｂ",
                "♪( ´▽｀)",
                "(っ'ヮ'c)",
                "✧*｡٩(ˊᗜˋ*)و✧*｡",
                "φ(．． )",
                "φ(ﾟ▽ﾟ*)♪"
            )
        )
    )

    val SYMBOL_GENRES: List<SymbolGenre> = listOf(
        SymbolGenre(
            id = "symbol_brackets",
            label = "括弧",
            items = listOf(
                "「", "」", "『", "』", "【", "】", "（", "）",
                "〔", "〕", "［", "］", "｛", "｝", "〈", "〉",
                "《", "》", "“", "”", "‘", "’", "(", ")", "[", "]", "{", "}"
            )
        ),
        SymbolGenre(
            id = "symbol_punctuation",
            label = "句読点・約物",
            items = listOf(
                "、", "。", "・", "…", "‥", "※", "〒", "々",
                "！", "？", "！？", "！！", "〜", "ー", "〃", "〆",
                "ゝ", "ゞ", "： ", "：", "；", "／", "＼", "＆", "＠", "＃", "｜", "＿"
            ).map { it.trim() }.distinct()
        ),
        SymbolGenre(
            id = "symbol_arrows",
            label = "矢印",
            items = listOf(
                "→", "←", "↑", "↓", "⇒", "⇐", "⇑", "⇓",
                "⇔", "↔", "↗", "↘", "↙", "↖", "⇄", "⇅",
                "▶", "◀", "▲", "▼", "▷", "◁"
            )
        ),
        SymbolGenre(
            id = "symbol_math",
            label = "数式・単位",
            items = listOf(
                "＋", "－", "±", "×", "÷", "＝", "≠", "≒",
                "＜", "＞", "≤", "≥", "∞", "∑", "√", "π",
                "°", "℃", "℉", "％", "‰", "¥", "$", "€",
                "¢", "£", "α", "β", "γ", "Δ", "Ω"
            )
        ),
        SymbolGenre(
            id = "symbol_stars",
            label = "星・装飾",
            items = listOf(
                "★", "☆", "♪", "♫", "♬", "♭", "♯", "◆",
                "◇", "●", "○", "◎", "■", "□", "▲", "△",
                "▼", "▽", "♡", "♥", "♦", "♣", "♠", "✿",
                "❀", "❁", "✽", "✦", "✧", "✔", "✘"
            )
        )
    )

    fun fixedGenresFor(category: SymbolCategory): List<SymbolGenre> = when (category) {
        SymbolCategory.EMOJI -> EMOJI_GENRES
        SymbolCategory.KAOMOJI -> KAOMOJI_GENRES
        SymbolCategory.SYMBOL -> SYMBOL_GENRES
    }

    /**
     * Combines curated fixed genres with dictionary-backed items.
     * Any non-blank dictionary item not already present in the curated genres is
     * deduplicated and appended into an "その他" genre without disturbing fixed genres.
     */
    fun buildGenres(
        category: SymbolCategory,
        extraDictionaryItems: List<String> = emptyList()
    ): List<SymbolGenre> {
        val base = fixedGenresFor(category)
        if (extraDictionaryItems.isEmpty()) return base

        val known = HashSet<String>(256)
        base.forEach { genre -> known.addAll(genre.items) }

        val extras = ArrayList<String>()
        val seenExtras = HashSet<String>()
        for (raw in extraDictionaryItems) {
            if (raw.isBlank()) continue
            if (raw !in known && seenExtras.add(raw)) {
                extras.add(raw)
            }
        }

        if (extras.isEmpty()) return base
        return base + SymbolGenre(
            id = "${category.name.lowercase()}_other",
            label = OTHER_GENRE_LABEL,
            items = extras
        )
    }

    /**
     * Determines whether an item requires wide cell rendering (such as kaomoji or multi-char text)
     * so long strings are never clipped inside narrow 1-char emoji/symbol grid columns.
     */
    fun isWideDisplayText(text: String, category: SymbolCategory? = null): Boolean {
        if (category == SymbolCategory.KAOMOJI) return true
        val cpCount = text.codePointCount(0, text.length)
        if (category == SymbolCategory.EMOJI) return false
        if (category == SymbolCategory.SYMBOL) return cpCount >= 3
        return cpCount >= 3
    }
}
