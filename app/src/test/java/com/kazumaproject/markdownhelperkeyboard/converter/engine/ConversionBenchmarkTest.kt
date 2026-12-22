package com.kazumaproject.markdownhelperkeyboard.converter.engine

import com.kazumaproject.core.domain.extensions.hiraganaToHalfWidthKatakana
import com.kazumaproject.core.domain.extensions.hiraganaToKatakana
import com.kazumaproject.markdownhelperkeyboard.converter.ConnectionMatrix
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_CONVERSION
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_EXACT_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_HALF_WIDTH_KATAKANA
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_KANA_LITERAL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_KATAKANA
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_PARTIAL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_PREDICTION
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.GnkjNgramLoader
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.MozcSegmenterTable
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.NgramScorer
import com.kazumaproject.markdownhelperkeyboard.data.ConversionRepositorySource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream
import kotlin.math.ceil

/**
 * Pure-JVM benchmark and ranking tests against the actual bundled production dictionary assets,
 * executing [JapaneseConversionEngine.convert] directly.
 */
class ConversionBenchmarkTest {

    private data class EvalCase(val reading: String, val expected: String)

    private val evalSet = listOf(
        // Common words & nouns
        EvalCase("にほんご", "日本語"),
        EvalCase("でんしゃ", "電車"),
        EvalCase("かいぎ", "会議"),
        EvalCase("てんき", "天気"),
        EvalCase("じかん", "時間"),
        EvalCase("きょう", "今日"),
        EvalCase("あした", "明日"),
        EvalCase("きのう", "昨日"),
        EvalCase("ありがとう", "ありがとう"),
        EvalCase("おはよう", "おはよう"),
        EvalCase("しごと", "仕事"),
        EvalCase("かぞく", "家族"),
        EvalCase("べんきょう", "勉強"),
        EvalCase("りょこう", "旅行"),
        EvalCase("でんわ", "電話"),
        // Katakana / loanwords
        EvalCase("ぱそこん", "パソコン"),
        EvalCase("すまほ", "スマホ"),
        EvalCase("めーる", "メール"),
        EvalCase("ぷろぐらむ", "プログラム"),
        EvalCase("きーぼーど", "キーボード"),
        // Multi-bunsetsu sentences / phrases
        EvalCase("きょうはいい天気です", "今日はいい天気です"),
        EvalCase("きょうはいいてんきです", "今日はいい天気です"),
        EvalCase("あしたかいぎがあります", "明日会議があります"),
        EvalCase("よろしくおねがいします", "よろしくお願いします"),
        EvalCase("おつかれさまです", "お疲れ様です"),
        EvalCase("でんしゃにのる", "電車に乗る"),
        EvalCase("えきまであるく", "駅まで歩く"),
        EvalCase("にほんごをにゅうりょく", "日本語を入力"),
        EvalCase("らいしゅうのげつようび", "来週の月曜日"),
        EvalCase("じゅんびができました", "準備ができました"),
        EvalCase("かくにんをおねがいします", "確認をお願いします")
    ).filter { it.reading.all { ch -> ch in 'ぁ'..'ん' || ch == 'ー' } }

    private data class LoadedAssets(
        val dictStore: ConversionDictionarySource,
        val posMs: Double,
        val connMs: Double,
        val sysMs: Double,
        val extraMs: Double,
        val totalMs: Double
    )

    private fun resolveAssetsDir(): File {
        val candidates = listOf(
            File("src/main/assets"),
            File("app/src/main/assets")
        )
        return candidates.firstOrNull { it.isDirectory && File(it, "system/yomi.dat.zip").isFile }
            ?: error("Could not locate app/src/main/assets from ${File(".").absolutePath}")
    }

    private fun openZip(assetsDir: File, relPath: String): InputStream {
        val zis = ZipInputStream(BufferedInputStream(File(assetsDir, relPath).inputStream()))
        zis.nextEntry
        return zis
    }

    private fun loadAssets(): LoadedAssets {
        val assetsDir = resolveAssetsDir()
        val tStart = System.nanoTime()
        val posTable = File(assetsDir, "pos_table.dat").inputStream().use { PosTable.loadFromStream(it) }
        val tPos = System.nanoTime()
        val conn = openZip(assetsDir, "connectionId.dat.zip").use { SumireDictionaryStore.loadDenseConnectionMatrix(it) }
        val tConn = System.nanoTime()
        val sys = openZip(assetsDir, "system/yomi.dat.zip").use { y ->
            openZip(assetsDir, "system/tango.dat.zip").use { t ->
                openZip(assetsDir, "system/token.dat.zip").use { k ->
                    LoudsTripleDictionary.loadFromStreams(y, t, k)
                }
            }
        }
        val tSys = System.nanoTime()
        val ngramScorer = GnkjNgramLoader.buildScorer(
            File(assetsDir, "ngram/system_ngram.dat").readBytes(),
            File(assetsDir, "ngram/system_ngram_unigram.dat").readBytes(),
            File(assetsDir, "ngram/system_ngram_standalone_unigram.dat").readBytes()
        )
        val segmenter = MozcSegmenterTable.load(
            File(assetsDir, "mozc/segmenter.dat").readBytes(),
            File(assetsDir, "mozc/node_attribute_by_lid.dat").readBytes()
        )
        val tEndLoad = System.nanoTime()

        val source = object : ConversionDictionarySource {
            override val systemDict: LoudsTripleDictionary? = sys
            override val posTable: PosTable? = posTable
            override val connectionMatrix: ConnectionMatrix.CostTable? = conn
            override val segmenterTable: MozcSegmenterTable? = segmenter
            override val ngramScorer: NgramScorer? = ngramScorer
        }
        return LoadedAssets(
            dictStore = source,
            posMs = (tPos - tStart) / 1_000_000.0,
            connMs = (tConn - tPos) / 1_000_000.0,
            sysMs = (tSys - tConn) / 1_000_000.0,
            extraMs = (tEndLoad - tSys) / 1_000_000.0,
            totalMs = (tEndLoad - tStart) / 1_000_000.0
        )
    }

    private val emptyRepository = object : ConversionRepositorySource {}

    @Test
    fun benchmarkBundledDictionaryLatencyAndAccuracy() {
        runBlocking {
        val loaded = loadAssets()
        assertNotNull("System dictionary should load", loaded.dictStore.systemDict)
        val engine = JapaneseConversionEngine(loaded.dictStore, emptyRepository)

        // Warmup
        repeat(3) {
            engine.convert("きょうは")
        }

        val latenciesMs = ArrayList<Double>(evalSet.size)
        var top1Hits = 0
        var top5Hits = 0
        val misses = ArrayList<String>()

        for (case in evalSet) {
            val q0 = System.nanoTime()
            val ranked = engine.convert(case.reading).map { it.string }
            val q1 = System.nanoTime()
            latenciesMs += (q1 - q0) / 1_000_000.0

            val top1 = ranked.firstOrNull()
            val top5 = ranked.take(5)
            if (top1 == case.expected) top1Hits++
            if (case.expected in top5) {
                top5Hits++
            } else {
                misses += "${case.reading} -> expected='${case.expected}' got=$top5"
            }
        }

        val sorted = latenciesMs.sorted()
        val avg = sorted.average()
        val p50 = sorted[sorted.size / 2]
        val p95 = sorted[(ceil(sorted.size * 0.95).toInt() - 1).coerceIn(0, sorted.lastIndex)]
        val maxMs = sorted.last()

        val top1Pct = top1Hits * 100.0 / evalSet.size
        val top5Pct = top5Hits * 100.0 / evalSet.size

        val report = buildString {
            appendLine("=== Sumire Conversion Benchmark (JVM / Bundled Assets / engine.convert) ===")
            appendLine(String.format("Cold load: total=%.1f ms (pos=%.1f, conn=%.1f, system=%s, ngram+seg=%.1f)",
                loaded.totalMs, loaded.posMs, loaded.connMs, String.format("%.1f", loaded.sysMs), loaded.extraMs))
            appendLine(String.format("Cases: %d", evalSet.size))
            appendLine(String.format("Latency: avg=%.2f ms, p50=%.2f ms, p95=%.2f ms, max=%.2f ms", avg, p50, p95, maxMs))
            appendLine(String.format("Accuracy: Top-1=%d/%d (%.1f%%), Top-5=%d/%d (%.1f%%)",
                top1Hits, evalSet.size, top1Pct, top5Hits, evalSet.size, top5Pct))
            if (misses.isNotEmpty()) {
                appendLine("Top-5 misses:")
                misses.forEach { appendLine("  - $it") }
            }
        }
        println(report)
        assertTrue("Expected non-zero Top-5 accuracy, got $top5Hits/${evalSet.size}\n$report", top5Hits > 0)
        }
    }

    @Test
    fun longSentenceTopCandidateIsKanjiConversion() {
        runBlocking {
        val input = "ねんまつちょうせいのしょるいをていしゅつしてください"
        val loaded = loadAssets()
        assertNotNull("System dictionary should load", loaded.dictStore.systemDict)
        val engine = JapaneseConversionEngine(loaded.dictStore, emptyRepository)

        val results = engine.convert(input)
        assertTrue("Expected non-empty candidates", results.isNotEmpty())

        val top1 = results.first()
        val hasKanji = top1.string.any {
            Character.UnicodeBlock.of(it) == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS
        }
        assertTrue(
            "Expected kanji conversion as top-1 for long sentence, got '${top1.string}' (type=${top1.type}, score=${top1.score}) top5=${results.take(5).map { "${it.string}(${it.type}:${it.score})" }}",
            hasKanji
        )
        assertTrue(
            "Expected top-1 to be conversion or exact dictionary candidate, got type=${top1.type}",
            top1.type == CANDIDATE_TYPE_CONVERSION || top1.type == CANDIDATE_TYPE_EXACT_DICTIONARY
        )
        assertNotEquals(input, top1.string)
        assertNotEquals(input.hiraganaToKatakana(), top1.string)
        assertNotEquals(input.hiraganaToHalfWidthKatakana(), top1.string)

        val topThreeConvScores = results
            .filter {
                (it.type == CANDIDATE_TYPE_CONVERSION || it.type == CANDIDATE_TYPE_EXACT_DICTIONARY) &&
                    it.effectiveLength == input.length
            }
            .sortedBy { it.score }
            .distinctBy { it.string }
            .take(3)
            .map { it.score }
        val expectedFloor = (topThreeConvScores.lastOrNull() ?: Int.MIN_VALUE) + 1

        results.firstOrNull { it.type == CANDIDATE_TYPE_KANA_LITERAL }?.let { literal ->
            assertEquals(maxOf(JapaneseConversionEngine.LITERAL_HIRAGANA_BASE_SCORE, expectedFloor), literal.score)
        }
        results.firstOrNull { it.type == CANDIDATE_TYPE_KATAKANA }?.let { kata ->
            assertEquals(maxOf(JapaneseConversionEngine.LITERAL_KATAKANA_BASE_SCORE, expectedFloor), kata.score)
        }
        results.firstOrNull { it.type == CANDIDATE_TYPE_HALF_WIDTH_KATAKANA }?.let { half ->
            assertEquals(maxOf(JapaneseConversionEngine.LITERAL_HALF_WIDTH_KATAKANA_BASE_SCORE, expectedFloor), half.score)
        }
        }
    }

    @Test
    fun literalScoreFloorUsesTopThreeFullConversionsAndIgnoresPartialAndPrediction() {
        val len = 10
        val candidates = listOf(
            // Partial & prediction candidates have lower scores but MUST be ignored
            Candidate("部分", CANDIDATE_TYPE_PARTIAL, 2u, score = 5000, yomi = "ねん", fullLength = 2),
            Candidate("予測候補です長い", CANDIDATE_TYPE_PREDICTION, 12u, score = 6000, yomi = "ねんまつちょうせいのし", fullLength = 12),
            // 4 full conversions (top 3 are 25000, 26000, 27000; 4th is 30000)
            Candidate("変換二", CANDIDATE_TYPE_CONVERSION, len.toUByte(), score = 26000, yomi = "あ", fullLength = len),
            Candidate("変換一", CANDIDATE_TYPE_CONVERSION, len.toUByte(), score = 25000, yomi = "あ", fullLength = len),
            Candidate("変換四", CANDIDATE_TYPE_CONVERSION, len.toUByte(), score = 30000, yomi = "あ", fullLength = len),
            Candidate("変換三", CANDIDATE_TYPE_EXACT_DICTIONARY, len.toUByte(), score = 27000, yomi = "あ", fullLength = len)
        )
        val floor = JapaneseConversionEngine.computeLiteralScoreFloor(candidates, len)
        assertEquals(27001, floor)
        assertEquals(27001, maxOf(JapaneseConversionEngine.LITERAL_HIRAGANA_BASE_SCORE, floor))
        assertEquals(27001, maxOf(JapaneseConversionEngine.LITERAL_KATAKANA_BASE_SCORE, floor))
        assertEquals(28000, maxOf(JapaneseConversionEngine.LITERAL_HALF_WIDTH_KATAKANA_BASE_SCORE, floor))

        // Only partial & prediction -> returns Int.MIN_VALUE so base fixed scores apply
        val noFullConversions = listOf(
            Candidate("部分", CANDIDATE_TYPE_PARTIAL, 2u, score = 30000, yomi = "ねん", fullLength = 2),
            Candidate("予測", CANDIDATE_TYPE_PREDICTION, 12u, score = 31000, yomi = "ねん", fullLength = 12)
        )
        assertEquals(Int.MIN_VALUE, JapaneseConversionEngine.computeLiteralScoreFloor(noFullConversions, len))
    }
}
