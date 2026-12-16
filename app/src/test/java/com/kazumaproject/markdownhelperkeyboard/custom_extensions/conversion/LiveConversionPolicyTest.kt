package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_CONVERSION
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_EXACT_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_PARTIAL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LiveConversionPolicyTest {

    private fun cand(surface: String, type: Byte = CANDIDATE_TYPE_EXACT_DICTIONARY) = Candidate(
        string = surface,
        type = type,
        length = 3u,
        score = 100
    )

    @Test
    fun liveConversionPreviewsTopFullCandidateAutomatically() {
        val preview = LiveConversionPolicy.resolveComposingPreview(
            reading = "きょう",
            pendingRomaji = "h",
            candidates = listOf(cand("一部", CANDIDATE_TYPE_PARTIAL), cand("今日")),
            liveConversionEnabled = true,
            isEnglishMode = false,
            isSegmentAdjusted = false,
            isManuallyConverting = false,
            selectedCandidateIndex = 0
        )
        assertEquals("今日h", preview)
    }

    @Test
    fun liveConversionDisabledShowsRawHiraganaUntilManualConvert() {
        val preview = LiveConversionPolicy.resolveComposingPreview(
            reading = "きょう",
            pendingRomaji = "",
            candidates = listOf(cand("今日", CANDIDATE_TYPE_CONVERSION)),
            liveConversionEnabled = false,
            isEnglishMode = false,
            isSegmentAdjusted = false,
            isManuallyConverting = false,
            selectedCandidateIndex = 0
        )
        assertEquals("きょう", preview)
    }

    @Test
    fun resolveCandidateForCommitUsesTopCandidateWhenLiveConversionEnabled() {
        val list = listOf(cand("今日"), cand("京"))
        val commit = LiveConversionPolicy.resolveCandidateForCommit(
            candidates = list,
            selectedCandidateIndex = 0,
            isManuallyConverting = false,
            liveConversionEnabled = true,
            isEnglishMode = false,
            isSegmentAdjusted = false
        )
        assertEquals("今日", commit?.string)

        val disabledCommit = LiveConversionPolicy.resolveCandidateForCommit(
            candidates = list,
            selectedCandidateIndex = 0,
            isManuallyConverting = false,
            liveConversionEnabled = false,
            isEnglishMode = false,
            isSegmentAdjusted = false
        )
        assertNull(disabledCommit)
    }

    @Test
    fun buildRomajiLatinVariantsDeduplicatesLowerTitleUpper() {
        assertEquals(listOf("sumire", "Sumire", "SUMIRE"), LiveConversionPolicy.buildRomajiLatinVariants("sumire"))
        assertEquals(emptyList<String>(), LiveConversionPolicy.buildRomajiLatinVariants("123"))
    }
}
