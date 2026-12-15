package com.kazumaproject.markdownhelperkeyboard.converter.date

enum class DateCandidateFormat(val label: String) {
    ISO_DATE("ISO"),
    JAPANESE_DATE("和暦/日付"),
    JAPANESE_ERA("元号"),
    TIME_24H("時刻"),
    WEEKDAY("曜日")
}
