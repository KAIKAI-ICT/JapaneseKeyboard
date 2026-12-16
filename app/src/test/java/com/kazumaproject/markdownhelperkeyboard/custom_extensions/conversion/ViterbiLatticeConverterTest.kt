package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import com.kazumaproject.markdownhelperkeyboard.converter.engine.LoudsTripleDictionary
import com.kazumaproject.markdownhelperkeyboard.converter.engine.PosTable
import com.kazumaproject.markdownhelperkeyboard.converter.engine.SumireDictionaryStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

class ViterbiLatticeConverterTest {

    @Test
    fun connectionMatrixDisambiguatesOverLocalWordCost() {
        // Input "きょう" (0..3) can split as "今日" (0..3, high word cost, poor POS=20)
        // vs "きょう"+"は" (0..3 -> 3..4) where POS=10 transitions cheaply to POS=30.
        val reading = "きょうは"
        val paths = ViterbiLatticeConverter.convert(
            reading = reading,
            edgesAt = { idx ->
                when (idx) {
                    0 -> listOf(
                        LatticeEdge(endIndex = 3, surface = "今日", wordCost = 1800, leftId = 10, rightId = 10),
                        LatticeEdge(endIndex = 3, surface = "教", wordCost = 1500, leftId = 20, rightId = 20)
                    )
                    3 -> listOf(
                        LatticeEdge(endIndex = 4, surface = "は", wordCost = 500, leftId = 30, rightId = 30),
                        LatticeEdge(endIndex = 4, surface = "歯", wordCost = 900, leftId = 40, rightId = 40)
                    )
                    else -> emptyList()
                }
            },
            connectionCost = { rid, lid ->
                when (rid to lid) {
                    0 to 10 -> 400
                    0 to 20 -> 2000
                    10 to 30 -> 300
                    20 to 30 -> 4000
                    10 to 40 -> 3500
                    30 to 0 -> 200
                    40 to 0 -> 1800
                    else -> 5000
                }
            }
        )

        assertTrue(paths.isNotEmpty())
        assertEquals("今日は", paths.first().surface)
        assertEquals(2, paths.first().segments.size)
        assertEquals(0, paths.first().segments[0].inputStart)
        assertEquals(3, paths.first().segments[0].inputEnd)
    }

    @Test
    fun extractFirstClauseCandidatesCollectsUniquePrefixes() {
        val reading = "きょうはいいてんき"
        val paths = listOf(
            LatticePath(
                surface = "今日はいい天気",
                cost = 3200,
                rightId = 1,
                segments = listOf(
                    com.kazumaproject.markdownhelperkeyboard.converter.candidate.CandidateConversionSegment(0, 3, "今日は"),
                    com.kazumaproject.markdownhelperkeyboard.converter.candidate.CandidateConversionSegment(3, 5, "いい"),
                    com.kazumaproject.markdownhelperkeyboard.converter.candidate.CandidateConversionSegment(5, 9, "天気")
                )
            ),
            LatticePath(
                surface = "今日歯いい天気",
                cost = 5100,
                rightId = 1,
                segments = listOf(
                    com.kazumaproject.markdownhelperkeyboard.converter.candidate.CandidateConversionSegment(0, 3, "今日"),
                    com.kazumaproject.markdownhelperkeyboard.converter.candidate.CandidateConversionSegment(3, 4, "歯")
                )
            )
        )

        val clauses = ViterbiLatticeConverter.extractFirstClauseCandidates(
            paths = paths,
            totalLength = reading.length,
            maxClauses = 4
        )
        assertEquals(2, clauses.size)
        assertEquals("今日は" to 3, clauses[0].surface to clauses[0].readingLength)
        assertEquals("今日" to 3, clauses[1].surface to clauses[1].readingLength)
    }

    @Test
    fun realBundledMozcAssetsConvertLongSentencesAccurately() {
        val assetsRoot = sequenceOf(
            File("src/main/assets"),
            File("app/src/main/assets")
        ).firstOrNull { File(it, "system/yomi.dat.zip").exists() }
            ?: return // Safeguard if executed outside module root

        fun openZip(relPath: String): InputStream {
            val zis = ZipInputStream(File(assetsRoot, relPath).inputStream().buffered())
            zis.nextEntry
            return zis
        }

        val sys = openZip("system/yomi.dat.zip").use { y ->
            openZip("system/tango.dat.zip").use { t ->
                openZip("system/token.dat.zip").use { k ->
                    LoudsTripleDictionary.loadFromStreams(y, t, k)
                }
            }
        }
        val posTable = File(assetsRoot, "pos_table.dat").inputStream().use { PosTable.loadFromStream(it) }
        val conn = openZip("connectionId.dat.zip").use {
            SumireDictionaryStore.loadDenseConnectionMatrix(it)!!
        }

        fun convertSentence(reading: String): List<String> {
            val paths = ViterbiLatticeConverter.convert(
                reading = reading,
                edgesAt = { startIndex ->
                    val hits = sys.commonPrefixSearch(reading, startIndex = startIndex, limitPerLength = 10)
                    hits.flatMap { (endIdx, list) ->
                        list.map { h ->
                            LatticeEdge(
                                endIndex = endIdx,
                                surface = h.surface,
                                wordCost = h.cost,
                                leftId = posTable.leftId(h.posIndex, LatticeEdge.DEFAULT_POS_ID),
                                rightId = posTable.rightId(h.posIndex, LatticeEdge.DEFAULT_POS_ID)
                            )
                        }
                    }
                },
                connectionCost = { rid, lid -> conn.cost(rid, lid) }
            )
            return paths.map { it.surface }
        }

        val sentence1 = convertSentence("きょうはいいてんきですね")
        assertTrue("Expected natural conversion in $sentence1", sentence1.any { it.contains("天気") })

        val sentence2 = convertSentence("わたしはにほんごをべんきょうしています")
        assertTrue(
            "Expected 日本語 & 勉強 in $sentence2",
            sentence2.any { it.contains("日本語") && it.contains("勉強") }
        )

        val engDict = openZip("english/reading.dat.zip").use { y ->
            File(assetsRoot, "english/word.dat").inputStream().use { t ->
                openZip("english/token.dat.zip").use { k ->
                    LoudsTripleDictionary.loadFromStreams(y, t, k)
                }
            }
        }
        val engHits = engDict.predictiveSearch("hel", maxTerms = 10, limitPerTerm = 2).map { it.surface }
        assertTrue("Expected English completions for 'hel' in $engHits", engHits.any { it.startsWith("hel", ignoreCase = true) })
    }
}
