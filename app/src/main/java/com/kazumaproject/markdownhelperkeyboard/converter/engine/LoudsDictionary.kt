package com.kazumaproject.markdownhelperkeyboard.converter.engine

import android.content.Context
import android.util.Log
import com.kazumaproject.core.domain.extensions.hiraganaToKatakana
import com.kazumaproject.markdownhelperkeyboard.converter.ConnectionMatrix
import com.kazumaproject.markdownhelperkeyboard.converter.bitset.SuccinctBitVector
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.GnkjNgramLoader
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.MozcSegmenterTable
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.NgramScorer
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.ZeroQueryDictionary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.InputStream
import java.io.ObjectInputStream
import java.util.BitSet
import java.util.zip.ZipInputStream

data class DictHit(
    val yomi: String,
    val surface: String,
    val cost: Int,
    val posIndex: Short = 0
)

class PosTable(
    private val leftIds: ShortArray,
    private val rightIds: ShortArray
) {
    fun leftId(posIndex: Short, defaultId: Int = 1851): Int {
        val idx = posIndex.toInt()
        return if (idx in leftIds.indices) leftIds[idx].toInt() else defaultId
    }

    fun rightId(posIndex: Short, defaultId: Int = 1851): Int {
        val idx = posIndex.toInt()
        return if (idx in rightIds.indices) rightIds[idx].toInt() else defaultId
    }

    fun isPersonName(posIndex: Short): Boolean {
        val idx = posIndex.toInt()
        if (idx !in leftIds.indices) return false
        val l = leftIds[idx].toInt()
        val r = rightIds[idx].toInt()
        return l in 1921..1923 || r in 1921..1923
    }

    fun isSurname(posIndex: Short): Boolean {
        val idx = posIndex.toInt()
        if (idx !in leftIds.indices) return false
        val l = leftIds[idx].toInt()
        return l == 1923 || l == 1921
    }

    fun isGivenName(posIndex: Short): Boolean {
        val idx = posIndex.toInt()
        if (idx !in leftIds.indices) return false
        val l = leftIds[idx].toInt()
        return l == 1922 || l == 1921
    }

    companion object {
        fun loadFromStream(input: InputStream): PosTable {
            return ObjectInputStream(BufferedInputStream(input)).use { ois ->
                val left = ois.readObject() as ShortArray
                val right = ois.readObject() as ShortArray
                PosTable(left, right)
            }
        }
    }
}

/**
 * Pure-Kotlin reader for Sumire's bundled LOUDS + TokenArray binary dictionaries in `assets/`.
 * Mirrors the exact bit layout used in `louds_native.cpp` (`yomiChildrenRange`, `yomiGetTermId`,
 * `getTokenRange`, `tangoGetLetter`) backed by `SuccinctBitVector`.
 */
class LoudsTripleDictionary(
    private val yomiLbs: BitSet,
    private val yomiLbsVec: SuccinctBitVector,
    private val yomiIsLeaf: BitSet,
    private val yomiLeafVec: SuccinctBitVector,
    private val yomiLabels: CharArray,
    private val yomiTermIds: IntArray,
    private val tangoLbsVec: SuccinctBitVector,
    private val tangoLabels: CharArray,
    private val tokenPosIndices: ShortArray,
    private val tokenWordCosts: IntArray,
    private val tokenNodeIds: IntArray,
    private val tokenBvVec: SuccinctBitVector,
    private val hasPosIndices: Boolean = true
) {
    private fun yomiChildrenRange(pos: Int): Triple<Int, Int, Int>? {
        if (pos < 0) return null
        val r = yomiLbsVec.rank1(pos)
        val delim = yomiLbsVec.select0(r)
        if (delim < 0) return null
        val cs = delim + 1
        if (cs <= pos || cs >= yomiLbs.size() || !yomiLbs[cs]) return null
        val fl = delim - r + 2
        if (fl < 0 || fl >= yomiLabels.size) return null
        val endDelim = yomiLbs.nextClearBit(cs + 1)
        val ce = minOf(endDelim, cs + (yomiLabels.size - fl))
        return if (cs < ce) Triple(cs, ce, fl) else null
    }

    private fun yomiTraverse(pos: Int, ch: Char): Int {
        val (cs, ce, fl) = yomiChildrenRange(pos) ?: return -1
        for (idx in 0 until (ce - cs)) {
            if (yomiLabels[fl + idx] == ch) return cs + idx
        }
        return -1
    }

    private fun yomiGetTermId(nodeIndex: Int): Int {
        if (nodeIndex < 0 || nodeIndex >= yomiIsLeaf.size() || !yomiIsLeaf[nodeIndex]) return -1
        val leafIdx = yomiLeafVec.rank1(nodeIndex) - 1
        if (leafIdx !in yomiTermIds.indices) return -1
        return yomiTermIds[leafIdx]
    }

    private fun tangoGetLetter(tokenNodeBitIndex: Int): String {
        val sb = StringBuilder()
        var cur = tokenNodeBitIndex
        var guard = 0
        while (cur > 0 && guard++ < 128) {
            val nodeId = tangoLbsVec.rank1(cur)
            if (nodeId < 0 || nodeId >= tangoLabels.size) break
            if (nodeId > 1) {
                sb.append(tangoLabels[nodeId])
            }
            if (nodeId == 0) break
            val r0 = tangoLbsVec.rank0(cur)
            cur = tangoLbsVec.select1(r0)
        }
        return sb.reverse().toString()
    }

    private fun resolveSurface(tokenNodeId: Int, yomi: String): String = when {
        tokenNodeId == NODE_ID_SAME_AS_YOMI -> yomi
        tokenNodeId == NODE_ID_KATAKANA_OR_YOMI ->
            if (hasPosIndices) yomi.hiraganaToKatakana() else yomi
        tokenNodeId > 0 -> tangoGetLetter(tokenNodeId)
        else -> ""
    }

    private fun tokensForTermId(
        termId: Int,
        yomi: String,
        limit: Int,
        extraPredicate: ((posIndex: Short) -> Boolean)? = null,
        extraLimit: Int = 0
    ): List<DictHit> {
        if (termId < 1 || limit <= 0) return emptyList()
        val startSel0 = tokenBvVec.select0(termId)
        if (startSel0 < 0) return emptyList()
        val startRank = (startSel0 + 1) - termId
        val nextZero = tokenBvVec.select0(termId + 1)
        val endRank = minOf(
            tokenWordCosts.size,
            if (nextZero < 0) tokenWordCosts.size else startRank + (nextZero - startSel0 - 1)
        )
        val count = endRank - startRank
        if (count <= 0 || startRank < 0) return emptyList()

        val sortedRanks = Array<Int>(count) { startRank + it }
        if (count > 1) {
            sortedRanks.sortWith(compareBy { tokenWordCosts[it] })
        }
        val takeCount = minOf(limit, count)
        val out = ArrayList<DictHit>(takeCount + extraLimit.coerceAtLeast(0))
        for (i in 0 until takeCount) {
            val rank = sortedRanks[i]
            val surface = resolveSurface(tokenNodeIds[rank], yomi)
            if (surface.isNotEmpty()) {
                out.add(
                    DictHit(
                        yomi = yomi,
                        surface = surface,
                        cost = tokenWordCosts[rank],
                        posIndex = tokenPosIndices[rank]
                    )
                )
            }
        }
        if (extraPredicate != null && extraLimit > 0 && count > takeCount) {
            var addedExtra = 0
            for (i in takeCount until count) {
                val rank = sortedRanks[i]
                val posIdx = tokenPosIndices[rank]
                if (!extraPredicate(posIdx)) continue
                val surface = resolveSurface(tokenNodeIds[rank], yomi)
                if (surface.isNotEmpty()) {
                    out.add(
                        DictHit(
                            yomi = yomi,
                            surface = surface,
                            cost = tokenWordCosts[rank],
                            posIndex = posIdx
                        )
                    )
                    addedExtra++
                    if (addedExtra >= extraLimit) break
                }
            }
        }
        return out
    }

    fun exactSearch(
        yomi: String,
        limit: Int = 24,
        extraPredicate: ((posIndex: Short) -> Boolean)? = null,
        extraLimit: Int = 0
    ): List<DictHit> {
        if (yomi.isEmpty()) return emptyList()
        var pos = 0
        for (ch in yomi) {
            pos = yomiTraverse(pos, ch)
            if (pos < 0) return emptyList()
        }
        val termId = yomiGetTermId(pos)
        if (termId < 0) return emptyList()
        return tokensForTermId(termId, yomi, limit, extraPredicate, extraLimit)
    }

    fun commonPrefixSearch(text: String, startIndex: Int = 0, limitPerLength: Int = 8): List<Pair<Int, List<DictHit>>> =
        commonPrefixSearch(text = text, startIndex = startIndex) { limitPerLength }

    fun commonPrefixSearch(
        text: String,
        startIndex: Int = 0,
        extraPredicate: ((posIndex: Short) -> Boolean)? = null,
        extraLimit: Int = 0,
        limitForLength: (length: Int) -> Int
    ): List<Pair<Int, List<DictHit>>> {
        if (startIndex >= text.length) return emptyList()
        val results = ArrayList<Pair<Int, List<DictHit>>>()
        var pos = 0
        val yomiBuf = StringBuilder()
        for (i in startIndex until text.length) {
            val ch = text[i]
            pos = yomiTraverse(pos, ch)
            if (pos < 0) break
            yomiBuf.append(ch)
            val termId = yomiGetTermId(pos)
            if (termId >= 1) {
                val limit = limitForLength(yomiBuf.length).coerceAtLeast(1)
                val hits = tokensForTermId(termId, yomiBuf.toString(), limit, extraPredicate, extraLimit)
                if (hits.isNotEmpty()) {
                    results.add((i + 1) to hits)
                }
            }
        }
        return results
    }

    fun predictiveSearch(prefix: String, maxTerms: Int = 12, limitPerTerm: Int = 4): List<DictHit> {
        if (prefix.isEmpty()) return emptyList()
        var pos = 0
        for (ch in prefix) {
            pos = yomiTraverse(pos, ch)
            if (pos < 0) return emptyList()
        }
        val out = ArrayList<DictHit>()
        val queue = ArrayDeque<Pair<Int, String>>()
        queue.addLast(pos to prefix)
        var visited = 0
        while (queue.isNotEmpty() && visited < maxTerms * 8 && out.size < maxTerms * limitPerTerm) {
            val (curPos, curYomi) = queue.removeFirst()
            visited++
            val termId = yomiGetTermId(curPos)
            if (termId >= 1 && curYomi.length > prefix.length) {
                out.addAll(tokensForTermId(termId, curYomi, limitPerTerm))
            }
            val (cs, ce, fl) = yomiChildrenRange(curPos) ?: continue
            val cap = minOf(ce - cs, 10)
            for (idx in 0 until cap) {
                queue.addLast((cs + idx) to (curYomi + yomiLabels[fl + idx]))
            }
        }
        return out
    }

    fun sampleAllSurfaces(maxSurfaces: Int = 300): List<String> {
        val out = LinkedHashSet<String>(maxSurfaces)
        val maxNode = minOf(tangoLabels.size - 1, 8000)
        // Walk tokenNodeIds in order to collect valid leaf surfaces cleanly
        for (i in tokenNodeIds.indices) {
            val s = tangoGetLetter(tokenNodeIds[i])
            if (s.isNotEmpty()) {
                out.add(s)
                if (out.size >= maxSurfaces) break
            }
        }
        return out.toList()
    }

    companion object {
        const val NODE_ID_SAME_AS_YOMI = -2
        const val NODE_ID_KATAKANA_OR_YOMI = -1

        fun loadFromStreams(
            yomiStream: InputStream,
            tangoStream: InputStream,
            tokenStream: InputStream
        ): LoudsTripleDictionary {
            val (yLbs, yLeaf, yLabels, yTermIds) = ObjectInputStream(BufferedInputStream(yomiStream)).use { ois ->
                val lbs = ois.readObject() as BitSet
                val isLeaf = ois.readObject() as BitSet
                val labels = ois.readObject() as CharArray
                val termIds = ois.readObject() as IntArray
                Quad(lbs, isLeaf, labels, termIds)
            }
            val (tLbs, _, tLabels) = ObjectInputStream(BufferedInputStream(tangoStream)).use { ois ->
                val lbs = ois.readObject() as BitSet
                val isLeaf = ois.readObject() as BitSet
                val labels = ois.readObject() as CharArray
                Triple(lbs, isLeaf, labels)
            }
            var parsedHasPosIndices = true
            val (posIndices, wordCosts, nodeIds, tokBv) = ObjectInputStream(BufferedInputStream(tokenStream)).use { ois ->
                val obj1 = ois.readObject() as ShortArray
                val obj2 = ois.readObject()
                val obj3 = ois.readObject()
                if (obj3 is BitSet && obj2 is IntArray) {
                    // 3-object token stream (e.g. english/token.dat.zip): (wordCosts, nodeIds, tokBv)
                    parsedHasPosIndices = false
                    val costs = IntArray(obj1.size) { obj1[it].toInt() }
                    val pos = ShortArray(costs.size)
                    Quad(pos, costs, obj2, obj3)
                } else {
                    // 4-object token stream (e.g. system/token.dat.zip): (posIndices, wordCosts, nodeIds, tokBv)
                    parsedHasPosIndices = true
                    val costsArr = obj2 as ShortArray
                    val costs = IntArray(costsArr.size) { costsArr[it].toInt() }
                    val nodes = obj3 as IntArray
                    val bv = ois.readObject() as BitSet
                    Quad(obj1, costs, nodes, bv)
                }
            }
            return LoudsTripleDictionary(
                yomiLbs = yLbs,
                yomiLbsVec = SuccinctBitVector(yLbs),
                yomiIsLeaf = yLeaf,
                yomiLeafVec = SuccinctBitVector(yLeaf),
                yomiLabels = yLabels,
                yomiTermIds = yTermIds,
                tangoLbsVec = SuccinctBitVector(tLbs),
                tangoLabels = tLabels,
                tokenPosIndices = posIndices,
                tokenWordCosts = wordCosts,
                tokenNodeIds = nodeIds,
                tokenBvVec = SuccinctBitVector(tokBv),
                hasPosIndices = parsedHasPosIndices
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

interface ConversionDictionarySource {
    val systemDict: LoudsTripleDictionary? get() = null
    val posTable: PosTable? get() = null
    val connectionMatrix: ConnectionMatrix.CostTable? get() = null
    val englishDict: LoudsTripleDictionary? get() = null
    val emojiDict: LoudsTripleDictionary? get() = null
    val emoticonDict: LoudsTripleDictionary? get() = null
    val symbolDict: LoudsTripleDictionary? get() = null
    val kotowazaDict: LoudsTripleDictionary? get() = null
    val singleKanjiDict: LoudsTripleDictionary? get() = null
    val readingCorrectionDict: LoudsTripleDictionary? get() = null
    val englishReadingDict: LoudsTripleDictionary? get() = null
    val ngramScorer: NgramScorer? get() = null
    val segmenterTable: MozcSegmenterTable? get() = null
    val zeroQueryDict: ZeroQueryDictionary? get() = null

    fun searchCategoryHits(
        reading: String,
        enabledIds: Set<String>,
        maxPerLeaf: Int = CategoryDictionaryCatalog.MAX_HITS_PER_LEAF,
        maxTotal: Int = CategoryDictionaryCatalog.MAX_TOTAL_CATEGORY_HITS
    ): List<DictHit> = emptyList()
}

class SumireDictionaryStore(private val context: Context) : ConversionDictionarySource {
    @Volatile override var systemDict: LoudsTripleDictionary? = null
        private set
    @Volatile override var posTable: PosTable? = null
        private set
    @Volatile override var connectionMatrix: ConnectionMatrix.CostTable? = null
        private set
    @Volatile override var englishDict: LoudsTripleDictionary? = null
        private set
    @Volatile override var emojiDict: LoudsTripleDictionary? = null
        private set
    @Volatile override var emoticonDict: LoudsTripleDictionary? = null
        private set
    @Volatile override var symbolDict: LoudsTripleDictionary? = null
        private set
    @Volatile override var kotowazaDict: LoudsTripleDictionary? = null
        private set
    @Volatile override var singleKanjiDict: LoudsTripleDictionary? = null
        private set
    @Volatile override var readingCorrectionDict: LoudsTripleDictionary? = null
        private set
    @Volatile override var englishReadingDict: LoudsTripleDictionary? = null
        private set
    @Volatile override var ngramScorer: NgramScorer? = null
        private set
    @Volatile override var segmenterTable: MozcSegmenterTable? = null
        private set
    @Volatile override var zeroQueryDict: ZeroQueryDictionary? = null
        private set

    @Volatile var emojiGallery: List<String> = emptyList()
        private set
    @Volatile var emoticonGallery: List<String> = emptyList()
        private set
    @Volatile var symbolGallery: List<String> = emptyList()
        private set

    @Volatile var isSystemReady: Boolean = false
        private set

    private val categorySyncMutex = Mutex()
    @Volatile private var categoryDicts: Map<String, List<LoudsTripleDictionary>> = emptyMap()

    private val _loadingCategoryIds = MutableStateFlow<Set<String>>(emptySet())
    val loadingCategoryIds: StateFlow<Set<String>> = _loadingCategoryIds.asStateFlow()

    private val _loadedCategoryIds = MutableStateFlow<Set<String>>(emptySet())
    val loadedCategoryIds: StateFlow<Set<String>> = _loadedCategoryIds.asStateFlow()

    override fun searchCategoryHits(
        reading: String,
        enabledIds: Set<String>,
        maxPerLeaf: Int,
        maxTotal: Int
    ): List<DictHit> = CategoryDictionaryCatalog.collectCategoryHits(
        reading = reading,
        enabledIds = enabledIds,
        loadedByGroup = categoryDicts,
        maxPerLeaf = maxPerLeaf,
        maxTotal = maxTotal
    )

    suspend fun loadFastDictionaries() = withContext(Dispatchers.IO) {
        if (emojiDict == null) {
            emojiDict = runCatching {
                LoudsTripleDictionary.loadFromStreams(
                    context.assets.open("emoji/yomi_emoji.dat"),
                    context.assets.open("emoji/tango_emoji.dat"),
                    context.assets.open("emoji/token_emoji.dat"),
                )
            }.onFailure { Log.w("SumireDict", "emoji load failed", it) }.getOrNull()
            emojiGallery = emojiDict?.sampleAllSurfaces(1500).orEmpty()
        }
        if (emoticonDict == null) {
            emoticonDict = runCatching {
                LoudsTripleDictionary.loadFromStreams(
                    context.assets.open("emoticon/yomi_emoticon.dat"),
                    context.assets.open("emoticon/tango_emoticon.dat"),
                    context.assets.open("emoticon/token_emoticon.dat"),
                )
            }.onFailure { Log.w("SumireDict", "emoticon load failed", it) }.getOrNull()
            emoticonGallery = emoticonDict?.sampleAllSurfaces(160).orEmpty()
        }
        if (symbolDict == null) {
            symbolDict = runCatching {
                LoudsTripleDictionary.loadFromStreams(
                    context.assets.open("symbol/yomi_symbol.dat"),
                    context.assets.open("symbol/tango_symbol.dat"),
                    context.assets.open("symbol/token_symbol.dat"),
                )
            }.onFailure { Log.w("SumireDict", "symbol load failed", it) }.getOrNull()
            symbolGallery = symbolDict?.sampleAllSurfaces(200).orEmpty()
        }
        if (kotowazaDict == null) {
            kotowazaDict = runCatching {
                LoudsTripleDictionary.loadFromStreams(
                    context.assets.open("kotowaza/yomi_kotowaza.dat"),
                    context.assets.open("kotowaza/tango_kotowaza.dat"),
                    context.assets.open("kotowaza/token_kotowaza.dat"),
                )
            }.getOrNull()
        }
        if (singleKanjiDict == null) {
            singleKanjiDict = runCatching {
                LoudsTripleDictionary.loadFromStreams(
                    context.assets.open("single_kanji/yomi_singleKanji.dat"),
                    context.assets.open("single_kanji/tango_singleKanji.dat"),
                    context.assets.open("single_kanji/token_singleKanji.dat"),
                )
            }.getOrNull()
        }
        if (readingCorrectionDict == null) {
            readingCorrectionDict = runCatching {
                LoudsTripleDictionary.loadFromStreams(
                    context.assets.open("reading_correction/yomi_reading_correction.dat"),
                    context.assets.open("reading_correction/tango_reading_correction.dat"),
                    context.assets.open("reading_correction/token_reading_correction.dat"),
                )
            }.getOrNull()
        }
        if (ngramScorer == null) {
            ngramScorer = runCatching {
                val ngramBytes = context.assets.open("ngram/system_ngram.dat").use { it.readBytes() }
                val unigramBytes = context.assets.open("ngram/system_ngram_unigram.dat").use { it.readBytes() }
                val standaloneBytes = context.assets.open("ngram/system_ngram_standalone_unigram.dat").use { it.readBytes() }
                GnkjNgramLoader.buildScorer(ngramBytes, unigramBytes, standaloneBytes)
            }.onFailure { Log.w("SumireDict", "ngram load failed", it) }.getOrNull()
        }
        if (segmenterTable == null) {
            segmenterTable = runCatching {
                val segBytes = context.assets.open("mozc/segmenter.dat").use { it.readBytes() }
                val attrBytes = context.assets.open("mozc/node_attribute_by_lid.dat").use { it.readBytes() }
                MozcSegmenterTable.load(segBytes, attrBytes)
            }.onFailure { Log.w("SumireDict", "segmenter load failed", it) }.getOrNull()
        }
        if (zeroQueryDict == null) {
            zeroQueryDict = runCatching {
                val genStr = context.assets.open("mozc/zero_query/zero_query_string.data").use { it.readBytes() }
                val genTok = context.assets.open("mozc/zero_query/zero_query_token.data").use { it.readBytes() }
                val numStr = context.assets.open("mozc/zero_query/zero_query_number_string.data").use { it.readBytes() }
                val numTok = context.assets.open("mozc/zero_query/zero_query_number_token.data").use { it.readBytes() }
                ZeroQueryDictionary.load(genStr, genTok, numStr, numTok)
            }.onFailure { Log.w("SumireDict", "zero_query load failed", it) }.getOrNull()
        }
    }

    suspend fun loadSystemDictionary() = withContext(Dispatchers.IO) {
        if (posTable == null) {
            posTable = runCatching {
                context.assets.open("pos_table.dat").use { PosTable.loadFromStream(it) }
            }.onFailure { Log.w("SumireDict", "pos_table load failed", it) }.getOrNull()
        }
        if (connectionMatrix == null) {
            connectionMatrix = runCatching {
                openZipEntry("connectionId.dat.zip").use { loadDenseConnectionMatrix(it) }
            }.onFailure { Log.w("SumireDict", "connectionId load failed", it) }.getOrNull()
        }
        if (systemDict == null) {
            systemDict = runCatching {
                openZipEntry("system/yomi.dat.zip").use { y ->
                    openZipEntry("system/tango.dat.zip").use { t ->
                        openZipEntry("system/token.dat.zip").use { k ->
                            LoudsTripleDictionary.loadFromStreams(y, t, k)
                        }
                    }
                }
            }.onFailure { Log.w("SumireDict", "system dict load failed", it) }.getOrNull()
        }
        isSystemReady = systemDict != null
    }

    suspend fun loadEnglishDictionary() = withContext(Dispatchers.IO) {
        if (englishDict == null) {
            englishDict = runCatching {
                openZipEntry("english/reading.dat.zip").use { y ->
                    context.assets.open("english/word.dat").use { t ->
                        openZipEntry("english/token.dat.zip").use { k ->
                            LoudsTripleDictionary.loadFromStreams(y, t, k)
                        }
                    }
                }
            }.onFailure { Log.w("SumireDict", "english dict load failed", it) }.getOrNull()
        }
        if (englishReadingDict == null) {
            englishReadingDict = runCatching {
                openZipEntry("english_reading/yomi.dat.zip").use { y ->
                    openZipEntry("english_reading/tango.dat.zip").use { t ->
                        openZipEntry("english_reading/token.dat.zip").use { k ->
                            LoudsTripleDictionary.loadFromStreams(y, t, k)
                        }
                    }
                }
            }.onFailure { Log.w("SumireDict", "english_reading dict load failed", it) }.getOrNull()
        }
    }

    suspend fun syncCategoryDictionaries(enabledIds: Set<String>) = withContext(Dispatchers.IO) {
        val targetIds = CategoryDictionaryCatalog.normalizeIds(enabledIds)
        categorySyncMutex.withLock {
            // Release disabled category dictionaries immediately to free memory.
            val currentMap = categoryDicts.toMutableMap()
            var releasedAny = false
            val iterator = currentMap.keys.iterator()
            while (iterator.hasNext()) {
                val id = iterator.next()
                if (id !in targetIds) {
                    iterator.remove()
                    releasedAny = true
                }
            }
            if (releasedAny) {
                val snapshot = currentMap.toMap()
                categoryDicts = snapshot
                _loadedCategoryIds.value = snapshot.keys
            }

            val missingIds = CategoryDictionaryCatalog.ALL_GROUPS
                .map { it.id }
                .filter { it in targetIds && it !in currentMap }
            if (missingIds.isEmpty()) {
                _loadingCategoryIds.value = emptySet()
                return@withLock
            }

            _loadingCategoryIds.value = missingIds.toSet()
            try {
                for (groupId in missingIds) {
                    val group = CategoryDictionaryCatalog.groupById(groupId) ?: continue
                    val loadedList = ArrayList<LoudsTripleDictionary>(group.assetDirs.size)
                    for (dir in group.assetDirs) {
                        val dict = runCatching {
                            openZipEntry("categories/$dir/yomi.dat.zip").use { y ->
                                openZipEntry("categories/$dir/tango.dat.zip").use { t ->
                                    openZipEntry("categories/$dir/token.dat.zip").use { k ->
                                        LoudsTripleDictionary.loadFromStreams(y, t, k)
                                    }
                                }
                            }
                        }.onFailure {
                            Log.w("SumireDict", "category dict load failed: $dir", it)
                        }.getOrNull()
                        if (dict != null) {
                            loadedList.add(dict)
                        }
                    }
                    if (loadedList.isNotEmpty()) {
                        currentMap[groupId] = loadedList.toList()
                        val snapshot = currentMap.toMap()
                        categoryDicts = snapshot
                        _loadedCategoryIds.value = snapshot.keys
                    }
                    _loadingCategoryIds.value = _loadingCategoryIds.value - groupId
                }
            } finally {
                _loadingCategoryIds.value = emptySet()
            }
        }
    }

    private fun openZipEntry(assetPath: String): InputStream {
        val zis = ZipInputStream(BufferedInputStream(context.assets.open(assetPath)))
        zis.nextEntry
        return zis
    }

    companion object {
        private const val MATRIX_DIM = 2672

        fun loadDenseConnectionMatrix(input: InputStream): ConnectionMatrix.CostTable? {
            val expectedShorts = MATRIX_DIM * MATRIX_DIM
            val shorts = ShortArray(expectedShorts)
            val buf = ByteArray(16384)
            var shortIdx = 0
            var carry = -1
            while (shortIdx < expectedShorts) {
                val read = input.read(buf)
                if (read <= 0) break
                var i = 0
                if (carry >= 0) {
                    shorts[shortIdx++] = ((carry shl 8) or (buf[0].toInt() and 0xFF)).toShort()
                    carry = -1
                    i = 1
                }
                while (i + 1 < read && shortIdx < expectedShorts) {
                    val hi = buf[i].toInt() and 0xFF
                    val lo = buf[i + 1].toInt() and 0xFF
                    shorts[shortIdx++] = ((hi shl 8) or lo).toShort()
                    i += 2
                }
                if (i < read) {
                    carry = buf[i].toInt() and 0xFF
                }
            }
            if (shortIdx != expectedShorts) return null
            return ConnectionMatrix.fromShortArray(shorts, MATRIX_DIM)
        }
    }
}
