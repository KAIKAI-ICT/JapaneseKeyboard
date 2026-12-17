package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnglishSpellCorrectorTest {

    @Test
    fun generatesTranspositionDeletionAndQwertyNeighborVariants() {
        val tehVariants = EnglishSpellCorrector.generateQueryVariants("teh")
        assertTrue(tehVariants.contains("the"))

        val extraVariants = EnglishSpellCorrector.generateQueryVariants("helllo")
        assertTrue(extraVariants.contains("hello"))

        val adjVariants = EnglishSpellCorrector.generateQueryVariants("gello")
        assertTrue(adjVariants.contains("hello"))
    }

    @Test
    fun qwertyAdjacentTypoCostsLessThanDistantTypo() {
        val adjacentDist = EnglishSpellCorrector.weightedEditDistance("gello", "hello")
        val distantDist = EnglishSpellCorrector.weightedEditDistance("zello", "hello")
        assertTrue("Expected g->h ($adjacentDist) < z->h ($distantDist)", adjacentDist < distantDist)
    }

    @Test
    fun rankCorrectionsPutsClosestMatchFirstAndExcludesExactOrTooFarWords() {
        val pool = listOf(
            "the" to 1200,
            "tea" to 1200,
            "then" to 1400,
            "teh" to 9999,
            "banana" to 1000
        )
        val ranked = EnglishSpellCorrector.rankCorrections("teh", pool, maxResults = 3)
        assertTrue(ranked.isNotEmpty())
        assertEquals("the", ranked.first().word)
        assertTrue(ranked.none { it.word == "teh" || it.word == "banana" })
    }
}
