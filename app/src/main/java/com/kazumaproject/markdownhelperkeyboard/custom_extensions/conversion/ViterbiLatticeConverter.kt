package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CandidateConversionSegment

data class LatticeEdge(
    val endIndex: Int,
    val surface: String,
    val wordCost: Int,
    val leftId: Int = DEFAULT_POS_ID,
    val rightId: Int = DEFAULT_POS_ID,
    val isUnknown: Boolean = false
) {
    companion object {
        const val DEFAULT_POS_ID = 1851 // 名詞,一般
    }
}

data class LatticePath(
    val surface: String,
    val cost: Int,
    val rightId: Int,
    val segments: List<CandidateConversionSegment>
)

data class PartialClauseCandidate(
    val surface: String,
    val readingLength: Int,
    val baseCost: Int
)

/**
 * Pure Kotlin ConnectionMatrix-aware N-best Viterbi beam search converter for multi-clause
 * Japanese sentences.
 */
object ViterbiLatticeConverter {

    const val DEFAULT_BEAM_WIDTH = 36
    const val MAX_STATES_PER_RIGHT_ID = 4
    const val DEFAULT_MAX_RESULTS = 16
    const val SEGMENT_TIE_BREAKER_COST = 60
    const val UNKNOWN_CHAR_COST = 10500

    fun convert(
        reading: String,
        edgesAt: (startIndex: Int) -> List<LatticeEdge>,
        connectionCost: (rid: Int, lid: Int) -> Int,
        beamWidth: Int = DEFAULT_BEAM_WIDTH,
        maxPerRightId: Int = MAX_STATES_PER_RIGHT_ID,
        maxResults: Int = DEFAULT_MAX_RESULTS,
        segmentTransitionAdjustment: (rid: Int, lid: Int) -> Int = { _, _ -> 0 },
        pathScoreAdjustment: (segments: List<String>) -> Int = { 0 }
    ): List<LatticePath> {
        val n = reading.length
        if (n == 0) return emptyList()

        val beam = Array<List<LatticePath>>(n + 1) { emptyList() }
        beam[0] = listOf(LatticePath(surface = "", cost = 0, rightId = 0, segments = emptyList()))

        val edgeCache = Array<List<LatticeEdge>>(n) { idx ->
            val raw = edgesAt(idx)
            val hasSingleChar = raw.any { it.endIndex == idx + 1 && !it.isUnknown }
            if (hasSingleChar) {
                raw
            } else {
                val ch = reading.substring(idx, idx + 1)
                raw + LatticeEdge(
                    endIndex = idx + 1,
                    surface = ch,
                    wordCost = UNKNOWN_CHAR_COST,
                    leftId = LatticeEdge.DEFAULT_POS_ID,
                    rightId = LatticeEdge.DEFAULT_POS_ID,
                    isUnknown = true
                )
            }
        }

        // Group transitions per endIndex before pruning so we sort/prune once per target index.
        val buckets = Array<ArrayList<LatticePath>>(n + 1) { ArrayList() }

        for (i in 0 until n) {
            val states = if (i == 0) {
                beam[0]
            } else {
                pruneBeam(buckets[i], beamWidth, maxPerRightId)
            }
            beam[i] = states
            if (states.isEmpty()) continue

            val edges = edgeCache[i]
            for (prev in states) {
                for (edge in edges) {
                    val endIdx = edge.endIndex
                    if (endIdx <= i || endIdx > n) continue
                    val transCost = connectionCost(prev.rightId, edge.leftId) +
                        segmentTransitionAdjustment(prev.rightId, edge.leftId)
                    val eosCost = if (endIdx == n) {
                        connectionCost(edge.rightId, 0) + segmentTransitionAdjustment(edge.rightId, 0)
                    } else {
                        0
                    }
                    val nextCost = prev.cost + transCost + edge.wordCost + eosCost + SEGMENT_TIE_BREAKER_COST
                    val seg = CandidateConversionSegment(i, endIdx, edge.surface)
                    buckets[endIdx].add(
                        LatticePath(
                            surface = prev.surface + edge.surface,
                            cost = nextCost,
                            rightId = edge.rightId,
                            segments = prev.segments + seg
                        )
                    )
                }
            }
        }

        val finalPaths = buckets[n]
            .map { path ->
                val adj = pathScoreAdjustment(path.segments.map { it.output })
                if (adj == 0) path else path.copy(cost = path.cost + adj)
            }
            .sortedBy { it.cost }
        val deduped = ArrayList<LatticePath>(maxResults)
        val seenSurfaces = HashSet<String>()
        for (path in finalPaths) {
            if (seenSurfaces.add(path.surface)) {
                deduped.add(path)
                if (deduped.size >= maxResults) break
            }
        }
        return deduped
    }

    fun extractFirstClauseCandidates(
        paths: List<LatticePath>,
        totalLength: Int,
        maxClauses: Int = 4
    ): List<PartialClauseCandidate> {
        if (totalLength < 4 || paths.isEmpty()) return emptyList()
        val seen = HashSet<Pair<String, Int>>()
        val out = ArrayList<PartialClauseCandidate>(maxClauses)
        for (path in paths) {
            val first = path.segments.firstOrNull() ?: continue
            if (first.inputEnd in 1 until totalLength) {
                val key = first.output to first.inputEnd
                if (seen.add(key)) {
                    out.add(
                        PartialClauseCandidate(
                            surface = first.output,
                            readingLength = first.inputEnd,
                            baseCost = path.cost
                        )
                    )
                    if (out.size >= maxClauses) break
                }
            }
        }
        return out
    }

    private fun pruneBeam(
        candidates: List<LatticePath>,
        beamWidth: Int,
        maxPerRightId: Int
    ): List<LatticePath> {
        if (candidates.isEmpty()) return emptyList()
        val sorted = candidates.sortedBy { it.cost }
        val seenSurfaceRightId = HashSet<Pair<String, Int>>(sorted.size)
        val rightIdCounts = HashMap<Int, Int>()
        val kept = ArrayList<LatticePath>(beamWidth)
        for (node in sorted) {
            val key = node.surface to node.rightId
            if (!seenSurfaceRightId.add(key)) continue
            val count = rightIdCounts[node.rightId] ?: 0
            if (count >= maxPerRightId) continue
            rightIdCounts[node.rightId] = count + 1
            kept.add(node)
            if (kept.size >= beamWidth) break
        }
        return kept
    }
}
