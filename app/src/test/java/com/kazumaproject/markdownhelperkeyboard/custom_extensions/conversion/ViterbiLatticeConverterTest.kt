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
        val segmenter = MozcSegmenterTable.load(
            segmenterBytes = File(assetsRoot, "mozc/segmenter.dat").readBytes(),
            nodeAttributeBytes = File(assetsRoot, "mozc/node_attribute_by_lid.dat").takeIf { it.exists() }?.readBytes()
        )!!
        val ngramScorer = GnkjNgramLoader.buildScorer(
            ngramBytes = File(assetsRoot, "ngram/system_ngram.dat").readBytes(),
            unigramBytes = File(assetsRoot, "ngram/system_ngram_unigram.dat").readBytes(),
            standaloneUnigramBytes = File(assetsRoot, "ngram/system_ngram_standalone_unigram.dat").readBytes()
        )

        // Verify negative sentinel nodeIds (-2 same-as-yomi, -1 katakana) decode particles and auxiliaries.
        val haHits = sys.exactSearch("は", limit = 20).map { it.surface }
        assertTrue("Expected particle 'は' in $haHits", "は" in haHits)
        val desuHits = sys.exactSearch("です", limit = 20).map { it.surface }
        assertTrue("Expected auxiliary 'です' and katakana 'デス' in $desuHits", "です" in desuHits && "デス" in desuHits)

        fun convertSentence(reading: String): List<String> {
            val paths = ViterbiLatticeConverter.convert(
                reading = reading,
                edgesAt = { startIndex ->
                    val hits = sys.commonPrefixSearch(reading, startIndex = startIndex) { segLen ->
                        if (segLen <= 2) 28 else 18
                    }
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
                connectionCost = { rid, lid -> conn.cost(rid, lid) },
                segmentTransitionAdjustment = { rid, lid -> segmenter.boundaryCostAdjustment(rid, lid) },
                pathScoreAdjustment = { segments -> ngramScorer.scoreSegments(segments) }
            )
            return paths.map { it.surface }
        }

        val sentence1 = convertSentence("きょうはいいてんきですね")
        assertEquals("今日はいい天気ですね", sentence1.first())

        val sentence2 = convertSentence("わたしのなまえはすずきです")
        assertEquals("私の名前は鈴木です", sentence2.first())

        val sentence3 = convertSentence("すみませんちょっとおねがいがあります")
        assertEquals("すみませんちょっとお願いがあります", sentence3.first())

        val sentence4 = convertSentence("こんしゅうまつにりょこうにいくよていです")
        assertEquals("今週末に旅行に行く予定です", sentence4.first())

        val sentence5 = convertSentence("にほんごのにゅうりょくがむずかしい")
        assertEquals("日本語の入力が難しい", sentence5.first())

        val sentence6 = convertSentence("でんしゃがおくれているのでちこくします")
        assertEquals("電車が遅れているので遅刻します", sentence6.first())

        val engDict = openZip("english/reading.dat.zip").use { y ->
            File(assetsRoot, "english/word.dat").inputStream().use { t ->
                openZip("english/token.dat.zip").use { k ->
                    LoudsTripleDictionary.loadFromStreams(y, t, k)
                }
            }
        }
        val helloHits = engDict.exactSearch("hello", limit = 8).map { it.surface }
        assertTrue("Expected exact lowercase 'hello' in $helloHits", "hello" in helloHits)
        val theHits = engDict.exactSearch("the", limit = 8).map { it.surface }
        assertTrue("Expected exact lowercase 'the' in $theHits", "the" in theHits)
        val engHits = engDict.predictiveSearch("hel", maxTerms = 10, limitPerTerm = 2).map { it.surface }
        assertTrue("Expected English completions for 'hel' in $engHits", engHits.any { it.startsWith("hel", ignoreCase = true) })
    }

    @Test
    fun fullNameConversionWithBundledAssetsAndLearnedPairs() {
        val assetsRoot = sequenceOf(File("src/main/assets"), File("app/src/main/assets"))
            .firstOrNull { File(it, "system/yomi.dat.zip").exists() }
            ?: return

        fun openZip(rel: String): InputStream =
            ZipInputStream(File(assetsRoot, rel).inputStream().buffered()).apply { nextEntry }

        val sys = openZip("system/yomi.dat.zip").use { y ->
            openZip("system/tango.dat.zip").use { t ->
                openZip("system/token.dat.zip").use { k ->
                    LoudsTripleDictionary.loadFromStreams(y, t, k)
                }
            }
        }
        val posTable = File(assetsRoot, "pos_table.dat").inputStream().use { PosTable.loadFromStream(it) }
        val conn = openZip("connectionId.dat.zip").use { SumireDictionaryStore.loadDenseConnectionMatrix(it)!! }
        val segmenter = MozcSegmenterTable.load(
            File(assetsRoot, "mozc/segmenter.dat").readBytes(),
            File(assetsRoot, "mozc/node_attribute_by_lid.dat").readBytes()
        )!!
        val ngramScorer = GnkjNgramLoader.buildScorer(
            File(assetsRoot, "ngram/system_ngram.dat").readBytes(),
            File(assetsRoot, "ngram/system_ngram_unigram.dat").readBytes(),
            File(assetsRoot, "ngram/system_ngram_standalone_unigram.dat").readBytes()
        )

        fun combinedTop(
            reading: String,
            learned: List<com.kazumaproject.markdownhelperkeyboard.data.db.LearnedWordEntity> = emptyList(),
            userWords: List<com.kazumaproject.markdownhelperkeyboard.data.db.UserDictionaryEntity> = emptyList()
        ): List<String> {
            val viterbiPaths = ViterbiLatticeConverter.convert(
                reading = reading,
                edgesAt = { startIndex ->
                    val hits = sys.commonPrefixSearch(
                        text = reading,
                        startIndex = startIndex,
                        extraPredicate = { posTable.isPersonName(it) },
                        extraLimit = 6
                    ) { segLen -> if (segLen <= 2) 28 else 18 }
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
                connectionCost = { rid, lid -> conn.cost(rid, lid) },
                segmentTransitionAdjustment = { rid, lid -> segmenter.boundaryCostAdjustment(rid, lid) },
                pathScoreAdjustment = { segments -> ngramScorer.scoreSegments(segments) }
            ).map { it.surface to (it.cost + 3000) }

            val fullNameCands = FullNameCandidateBuilder.build(
                input = reading,
                sys = sys,
                posTable = posTable,
                conn = conn,
                segmenter = segmenter,
                containedUserWords = userWords,
                containedLearnedWords = learned
            ).map { it.string to it.score }

            return (viterbiPaths + fullNameCands)
                .groupBy { it.first }
                .mapValues { (_, entries) -> entries.minOf { it.second } }
                .entries
                .sortedBy { it.value }
                .map { it.key }
        }

        // Bundled Mozc full-name pairs should resolve Kanji full names cleanly
        val expectedNames = mapOf(
            "せきゆか" to "関由佳",
            "あべけん" to "阿部健",
            "おだゆい" to "織田結衣",
            "はらみき" to "原美紀",
            "やまだみゆき" to "山田美幸",
            "わたなべちひろ" to "渡辺千尋",
            "おおたにしょうへい" to "大谷翔平",
            "きむらたくや" to "木村拓哉",
            "はしもとかんな" to "橋本環奈"
        )
        for ((yomi, expectedKanjiName) in expectedNames) {
            val ranked = combinedTop(yomi)
            assertTrue(
                "Expected '$expectedKanjiName' in top 5 for '$yomi', got: ${ranked.take(6)}",
                expectedKanjiName in ranked.take(5)
            )
        }

        // Normal non-name compound should remain intact
        val nonName = combinedTop("せきゆかがく")
        assertEquals("石油化学", nonName.first())

        // Separately learned surname + given name history should combine into the full name #1
        val learnedCombined = combinedTop(
            reading = "さとうはなこ",
            learned = listOf(
                com.kazumaproject.markdownhelperkeyboard.data.db.LearnedWordEntity(
                    reading = "さとう",
                    surface = "佐藤",
                    usageCount = 3
                ),
                com.kazumaproject.markdownhelperkeyboard.data.db.LearnedWordEntity(
                    reading = "はなこ",
                    surface = "花子",
                    usageCount = 2
                )
            )
        )
        assertEquals("佐藤花子", learnedCombined.first())

        // Separately learned custom surname + UserDictionary given name should combine #1
        val mixedCustom = combinedTop(
            reading = "あいうえおか",
            learned = listOf(
                com.kazumaproject.markdownhelperkeyboard.data.db.LearnedWordEntity(
                    reading = "あいうえ",
                    surface = "藍上",
                    usageCount = 1
                )
            ),
            userWords = listOf(
                com.kazumaproject.markdownhelperkeyboard.data.db.UserDictionaryEntity(
                    reading = "おか",
                    word = "丘",
                    pos = "人名"
                )
            )
        )
        assertEquals("藍上丘", mixedCustom.first())
    }
}
