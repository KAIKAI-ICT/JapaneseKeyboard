package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import com.kazumaproject.markdownhelperkeyboard.converter.engine.LoudsTripleDictionary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipInputStream

class BundledLanguageAssetsTest {

    private fun assetFile(relPath: String): File {
        val candidates = listOf(
            File("src/main/assets/$relPath"),
            File("app/src/main/assets/$relPath")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Asset file not found: $relPath from ${File(".").absolutePath}")
    }

    @Test
    fun loadsAllBundledGnkjNgramTablesAndScoresBigramAndUnigram() {
        val scorer = GnkjNgramLoader.buildScorer(
            ngramBytes = assetFile("ngram/system_ngram.dat").readBytes(),
            unigramBytes = assetFile("ngram/system_ngram_unigram.dat").readBytes(),
            standaloneUnigramBytes = assetFile("ngram/system_ngram_standalone_unigram.dat").readBytes()
        )

        assertEquals(1715, scorer.ngrams.size)
        assertEquals(471, scorer.unigrams.size)
        assertEquals(9, scorer.standaloneUnigrams.size)
        assertTrue(scorer.unigrams.contains("VAR"))
        assertTrue(scorer.standaloneUnigrams.contains("ごと"))

        val boosted = scorer.scoreSegments(listOf("て", "感じ"))
        assertTrue("Expected bigram bonus (< 0), got $boosted", boosted <= -NgramScorer.BIGRAM_BONUS)
        assertTrue(scorer.nextWords("て").contains("感じ"))
    }

    @Test
    fun loadsMozcSegmenterAndNodeAttributesAndScoresBoundaries() {
        val table = MozcSegmenterTable.load(
            segmenterBytes = assetFile("mozc/segmenter.dat").readBytes(),
            nodeAttributeBytes = assetFile("mozc/node_attribute_by_lid.dat").readBytes()
        )
        assertNotNull(table)
        requireNotNull(table)

        assertTrue(table.isBoundary(0, 1851))
        assertTrue(table.isBoundary(1851, 0))
        assertTrue(table.startsWithParticle(369))
        assertFalse(table.startsWithParticle(1851))
        assertTrue(table.prefixPenalty(369) > table.prefixPenalty(1851))
        assertTrue(table.boundaryCostAdjustment(0, 369) > table.boundaryCostAdjustment(0, 1851))
    }

    @Test
    fun loadsZeroQueryAndNumberTablesAndPredictsCounters() {
        val zeroQuery = ZeroQueryDictionary.load(
            generalStrings = assetFile("mozc/zero_query/zero_query_string.data").readBytes(),
            generalTokens = assetFile("mozc/zero_query/zero_query_token.data").readBytes(),
            numberStrings = assetFile("mozc/zero_query/zero_query_number_string.data").readBytes(),
            numberTokens = assetFile("mozc/zero_query/zero_query_number_token.data").readBytes()
        )

        val emailSuggestions = zeroQuery.predictNext("@", includeEmojiAndEmoticon = true)
        assertTrue(emailSuggestions.contains("gmail.com"))

        val numberSuggestions = zeroQuery.predictNext("2026", includeEmojiAndEmoticon = false)
        assertTrue(numberSuggestions.isNotEmpty())
        assertTrue(numberSuggestions.any { it in setOf("年", "円", "時", "人", "分", "件") })

        val withoutEmoji = zeroQuery.predictNext("100点", includeEmojiAndEmoticon = false)
        assertFalse(withoutEmoji.contains("💯"))
        val withEmoji = zeroQuery.predictNext("100点", includeEmojiAndEmoticon = true)
        assertTrue(withEmoji.contains("💯"))
    }

    @Test
    fun loadsBundledEnglishReadingLoudsDictionary() {
        fun openZip(relPath: String) = ZipInputStream(assetFile(relPath).inputStream()).apply { nextEntry }
        val dict = openZip("english_reading/yomi.dat.zip").use { y ->
            openZip("english_reading/tango.dat.zip").use { t ->
                openZip("english_reading/token.dat.zip").use { k ->
                    LoudsTripleDictionary.loadFromStreams(y, t, k)
                }
            }
        }
        assertTrue(dict.sampleAllSurfaces(20).isNotEmpty())
    }
}
