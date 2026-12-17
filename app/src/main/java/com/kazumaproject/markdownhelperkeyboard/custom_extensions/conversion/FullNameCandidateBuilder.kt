package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import com.kazumaproject.markdownhelperkeyboard.converter.ConnectionMatrix
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_CONVERSION
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CandidateConversionSegment
import com.kazumaproject.markdownhelperkeyboard.converter.engine.DictHit
import com.kazumaproject.markdownhelperkeyboard.converter.engine.LoudsTripleDictionary
import com.kazumaproject.markdownhelperkeyboard.converter.engine.PosTable
import com.kazumaproject.markdownhelperkeyboard.data.db.LearnedWordEntity
import com.kazumaproject.markdownhelperkeyboard.data.db.UserDictionaryEntity

/**
 * Generates and scores full-name (surname + given name) candidates by combining:
 * 1) Separately learned conversion history (`learned_words` for surname and/or given name),
 * 2) Registered `user_dictionary` entries inside the reading, and
 * 3) Mozc system dictionary person-name entries (POS 1923 姓 / 1922 名 / 1921 人名一般).
 */
object FullNameCandidateBuilder {

    private const val POS_PERSON_GENERAL = 1921
    private const val POS_GIVEN_NAME = 1922
    private const val POS_SURNAME = 1923

    private data class NamePart(
        val surface: String,
        val cost: Int,
        val leftId: Int,
        val rightId: Int,
        val isFromLearned: Boolean = false,
        val isFromUserDict: Boolean = false,
        val isStrictNamePos: Boolean = false
    )

    fun build(
        input: String,
        sys: LoudsTripleDictionary?,
        posTable: PosTable?,
        conn: ConnectionMatrix.CostTable?,
        segmenter: MozcSegmenterTable?,
        containedUserWords: List<UserDictionaryEntity>,
        containedLearnedWords: List<LearnedWordEntity>,
        maxResults: Int = 8
    ): List<Candidate> {
        val n = input.length
        if (n !in 3..14) return emptyList()
        if (input.any { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }) return emptyList()

        val learnedByReading = containedLearnedWords.groupBy { it.reading }
        val userWordsByReading = containedUserWords.groupBy { it.reading }
        val hitCache = HashMap<String, List<DictHit>>()

        fun lookupSystemHits(yomi: String): List<DictHit> {
            if (sys == null) return emptyList()
            return hitCache.getOrPut(yomi) {
                sys.exactSearch(
                    yomi = yomi,
                    limit = 48,
                    extraPredicate = if (posTable != null) ({ posTable.isPersonName(it) }) else null,
                    extraLimit = 24
                )
            }
        }

        val scored = HashMap<String, Pair<Int, Candidate>>()

        for (splitIdx in 1 until n) {
            val firstYomi = input.substring(0, splitIdx)
            val secondYomi = input.substring(splitIdx)
            val firstLen = firstYomi.length
            val secondLen = secondYomi.length

            val firstParts = collectFirstParts(
                firstYomi = firstYomi,
                learnedList = learnedByReading[firstYomi].orEmpty(),
                userWordList = userWordsByReading[firstYomi].orEmpty(),
                systemHits = lookupSystemHits(firstYomi),
                posTable = posTable
            )
            if (firstParts.isEmpty()) continue

            val secondParts = collectSecondParts(
                secondYomi = secondYomi,
                learnedList = learnedByReading[secondYomi].orEmpty(),
                userWordList = userWordsByReading[secondYomi].orEmpty(),
                systemHits = lookupSystemHits(secondYomi),
                posTable = posTable
            )
            if (secondParts.isEmpty()) continue

            for (first in firstParts) {
                for (second in secondParts) {
                    if (first.surface == firstYomi && second.surface == secondYomi) continue

                    val bothUserOrLearned =
                        (first.isFromLearned || first.isFromUserDict) &&
                            (second.isFromLearned || second.isFromUserDict)
                    val anyUserOrLearned =
                        first.isFromLearned || first.isFromUserDict ||
                            second.isFromLearned || second.isFromUserDict

                    val firstHasKanji = containsKanji(first.surface)
                    val secondHasKanji = containsKanji(second.surface)

                    if (!bothUserOrLearned) {
                        if (!firstHasKanji && !first.isFromLearned && !first.isFromUserDict) continue
                        if (!secondHasKanji && !second.isFromLearned && !second.isFromUserDict && !isKatakanaOnly(second.surface)) {
                            continue
                        }
                        if (!anyUserOrLearned && (firstLen == 1 || secondLen == 1)) {
                            // Require explicit 姓/名 POS when splitting at 1-char boundary from system dict alone
                            if (!first.isStrictNamePos || !second.isStrictNamePos) continue
                        }
                    }

                    val bosCost = lookupConn(conn, 0, first.leftId)
                    val midCost = lookupConn(conn, first.rightId, second.leftId)
                    val eosCost = lookupConn(conn, second.rightId, 0)
                    val segAdj = if (segmenter != null) {
                        segmenter.boundaryCostAdjustment(0, first.leftId) +
                            segmenter.boundaryCostAdjustment(first.rightId, second.leftId) +
                            segmenter.boundaryCostAdjustment(second.rightId, 0)
                    } else {
                        0
                    }

                    var bonus = 0
                    if (bothUserOrLearned) {
                        bonus += 2800
                    } else if (anyUserOrLearned) {
                        bonus += 2300
                        if (firstHasKanji && secondHasKanji) bonus += 400
                    } else if (firstLen >= 2 && secondLen >= 2 && firstHasKanji && secondHasKanji) {
                        bonus += 2600
                        if (first.isStrictNamePos && second.isStrictNamePos) {
                            bonus += 400
                        }
                    }

                    var penalty = 0
                    if (!bothUserOrLearned && !secondHasKanji && isKatakanaOnly(second.surface)) {
                        penalty += 1800
                    }
                    if (!anyUserOrLearned && (firstLen == 1 || secondLen == 1)) {
                        penalty += 2600
                    }

                    val totalScore = (bosCost + first.cost + midCost + second.cost + eosCost + segAdj + 3000 - bonus + penalty)
                        .coerceAtLeast(1100)

                    val fullSurface = first.surface + second.surface
                    val existing = scored[fullSurface]
                    if (existing == null || totalScore < existing.first) {
                        val candidate = Candidate(
                            string = fullSurface,
                            type = CANDIDATE_TYPE_CONVERSION,
                            length = n.coerceAtMost(255).toUByte(),
                            score = totalScore,
                            yomi = input,
                            rightId = second.rightId.toShort(),
                            conversionSegments = listOf(
                                CandidateConversionSegment(0, splitIdx, first.surface),
                                CandidateConversionSegment(splitIdx, n, second.surface)
                            ),
                            fullLength = n
                        )
                        scored[fullSurface] = totalScore to candidate
                    }
                }
            }
        }

        return scored.values
            .sortedBy { it.first }
            .take(maxResults)
            .map { it.second }
    }

    private fun collectFirstParts(
        firstYomi: String,
        learnedList: List<LearnedWordEntity>,
        userWordList: List<UserDictionaryEntity>,
        systemHits: List<DictHit>,
        posTable: PosTable?
    ): List<NamePart> {
        val out = ArrayList<NamePart>(8)
        val seen = HashSet<String>()

        for (lw in learnedList) {
            if (seen.add(lw.surface)) {
                val matched = systemHits.firstOrNull { it.surface == lw.surface }
                val lid = matched?.let { posTable?.leftId(it.posIndex, POS_SURNAME) } ?: POS_SURNAME
                val rid = matched?.let { posTable?.rightId(it.posIndex, POS_SURNAME) } ?: POS_SURNAME
                out += NamePart(
                    surface = lw.surface,
                    cost = (1450 - (lw.usageCount * 120).coerceAtMost(700)).coerceAtLeast(650),
                    leftId = lid,
                    rightId = rid,
                    isFromLearned = true,
                    isStrictNamePos = true
                )
            }
        }

        for (uw in userWordList) {
            if (seen.add(uw.word)) {
                val isNamePos = uw.pos.contains("人名")
                out += NamePart(
                    surface = uw.word,
                    cost = if (isNamePos) 950 else 1550,
                    leftId = POS_SURNAME,
                    rightId = POS_SURNAME,
                    isFromUserDict = true,
                    isStrictNamePos = isNamePos
                )
            }
        }

        if (posTable != null) {
            var addedSys = 0
            for (hit in systemHits) {
                if (!posTable.isSurname(hit.posIndex)) continue
                if (!containsKanji(hit.surface)) continue
                if (hit.surface == firstYomi) continue
                if (seen.add(hit.surface)) {
                    val lid = posTable.leftId(hit.posIndex, POS_SURNAME)
                    val rid = posTable.rightId(hit.posIndex, POS_SURNAME)
                    out += NamePart(
                        surface = hit.surface,
                        cost = hit.cost,
                        leftId = lid,
                        rightId = rid,
                        isStrictNamePos = lid == POS_SURNAME
                    )
                    addedSys++
                    if (addedSys >= 5) break
                }
            }
        }
        return out
    }

    private fun collectSecondParts(
        secondYomi: String,
        learnedList: List<LearnedWordEntity>,
        userWordList: List<UserDictionaryEntity>,
        systemHits: List<DictHit>,
        posTable: PosTable?
    ): List<NamePart> {
        val out = ArrayList<NamePart>(8)
        val seen = HashSet<String>()

        for (lw in learnedList) {
            if (seen.add(lw.surface)) {
                val matched = systemHits.firstOrNull { it.surface == lw.surface }
                val lid = matched?.let { posTable?.leftId(it.posIndex, POS_GIVEN_NAME) } ?: POS_GIVEN_NAME
                val rid = matched?.let { posTable?.rightId(it.posIndex, POS_GIVEN_NAME) } ?: POS_GIVEN_NAME
                out += NamePart(
                    surface = lw.surface,
                    cost = (1450 - (lw.usageCount * 120).coerceAtMost(700)).coerceAtLeast(650),
                    leftId = lid,
                    rightId = rid,
                    isFromLearned = true,
                    isStrictNamePos = true
                )
            }
        }

        for (uw in userWordList) {
            if (seen.add(uw.word)) {
                val isNamePos = uw.pos.contains("人名")
                out += NamePart(
                    surface = uw.word,
                    cost = if (isNamePos) 950 else 1550,
                    leftId = POS_GIVEN_NAME,
                    rightId = POS_GIVEN_NAME,
                    isFromUserDict = true,
                    isStrictNamePos = isNamePos
                )
            }
        }

        if (posTable != null) {
            var addedSys = 0
            for (hit in systemHits) {
                if (!posTable.isGivenName(hit.posIndex)) continue
                val hasKanji = containsKanji(hit.surface)
                if (!hasKanji && !isKatakanaOnly(hit.surface)) continue
                if (hit.surface == secondYomi) continue
                if (seen.add(hit.surface)) {
                    val lid = posTable.leftId(hit.posIndex, POS_GIVEN_NAME)
                    val rid = posTable.rightId(hit.posIndex, POS_GIVEN_NAME)
                    out += NamePart(
                        surface = hit.surface,
                        cost = hit.cost,
                        leftId = lid,
                        rightId = rid,
                        isStrictNamePos = lid == POS_GIVEN_NAME
                    )
                    addedSys++
                    if (addedSys >= 6) break
                }
            }
        }
        return out
    }

    private fun lookupConn(conn: ConnectionMatrix.CostTable?, rid: Int, lid: Int): Int {
        return if (conn != null && rid in 0 until conn.matrixSize && lid in 0 until conn.matrixSize) {
            conn.cost(rid, lid)
        } else if (rid == 0 || lid == 0) {
            1200
        } else {
            2500
        }
    }

    private fun containsKanji(s: String): Boolean =
        s.any { it in '\u4E00'..'\u9FFF' || it in '\u3400'..'\u4DBF' || it == '々' }

    private fun isKatakanaOnly(s: String): Boolean =
        s.isNotEmpty() && s.all { (it in '\u30A1'..'\u30FC') }
}
