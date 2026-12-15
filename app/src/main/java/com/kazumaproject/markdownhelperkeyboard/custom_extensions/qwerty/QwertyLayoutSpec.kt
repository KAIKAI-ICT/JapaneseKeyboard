package com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty

import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode

enum class QwertySubMode {
    LETTERS,
    SYMBOLS_PAGE_1,
    SYMBOLS_PAGE_2
}

enum class QwertyBottomKeyKind {
    LAYOUT_SWITCH,
    ROMAJI_ABC_TOGGLE,
    SPACE,
    CONVERT,
    SYMBOL_TOGGLE,
    CURSOR_LEFT,
    CURSOR_RIGHT,
    ENTER
}

enum class QwertyAbcOffRomajiBehavior(val label: String) {
    HIDE("非表示"),
    ALLOW_ROMAJI("ローマ字へ切替"),
    SWITCH_TO_KANA("かな等へ切替")
}

/**
 * Pure Kotlin layout definitions and mode transitions for QWERTY number row,
 * 2-page ASCII/Japanese symbol layers (optimized for email, password, and URL input),
 * and the bottom utility row.
 */
object QwertyLayoutSpec {

    val NUMBER_ROW: List<Char> = listOf('1', '2', '3', '4', '5', '6', '7', '8', '9', '0')

    val LETTER_ROW_1: List<Char> = listOf('q', 'w', 'e', 'r', 't', 'y', 'u', 'i', 'o', 'p')
    val LETTER_ROW_2: List<Char> = listOf('a', 's', 'd', 'f', 'g', 'h', 'j', 'k', 'l')
    val LETTER_ROW_3: List<Char> = listOf('z', 'x', 'c', 'v', 'b', 'n', 'm')

    // Page 1: Frequently used email, password, URL, and punctuation ASCII symbols
    val SYMBOL_PAGE_1_ROW_1: List<String> = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
    val SYMBOL_PAGE_1_ROW_2: List<String> = listOf("*", "\"", "'", ":", ";", "!", "?", "=", "%")
    val SYMBOL_PAGE_1_ROW_3: List<String> = listOf("~", "^", "[", "]", "{", "}", "\\", ",", ".")

    // Page 2: Extended ASCII brackets/operators, currency, math, and Japanese punctuation
    val SYMBOL_PAGE_2_ROW_1: List<String> = listOf("`", "|", "<", ">", "¥", "€", "£", "°", "•", "…")
    val SYMBOL_PAGE_2_ROW_2: List<String> = listOf("「", "」", "『", "』", "【", "】", "（", "）", "〜")
    val SYMBOL_PAGE_2_ROW_3: List<String> = listOf("±", "×", "÷", "≠", "←", "→", "・", ",", ".")

    fun symbolRowsFor(subMode: QwertySubMode): List<List<String>> = when (subMode) {
        QwertySubMode.SYMBOLS_PAGE_1 -> listOf(
            SYMBOL_PAGE_1_ROW_1,
            SYMBOL_PAGE_1_ROW_2,
            SYMBOL_PAGE_1_ROW_3
        )
        QwertySubMode.SYMBOLS_PAGE_2 -> listOf(
            SYMBOL_PAGE_2_ROW_1,
            SYMBOL_PAGE_2_ROW_2,
            SYMBOL_PAGE_2_ROW_3
        )
        QwertySubMode.LETTERS -> emptyList()
    }

    fun toggleSymbolSubMode(current: QwertySubMode): QwertySubMode = when (current) {
        QwertySubMode.LETTERS -> QwertySubMode.SYMBOLS_PAGE_1
        QwertySubMode.SYMBOLS_PAGE_1,
        QwertySubMode.SYMBOLS_PAGE_2 -> QwertySubMode.LETTERS
    }

    fun toggleSymbolPage(current: QwertySubMode): QwertySubMode = when (current) {
        QwertySubMode.SYMBOLS_PAGE_1 -> QwertySubMode.SYMBOLS_PAGE_2
        QwertySubMode.SYMBOLS_PAGE_2,
        QwertySubMode.LETTERS -> QwertySubMode.SYMBOLS_PAGE_1
    }

    fun symbolPageBadge(subMode: QwertySubMode): String = when (subMode) {
        QwertySubMode.SYMBOLS_PAGE_2 -> "2/2"
        else -> "1/2"
    }

    fun returnToLettersLabel(mode: KeyboardInputMode): String = when (mode) {
        KeyboardInputMode.QWERTY_ROMAJI -> "あいう"
        else -> "ABC"
    }

    fun toggleRomajiEnglishTarget(
        currentMode: KeyboardInputMode,
        enabledModes: Set<KeyboardInputMode>,
        abcOffRomajiBehavior: QwertyAbcOffRomajiBehavior = QwertyAbcOffRomajiBehavior.HIDE
    ): KeyboardInputMode? = when (currentMode) {
        KeyboardInputMode.QWERTY_ROMAJI ->
            KeyboardInputMode.QWERTY_ENGLISH.takeIf { it in enabledModes }
        KeyboardInputMode.QWERTY_ENGLISH -> {
            if (KeyboardInputMode.QWERTY_ROMAJI in enabledModes) {
                KeyboardInputMode.QWERTY_ROMAJI
            } else {
                when (abcOffRomajiBehavior) {
                    QwertyAbcOffRomajiBehavior.HIDE -> null
                    QwertyAbcOffRomajiBehavior.ALLOW_ROMAJI -> KeyboardInputMode.QWERTY_ROMAJI
                    QwertyAbcOffRomajiBehavior.SWITCH_TO_KANA -> {
                        if (KeyboardInputMode.TENKEY_FLICK in enabledModes) {
                            KeyboardInputMode.TENKEY_FLICK
                        } else {
                            KeyboardInputMode.entries.firstOrNull {
                                it in enabledModes && it != KeyboardInputMode.QWERTY_ENGLISH
                            }
                        }
                    }
                }
            }
        }
        else -> null
    }

    fun romajiEnglishToggleLabel(
        currentMode: KeyboardInputMode,
        enabledModes: Set<KeyboardInputMode> = KeyboardInputMode.entries.toSet(),
        abcOffRomajiBehavior: QwertyAbcOffRomajiBehavior = QwertyAbcOffRomajiBehavior.HIDE
    ): String {
        val target = toggleRomajiEnglishTarget(currentMode, enabledModes, abcOffRomajiBehavior)
        return when (target) {
            KeyboardInputMode.QWERTY_ENGLISH -> "ABC"
            KeyboardInputMode.QWERTY_ROMAJI -> "ローマ"
            null -> when (currentMode) {
                KeyboardInputMode.QWERTY_ROMAJI -> "ABC"
                KeyboardInputMode.QWERTY_ENGLISH -> "ローマ"
                else -> "ABC"
            }
            else -> target.shortLabel
        }
    }

    fun bottomUtilityRowKeys(
        currentMode: KeyboardInputMode,
        enabledModes: Set<KeyboardInputMode>,
        abcOffRomajiBehavior: QwertyAbcOffRomajiBehavior = QwertyAbcOffRomajiBehavior.HIDE
    ): List<QwertyBottomKeyKind> = buildList {
        add(QwertyBottomKeyKind.LAYOUT_SWITCH)
        if (toggleRomajiEnglishTarget(currentMode, enabledModes, abcOffRomajiBehavior) != null) {
            add(QwertyBottomKeyKind.ROMAJI_ABC_TOGGLE)
        }
        add(QwertyBottomKeyKind.SPACE)
        add(QwertyBottomKeyKind.CONVERT)
        add(QwertyBottomKeyKind.SYMBOL_TOGGLE)
        add(QwertyBottomKeyKind.CURSOR_LEFT)
        add(QwertyBottomKeyKind.CURSOR_RIGHT)
        add(QwertyBottomKeyKind.ENTER)
    }

    fun resolvePunctuationOutput(
        mode: KeyboardInputMode,
        subMode: QwertySubMode,
        asciiPunctuation: String
    ): String {
        if (subMode == QwertySubMode.LETTERS && mode == KeyboardInputMode.QWERTY_ROMAJI) {
            return when (asciiPunctuation) {
                "," -> "、"
                "." -> "。"
                else -> asciiPunctuation
            }
        }
        return asciiPunctuation
    }
}
