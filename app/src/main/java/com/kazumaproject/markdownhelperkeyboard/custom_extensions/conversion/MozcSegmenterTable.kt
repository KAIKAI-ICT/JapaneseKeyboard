package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Pure Kotlin reader for Mozc's bundled segmenter & node-attribute tables:
 * - `mozc/segmenter.dat` (`MSGM` compressed boundary bitarray + prefix/suffix boundary penalties)
 * - `mozc/node_attribute_by_lid.dat` (`MNAT` bitflags per left-POS ID)
 */
class MozcSegmenterTable(
    private val lNumElements: Int,
    private val rNumElements: Int,
    private val lTable: IntArray,
    private val rTable: IntArray,
    private val bitarray: ByteArray,
    private val boundaryData: IntArray,
    private val nodeAttrByLid: IntArray
) {
    /**
     * Returns true when a bunsetsu boundary should exist between [prevRightId] and [nextLeftId].
     */
    fun isBoundary(prevRightId: Int, nextLeftId: Int): Boolean {
        if (prevRightId <= 0 || nextLeftId <= 0) return true
        if (prevRightId >= rTable.size || nextLeftId >= lTable.size) return true
        val rCls = rTable[prevRightId]
        val lCls = lTable[nextLeftId]
        if (rCls < 0 || rCls >= rNumElements || lCls < 0 || lCls >= lNumElements) return true
        val bitIdx = rCls * lNumElements + lCls
        val byteIdx = bitIdx ushr 3
        if (byteIdx >= bitarray.size) return true
        return ((bitarray[byteIdx].toInt() ushr (bitIdx and 7)) and 1) != 0
    }

    fun prefixPenalty(leftId: Int): Int {
        val idx = leftId * 2
        return if (leftId > 0 && idx in boundaryData.indices) boundaryData[idx] else 0
    }

    fun suffixPenalty(rightId: Int): Int {
        val idx = rightId * 2 + 1
        return if (rightId > 0 && idx in boundaryData.indices) boundaryData[idx] else 0
    }

    fun startsWithParticle(leftId: Int): Boolean {
        return leftId in nodeAttrByLid.indices && (nodeAttrByLid[leftId] and ATTR_STARTS_WITH_PARTICLE) != 0
    }

    /**
     * Computes a calibrated Viterbi transition cost adjustment using Mozc segmenter rules.
     * - BOS -> particle is penalized using scaled prefixPenalty.
     * - Intra-bunsetsu transitions (isBoundary == false) receive a modest cohesion bonus.
     * - Mid-sentence boundaries penalize unnatural starts (particles starting a bunsetsu) or ends.
     */
    fun boundaryCostAdjustment(prevRightId: Int, nextLeftId: Int): Int {
        if (prevRightId == 0) {
            // BOS transition
            val startPenalty = (prefixPenalty(nextLeftId) * 0.35f).toInt()
            val particleLeadPenalty = if (startsWithParticle(nextLeftId)) 240 else 0
            return startPenalty + particleLeadPenalty
        }
        if (nextLeftId == 0) {
            // EOS transition
            return (suffixPenalty(prevRightId) * 0.25f).toInt()
        }
        return if (isBoundary(prevRightId, nextLeftId)) {
            val leftCost = (prefixPenalty(nextLeftId) * 0.22f).toInt()
            val rightCost = (suffixPenalty(prevRightId) * 0.22f).toInt()
            val particleCost = if (startsWithParticle(nextLeftId)) 220 else 0
            leftCost + rightCost + particleCost
        } else {
            -INTRA_BUNSETSU_COHESION_BONUS
        }
    }

    companion object {
        private const val MAGIC_SEGMENTER = "MSGM"
        private const val MAGIC_NODE_ATTR = "MNAT"
        const val ATTR_STARTS_WITH_PARTICLE = 1
        const val INTRA_BUNSETSU_COHESION_BONUS = 160

        fun load(segmenterBytes: ByteArray, nodeAttributeBytes: ByteArray?): MozcSegmenterTable? {
            if (segmenterBytes.size < 32) return null
            val segMagic = String(segmenterBytes, 0, 4, Charsets.US_ASCII)
            if (segMagic != MAGIC_SEGMENTER) return null

            val buf = ByteBuffer.wrap(segmenterBytes).order(ByteOrder.LITTLE_ENDIAN)
            val version = buf.getInt(4)
            val lNum = buf.getInt(8)
            val rNum = buf.getInt(12)
            val lSize = buf.getInt(16)
            val rSize = buf.getInt(20)
            val bitSize = buf.getInt(24)
            val boundarySize = buf.getInt(28)
            if (version < 1 || lNum <= 0 || rNum <= 0 || lSize <= 0 || rSize <= 0 || bitSize <= 0 || boundarySize <= 0) {
                return null
            }

            val expectedSize = 32 + lSize * 2 + rSize * 2 + bitSize + boundarySize * 2
            if (expectedSize > segmenterBytes.size) return null

            var offset = 32
            val lTable = IntArray(lSize) {
                val v = buf.getShort(offset).toInt() and 0xFFFF
                offset += 2
                v
            }
            val rTable = IntArray(rSize) {
                val v = buf.getShort(offset).toInt() and 0xFFFF
                offset += 2
                v
            }
            val bitarray = segmenterBytes.copyOfRange(offset, offset + bitSize)
            offset += bitSize
            val boundaryData = IntArray(boundarySize) {
                val v = buf.getShort(offset).toInt() and 0xFFFF
                offset += 2
                v
            }

            val nodeAttrs = nodeAttributeBytes?.let(::parseNodeAttributes) ?: IntArray(0)
            return MozcSegmenterTable(
                lNumElements = lNum,
                rNumElements = rNum,
                lTable = lTable,
                rTable = rTable,
                bitarray = bitarray,
                boundaryData = boundaryData,
                nodeAttrByLid = nodeAttrs
            )
        }

        fun parseNodeAttributes(bytes: ByteArray): IntArray {
            if (bytes.size < 12) return IntArray(0)
            val magic = String(bytes, 0, 4, Charsets.US_ASCII)
            if (magic != MAGIC_NODE_ATTR) return IntArray(0)
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val version = buf.getInt(4)
            val lidCount = buf.getInt(8)
            if (version < 1 || lidCount <= 0 || 12 + lidCount * 4 > bytes.size) return IntArray(0)
            return IntArray(lidCount) { idx ->
                buf.getInt(12 + idx * 4)
            }
        }
    }
}
