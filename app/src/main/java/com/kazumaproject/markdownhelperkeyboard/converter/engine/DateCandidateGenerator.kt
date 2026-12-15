package com.kazumaproject.markdownhelperkeyboard.converter.engine

import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_DATE
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_ERA
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_TIME
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate
import com.kazumaproject.markdownhelperkeyboard.converter.date.DateCandidateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DateCandidateGenerator {
    fun generate(
        input: String,
        calendar: Calendar = Calendar.getInstance()
    ): List<Candidate> {
        val len = input.length
        val cal = calendar
        val candidates = ArrayList<Candidate>()

        fun addDateForOffset(offsetDays: Int) {
            val target = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offsetDays) }
            val y = target.get(Calendar.YEAR)
            val m = target.get(Calendar.MONTH) + 1
            val d = target.get(Calendar.DAY_OF_MONTH)
            val reiwa = y - 2018
            val weekday = SimpleDateFormat("E", Locale.JAPANESE).format(target.time)
            candidates += dateCandidate("${y}年${m}月${d}日", len, 4000, DateCandidateFormat.JAPANESE_DATE)
            candidates += dateCandidate(String.format(Locale.US, "%04d-%02d-%02d", y, m, d), len, 4100, DateCandidateFormat.ISO_DATE)
            candidates += dateCandidate(String.format(Locale.US, "%04d/%02d/%02d", y, m, d), len, 4150, DateCandidateFormat.ISO_DATE)
            candidates += dateCandidate("令和${reiwa}年${m}月${d}日", len, 4200, DateCandidateFormat.JAPANESE_ERA)
            candidates += dateCandidate("${m}月${d}日($weekday)", len, 4250, DateCandidateFormat.WEEKDAY)
        }

        when (input) {
            "きょう", "今日", "ひづけ", "日付" -> addDateForOffset(0)
            "あした", "あす", "明日" -> addDateForOffset(1)
            "あさって", "明後日" -> addDateForOffset(2)
            "きのう", "昨日" -> addDateForOffset(-1)
            "おととい", "一昨日" -> addDateForOffset(-2)
            "いま", "じかん", "じこく", "時間" -> {
                val h = cal.get(Calendar.HOUR_OF_DAY)
                val min = cal.get(Calendar.MINUTE)
                candidates += Candidate(
                    string = String.format(Locale.US, "%02d:%02d", h, min),
                    type = CANDIDATE_TYPE_TIME,
                    length = len.toUByte(),
                    score = 4000,
                    dateFormat = DateCandidateFormat.TIME_24H,
                    fullLength = len
                )
                candidates += Candidate(
                    string = "${h}時${min}分",
                    type = CANDIDATE_TYPE_TIME,
                    length = len.toUByte(),
                    score = 4100,
                    dateFormat = DateCandidateFormat.TIME_24H,
                    fullLength = len
                )
            }
            "ことし", "今年" -> {
                val y = cal.get(Calendar.YEAR)
                val reiwa = y - 2018
                candidates += Candidate(
                    string = "${y}年",
                    type = CANDIDATE_TYPE_ERA,
                    length = len.toUByte(),
                    score = 4000,
                    dateFormat = DateCandidateFormat.JAPANESE_ERA,
                    fullLength = len
                )
                candidates += Candidate(
                    string = "令和${reiwa}年",
                    type = CANDIDATE_TYPE_ERA,
                    length = len.toUByte(),
                    score = 4100,
                    dateFormat = DateCandidateFormat.JAPANESE_ERA,
                    fullLength = len
                )
            }
            "らいねん", "来年" -> {
                val y = cal.get(Calendar.YEAR) + 1
                val reiwa = y - 2018
                candidates += Candidate("${y}年", CANDIDATE_TYPE_ERA, len.toUByte(), 4000, dateFormat = DateCandidateFormat.JAPANESE_ERA, fullLength = len)
                candidates += Candidate("令和${reiwa}年", CANDIDATE_TYPE_ERA, len.toUByte(), 4100, dateFormat = DateCandidateFormat.JAPANESE_ERA, fullLength = len)
            }
        }
        return candidates
    }

    private fun dateCandidate(text: String, len: Int, score: Int, format: DateCandidateFormat) = Candidate(
        string = text,
        type = if (format == DateCandidateFormat.JAPANESE_ERA) CANDIDATE_TYPE_ERA else CANDIDATE_TYPE_DATE,
        length = len.toUByte(),
        score = score,
        dateFormat = format,
        fullLength = len
    )
}
