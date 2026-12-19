package com.kazumaproject.markdownhelperkeyboard.converter.engine

import com.kazumaproject.markdownhelperkeyboard.converter.ConnectionMatrix
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.GnkjNgramLoader
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.LatticeEdge
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.MozcSegmenterTable
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.NgramScorer
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.ViterbiLatticeConverter
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream
import kotlin.math.ceil

/**
 * Pure-JVM benchmark against the actual bundled production dictionary assets.
 * Prints cold-load timing, single-keystroke/query latency statistics, and Top-1/Top-5 accuracy.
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

    private fun convertRank(
        input: String,
        sys: LoudsTripleDictionary,
        posTable: PosTable?,
        conn: ConnectionMatrix.CostTable?,
        segmenter: MozcSegmenterTable?,
        ngramScorer: NgramScorer?
    ): List<String> {
        data class Scored(val surface: String, val score: Int)
        val out = ArrayList<Scored>(48)
        val exactHits = sys.exactSearch(input, limit = 32)
        for (hit in exactHits) {
            val lid = posTable?.leftId(hit.posIndex, LatticeEdge.DEFAULT_POS_ID)
                ?: LatticeEdge.DEFAULT_POS_ID
            val rid = posTable?.rightId(hit.posIndex, LatticeEdge.DEFAULT_POS_ID)
                ?: LatticeEdge.DEFAULT_POS_ID
            val bosCost = if (conn != null && lid in 0 until conn.matrixSize) conn.cost(0, lid) else 0
            val eosCost = if (conn != null && rid in 0 until conn.matrixSize) conn.cost(rid, 0) else 0
            val segAdj = if (segmenter != null) {
                segmenter.boundaryCostAdjustment(0, lid) + segmenter.boundaryCostAdjustment(rid, 0)
            } else {
                0
            }
            val ngramBonus = ngramScorer?.scoreSingleSurface(hit.surface, isStandalone = true) ?: 0
            out += Scored(hit.surface, hit.cost + bosCost + eosCost + segAdj + 3000 + ngramBonus)
        }

        if (input.length >= 2) {
            val paths = ViterbiLatticeConverter.convert(
                reading = input,
                edgesAt = { startIndex ->
                    val edges = ArrayList<LatticeEdge>(36)
                    val prefixHits = sys.commonPrefixSearch(
                        text = input,
                        startIndex = startIndex,
                        extraPredicate = if (posTable != null) ({ posTable.isPersonName(it) }) else null,
                        extraLimit = 6
                    ) { segLen ->
                        if (segLen <= 2) 28 else 18
                    }
                    for ((endIdx, hits) in prefixHits) {
                        for (h in hits) {
                            val lid = posTable?.leftId(h.posIndex, LatticeEdge.DEFAULT_POS_ID)
                                ?: LatticeEdge.DEFAULT_POS_ID
                            val rid = posTable?.rightId(h.posIndex, LatticeEdge.DEFAULT_POS_ID)
                                ?: LatticeEdge.DEFAULT_POS_ID
                            edges.add(
                                LatticeEdge(
                                    endIndex = endIdx,
                                    surface = h.surface,
                                    wordCost = h.cost,
                                    leftId = lid,
                                    rightId = rid
                                )
                            )
                        }
                    }
                    edges
                },
                connectionCost = { rid, lid ->
                    if (conn != null && rid in 0 until conn.matrixSize && lid in 0 until conn.matrixSize) {
                        conn.cost(rid, lid)
                    } else if (rid == 0 || lid == 0) {
                        1200
                    } else {
                        2500
                    }
                },
                segmentTransitionAdjustment = { rid, lid ->
                    segmenter?.boundaryCostAdjustment(rid, lid) ?: 0
                },
                pathScoreAdjustment = { segments ->
                    ngramScorer?.scoreSegments(segments) ?: 0
                }
            )
            paths.forEachIndexed { idx, node ->
                out += Scored(node.surface, node.cost + 3000 + idx * 80)
            }
        }

        if (input.length in 1..14) {
            val predHits = sys.predictiveSearch(input, maxTerms = 14, limitPerTerm = 4)
            for (hit in predHits) {
                val ngramBonus = ngramScorer?.scoreSingleSurface(hit.surface, isStandalone = false) ?: 0
                out += Scored(hit.surface, hit.cost + 7800 + (hit.yomi.length - input.length) * 550 + ngramBonus)
            }
        }

        val seen = HashSet<String>(out.size)
        val ranked = ArrayList<String>(out.size)
        for (item in out.sortedBy { it.score }) {
            if (seen.add(item.surface)) ranked.add(item.surface)
        }
        return ranked
    }

    @Test
    fun benchmarkBundledDictionaryLatencyAndAccuracy() {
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

        assertTrue("System dictionary should load", sys != null)

        // Warmup
        repeat(3) {
            convertRank("きょうは", sys!!, posTable, conn, segmenter, ngramScorer)
        }

        val latenciesMs = ArrayList<Double>(evalSet.size)
        var top1Hits = 0
        var top5Hits = 0
        val misses = ArrayList<String>()

        for (case in evalSet) {
            val q0 = System.nanoTime()
            val ranked = convertRank(case.reading, sys!!, posTable, conn, segmenter, ngramScorer)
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

        val posMs = (tPos - tStart) / 1_000_000.0
        val connMs = (tConn - tPos) / 1_000_000.0
        val sysMs = (tSys - tConn) / 1_000_000.0
        val extraMs = (tEndLoad - tSys) / 1_000_000.0
        val totalMs = (tEndLoad - tStart) / 1_000_000.0

        val top1Pct = top1Hits * 100.0 / evalSet.size
        val top5Pct = top5Hits * 100.0 / evalSet.size

        val report = buildString {
            appendLine("=== Sumire Conversion Benchmark (JVM / Bundled Assets) ===")
            appendLine(String.format("Cold load: total=%.1f ms (pos=%.1f, conn=%.1f, system=%s, ngram+seg=%.1f)",
                totalMs, posMs, connMs, String.format("%.1f", sysMs), extraMs))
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
        // Ensure report is also visible even when Gradle suppresses stdout by checking sanity assertions
        assertTrue("Expected non-zero Top-5 accuracy, got $top5Hits/${evalSet.size}\n$report", top5Hits > 0)
    }
}
