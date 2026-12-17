package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Pure Kotlin reader and scorer for Sumire's bundled GNKJ binary N-gram tables:
 * - `ngram/system_ngram.dat` (2..5 word surface sequences)
 * - `ngram/system_ngram_unigram.dat` (1-word unigrams)
 * - `ngram/system_ngram_standalone_unigram.dat` (standalone 1-word unigrams)
 */
class NgramScorer(
    val ngrams: Set<List<String>>,
    val unigrams: Set<String>,
    val standaloneUnigrams: Set<String>,
    val bigramFirstMap: Map<String, List<String>>
) {
    /**
     * Scores a segmented conversion path (Negative = cost reduction / boost).
     */
    fun scoreSegments(segments: List<String>): Int {
        if (segments.isEmpty()) return 0
        var adjustment = 0
        if (segments.size == 1) {
            val single = segments[0]
            if (single == PLACEHOLDER_TOKEN) return 0
            if (single in standaloneUnigrams) adjustment -= STANDALONE_UNIGRAM_BONUS
            if (single in unigrams) adjustment -= UNIGRAM_BONUS
            return adjustment
        }

        for (seg in segments) {
            if (seg != PLACEHOLDER_TOKEN && seg in unigrams) {
                adjustment -= SEGMENT_UNIGRAM_BONUS
            }
        }

        val maxWindow = minOf(5, segments.size)
        for (start in segments.indices) {
            for (len in 2..maxWindow) {
                if (start + len > segments.size) break
                val slice = segments.subList(start, start + len)
                if (!slice.contains(PLACEHOLDER_TOKEN) && slice in ngrams) {
                    adjustment -= when (len) {
                        2 -> BIGRAM_BONUS
                        3 -> TRIGRAM_BONUS
                        4 -> FOURGRAM_BONUS
                        else -> FIVEGRAM_BONUS
                    }
                }
            }
        }
        return adjustment
    }

    /**
     * Scores a single exact-dictionary surface candidate (Negative = boost).
     */
    fun scoreSingleSurface(surface: String, isStandalone: Boolean): Int {
        if (surface.isEmpty() || surface == PLACEHOLDER_TOKEN) return 0
        var adjustment = 0
        if (surface in unigrams) adjustment -= UNIGRAM_BONUS
        if (isStandalone && surface in standaloneUnigrams) adjustment -= STANDALONE_UNIGRAM_BONUS
        return adjustment
    }

    /**
     * Suggests high-frequency continuation words following [previousWord] using 2-gram prefix matches.
     */
    fun nextWords(previousWord: String, maxResults: Int = 6): List<String> {
        if (previousWord.isBlank() || previousWord == PLACEHOLDER_TOKEN || maxResults <= 0) return emptyList()
        return bigramFirstMap[previousWord]
            ?.asSequence()
            ?.filter { it != PLACEHOLDER_TOKEN }
            ?.take(maxResults)
            ?.toList()
            .orEmpty()
    }

    companion object {
        private const val PLACEHOLDER_TOKEN = "VAR"
        const val UNIGRAM_BONUS = 420
        const val SEGMENT_UNIGRAM_BONUS = 280
        const val STANDALONE_UNIGRAM_BONUS = 520
        const val BIGRAM_BONUS = 950
        const val TRIGRAM_BONUS = 1550
        const val FOURGRAM_BONUS = 2100
        const val FIVEGRAM_BONUS = 2500

        val EMPTY = NgramScorer(
            ngrams = emptySet(),
            unigrams = emptySet(),
            standaloneUnigrams = emptySet(),
            bigramFirstMap = emptyMap()
        )
    }
}

object GnkjNgramLoader {
    private const val MAGIC = "GNKJ"
    private const val HEADER_BYTES = 80

    data class ParsedEntry(
        val prefixTag: Int,
        val words: List<String>
    )

    fun parseRecords(bytes: ByteArray): List<ParsedEntry> {
        if (bytes.size < HEADER_BYTES) return emptyList()
        val magic = String(bytes, 0, 4, Charsets.US_ASCII)
        if (magic != MAGIC) return emptyList()

        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val version = buf.getInt(4)
        val expectedCount = buf.getInt(8)
        if (version < 1 || expectedCount <= 0) return emptyList()

        val s12 = buf.getInt(12 * 4)
        val s13 = buf.getInt(13 * 4)
        val s14 = buf.getInt(14 * 4)
        val nblocks = buf.getInt(17 * 4)
        if (nblocks <= 0 || s12 < HEADER_BYTES || s13 < s12 || s14 > bytes.size || s13 > s14) {
            return emptyList()
        }
        val blockTableBytes = (nblocks + 1) * 4
        if (s12 + blockTableBytes > bytes.size) return emptyList()

        val blockOffsets = IntArray(nblocks + 1) { idx ->
            buf.getInt(s12 + idx * 4)
        }

        val out = ArrayList<ParsedEntry>(expectedCount)
        for (b in 0 until nblocks) {
            val start = s13 + blockOffsets[b]
            val end = s13 + blockOffsets[b + 1]
            if (start < s13 || end > s14 || start >= end) continue

            var p = start
            val firstLen = bytes[p++].toInt() and 0xFF
            if (p + firstLen > end) continue
            var prevRecord = bytes.copyOfRange(p, p + firstLen)
            p += firstLen
            decodeRecord(prevRecord)?.let { out.add(it) }

            while (p + 2 <= end) {
                val shared = bytes[p++].toInt() and 0xFF
                val remLen = bytes[p++].toInt() and 0xFF
                if (shared > prevRecord.size || p + remLen > end) break
                val nextRecord = ByteArray(shared + remLen)
                if (shared > 0) {
                    System.arraycopy(prevRecord, 0, nextRecord, 0, shared)
                }
                if (remLen > 0) {
                    System.arraycopy(bytes, p, nextRecord, shared, remLen)
                }
                p += remLen
                prevRecord = nextRecord
                decodeRecord(nextRecord)?.let { out.add(it) }
            }
        }
        return out
    }

    private fun decodeRecord(rec: ByteArray): ParsedEntry? {
        if (rec.size < 3) return null
        val prefixTag = ((rec[1].toInt() and 0xFF) shl 8) or (rec[0].toInt() and 0xFF)
        var q = 2
        val words = ArrayList<String>(4)
        while (q < rec.size) {
            val len = rec[q++].toInt() and 0xFF
            if (q + len > rec.size) return null
            if (len > 0) {
                words.add(String(rec, q, len, Charsets.UTF_8))
            }
            q += len
        }
        if (words.isEmpty()) return null
        return ParsedEntry(prefixTag = prefixTag, words = words)
    }

    fun buildScorer(
        ngramBytes: ByteArray?,
        unigramBytes: ByteArray?,
        standaloneUnigramBytes: ByteArray?
    ): NgramScorer {
        val ngramEntries = ngramBytes?.let(::parseRecords).orEmpty()
        val unigramEntries = unigramBytes?.let(::parseRecords).orEmpty()
        val standaloneEntries = standaloneUnigramBytes?.let(::parseRecords).orEmpty()

        val ngramSet = HashSet<List<String>>(ngramEntries.size)
        val bigramMap = HashMap<String, LinkedHashSet<String>>()
        for (entry in ngramEntries) {
            if (entry.words.size >= 2) {
                ngramSet.add(entry.words)
                if (entry.words.size == 2) {
                    val w1 = entry.words[0]
                    val w2 = entry.words[1]
                    if (w1.isNotBlank() && w2.isNotBlank()) {
                        bigramMap.getOrPut(w1) { LinkedHashSet() }.add(w2)
                    }
                }
            }
        }

        val unigramSet = HashSet<String>(unigramEntries.size)
        for (entry in unigramEntries) {
            entry.words.firstOrNull()?.let { unigramSet.add(it) }
        }

        val standaloneSet = HashSet<String>(standaloneEntries.size)
        for (entry in standaloneEntries) {
            entry.words.firstOrNull()?.let { standaloneSet.add(it) }
        }

        return NgramScorer(
            ngrams = ngramSet,
            unigrams = unigramSet,
            standaloneUnigrams = standaloneSet,
            bigramFirstMap = bigramMap.mapValues { it.value.toList() }
        )
    }
}
