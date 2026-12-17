package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import kotlin.math.abs

data class SpellCorrectionCandidate(
    val word: String,
    val distance: Double,
    val penalty: Int
)

/**
 * Pure Kotlin QWERTY-adjacency weighted Damerau-Levenshtein spell corrector for English typing.
 * Generates bounded candidate query variants (adjacent transpositions, deletions, QWERTY neighbor
 * substitutions) and re-ranks dictionary candidates using layout-aware edit distance.
 */
object EnglishSpellCorrector {

    private val QWERTY_POSITIONS: Map<Char, Pair<Int, Int>> = buildMap {
        val rows = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
        rows.forEachIndexed { rowIdx, keys ->
            keys.forEachIndexed { colIdx, ch ->
                put(ch, rowIdx to colIdx)
            }
        }
    }

    private val QWERTY_NEIGHBORS: Map<Char, List<Char>> = buildMap {
        for ((ch, pos) in QWERTY_POSITIONS) {
            val neighbors = ArrayList<Pair<Int, Char>>(8)
            for ((other, otherPos) in QWERTY_POSITIONS) {
                if (ch == other) continue
                val dr = abs(pos.first - otherPos.first)
                val dc = abs(pos.second - otherPos.second)
                if (dr <= 1 && dc <= 1) {
                    val rank = when {
                        dr == 0 && dc == 1 -> 0 // Same-row horizontal slip (most common on touchscreens)
                        dr == 1 && dc == 0 -> 1 // Vertical slip
                        else -> 2               // Diagonal slip
                    }
                    neighbors.add(rank to other)
                }
            }
            put(ch, neighbors.sortedBy { it.first }.map { it.second })
        }
    }

    fun isAdjacentQwerty(a: Char, b: Char): Boolean {
        val la = a.lowercaseChar()
        val lb = b.lowercaseChar()
        if (la == lb) return true
        val p1 = QWERTY_POSITIONS[la] ?: return false
        val p2 = QWERTY_POSITIONS[lb] ?: return false
        return abs(p1.first - p2.first) <= 1 && abs(p1.second - p2.second) <= 1
    }

    /**
     * Generates likely intended spellings for [input] (lowercase ASCII letters) to probe against
     * exact dictionary lookup without brute-forcing the full lexicon.
     */
    fun generateQueryVariants(input: String, maxVariants: Int = 36): List<String> {
        val clean = input.lowercase()
        if (clean.length < 2 || !clean.all { it in 'a'..'z' }) return emptyList()

        val seen = LinkedHashSet<String>(maxVariants * 2)

        // 1. Adjacent character transpositions (e.g. "teh" -> "the", "recieve" -> "receive")
        for (i in 0 until clean.length - 1) {
            if (clean[i] != clean[i + 1]) {
                val swapped = clean.substring(0, i) + clean[i + 1] + clean[i] + clean.substring(i + 2)
                if (seen.add(swapped) && seen.size >= maxVariants) return seen.toList()
            }
        }

        // 2. Single-character deletions (e.g. "helllo" -> "hello", "keyyboard" -> "keyboard")
        if (clean.length >= 3) {
            for (i in clean.indices) {
                val deleted = clean.removeRange(i, i + 1)
                if (seen.add(deleted) && seen.size >= maxVariants) return seen.toList()
            }
        }

        // 3. QWERTY adjacent-key substitutions (round-robin across positions so any single-letter typo is covered)
        val maxNeighborCount = clean.maxOfOrNull { QWERTY_NEIGHBORS[it]?.size ?: 0 } ?: 0
        for (nbIdx in 0 until maxNeighborCount) {
            for (i in clean.indices) {
                val neighbors = QWERTY_NEIGHBORS[clean[i]].orEmpty()
                if (nbIdx < neighbors.size) {
                    val replaced = clean.substring(0, i) + neighbors[nbIdx] + clean.substring(i + 1)
                    if (seen.add(replaced) && seen.size >= maxVariants) return seen.toList()
                }
            }
        }

        // 4. Common omitted-letter insertions (vowels & duplicated consonants) for length >= 4
        if (clean.length >= 4) {
            val commonLetters = charArrayOf('e', 'a', 'i', 'o', 'u', 'n', 'r', 's', 't', 'l')
            for (i in 1..clean.length) {
                if (i > 0 && clean[i - 1] in "lnrstp") {
                    val doubled = clean.substring(0, i) + clean[i - 1] + clean.substring(i)
                    if (seen.add(doubled) && seen.size >= maxVariants) return seen.toList()
                }
                for (ch in commonLetters) {
                    val inserted = clean.substring(0, i) + ch + clean.substring(i)
                    if (seen.add(inserted) && seen.size >= maxVariants) return seen.toList()
                }
            }
        }

        return seen.take(maxVariants)
    }

    /**
     * QWERTY-weighted Damerau-Levenshtein distance between two lowercase strings.
     */
    fun weightedEditDistance(source: String, target: String): Double {
        val a = source.lowercase()
        val b = target.lowercase()
        val n = a.length
        val m = b.length
        if (n == 0) return m.toDouble()
        if (m == 0) return n.toDouble()

        val dp = Array(n + 1) { DoubleArray(m + 1) }
        for (i in 0..n) dp[i][0] = i * 0.95
        for (j in 0..m) dp[0][j] = j * 0.95

        for (i in 1..n) {
            for (j in 1..m) {
                val costSub = when {
                    a[i - 1] == b[j - 1] -> 0.0
                    isAdjacentQwerty(a[i - 1], b[j - 1]) -> 0.55
                    else -> 1.0
                }
                val delCost = if (i >= 2 && a[i - 1] == a[i - 2]) 0.5 else 0.95
                val insCost = if (j >= 2 && b[j - 1] == b[j - 2]) 0.5 else 0.95

                var best = minOf(
                    dp[i - 1][j] + delCost,
                    dp[i][j - 1] + insCost,
                    dp[i - 1][j - 1] + costSub
                )
                if (i >= 2 && j >= 2 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = minOf(best, dp[i - 2][j - 2] + 0.65)
                }
                dp[i][j] = best
            }
        }
        return dp[n][m]
    }

    /**
     * Ranks dictionary candidates against [input] using QWERTY-weighted edit distance and dictionary cost.
     */
    fun rankCorrections(
        input: String,
        candidates: List<Pair<String, Int>>,
        maxDistance: Double = 2.05,
        maxResults: Int = 5
    ): List<SpellCorrectionCandidate> {
        val clean = input.lowercase()
        if (clean.length < 2 || candidates.isEmpty()) return emptyList()

        val bestByWord = LinkedHashMap<String, SpellCorrectionCandidate>()
        for ((surface, dictCost) in candidates) {
            val lower = surface.lowercase()
            if (lower == clean || lower.isEmpty()) continue
            if (abs(lower.length - clean.length) > 2) continue
            val dist = weightedEditDistance(clean, lower)
            if (dist <= maxDistance) {
                val penalty = (dist * 1400.0).toInt() + (dictCost.coerceAtLeast(0) / 5)
                val existing = bestByWord[lower]
                if (existing == null || penalty < existing.penalty) {
                    bestByWord[lower] = SpellCorrectionCandidate(
                        word = surface,
                        distance = dist,
                        penalty = penalty
                    )
                }
            }
        }

        return bestByWord.values
            .sortedWith(compareBy<SpellCorrectionCandidate> { it.penalty }.thenBy { it.distance })
            .take(maxResults)
    }
}
