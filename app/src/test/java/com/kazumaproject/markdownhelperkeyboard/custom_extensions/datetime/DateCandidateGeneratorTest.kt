package com.kazumaproject.markdownhelperkeyboard.custom_extensions.datetime

import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_EXACT_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate
import com.kazumaproject.markdownhelperkeyboard.converter.engine.DateCandidateGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class DateCandidateGeneratorTest {

    private fun fixedCalendar(): Calendar = Calendar.getInstance(Locale.JAPAN).apply {
        set(2026, Calendar.DECEMBER, 14, 9, 5, 0)
        set(Calendar.MILLISECOND, 0)
    }

    @Test
    fun asuGeneratesSameTomorrowCandidatesAsAshita() {
        val asu = DateCandidateGenerator.generate("あす", fixedCalendar())
        val ashita = DateCandidateGenerator.generate("あした", fixedCalendar())

        assertTrue(asu.isNotEmpty())
        assertEquals(ashita.map { it.string }, asu.map { it.string })
        assertTrue(asu.any { it.string == "2026年12月15日" })
        assertTrue(asu.any { it.string == "2026-12-15" })
        assertTrue(asu.any { it.string == "2026/12/15" })
        assertTrue(asu.any { it.string == "令和8年12月15日" })
    }

    @Test
    fun kyouKinouAndImaGenerateExpectedRelativeCandidates() {
        val kyou = DateCandidateGenerator.generate("きょう", fixedCalendar())
        val kinou = DateCandidateGenerator.generate("きのう", fixedCalendar())
        val ima = DateCandidateGenerator.generate("いま", fixedCalendar())

        assertTrue(kyou.any { it.string == "2026年12月14日" })
        assertTrue(kinou.any { it.string == "2026年12月13日" })
        assertTrue(ima.any { it.string == "09:05" })
        assertTrue(ima.any { it.string == "9時5分" })
    }

    @Test
    fun featureD2AndFeatureETogglesAreIndependent() {
        val base = listOf(Candidate("明日", CANDIDATE_TYPE_EXACT_DICTIONARY, 2u, 100, yomi = "あす"))
        // "あす" -> 13 -> valid date 1/3 ("1/3", "1月3日", "13日") and time ("13時", "13分") when D/D2 is ON even if E is OFF
        val d2OnlyForAsu = KanaReadingDateTimeConverter.appendDateTimeAfterNormalCandidates(
            normalCandidates = base,
            reading = "あす",
            enabled = true,
            isEnglishMode = false
        )
        assertEquals(listOf("明日", "1/3", "1月3日", "13日", "13時", "13分"), d2OnlyForAsu.map { it.string })

        // When D/D2 is OFF, relative E candidates for "あす" remain unaffected and D/D2 are omitted
        val eOnlyForAsu = DateCandidateGenerator.generate("あす", fixedCalendar())
        val withD2Off = KanaReadingDateTimeConverter.appendDateTimeAfterNormalCandidates(
            normalCandidates = eOnlyForAsu,
            reading = "あす",
            enabled = false,
            isEnglishMode = false
        )
        assertEquals(eOnlyForAsu.map { it.string }, withD2Off.map { it.string })
    }
}
