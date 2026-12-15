package com.kazumaproject.markdownhelperkeyboard.converter.native_engine

internal object ConverterNativeBridge {
    const val isAvailable: Boolean = false
    const val keepJavaCopiesForTest: Boolean = true
    const val forceKotlinFallbackForTest: Boolean = true

    fun nativeCreateDenseConnectionMatrix(connectionIds: ShortArray, matrixSize: Int): Long = 0L

    fun nativeCreateCompactConnectionMatrix(
        data: ByteArray,
        matrixSize: Int,
        chunkBitsSize: Int,
        defaultCosts: ShortArray,
        chunkBitsOffsets: IntArray,
        compactBitsOffsets: IntArray,
        valuesOffsets: IntArray,
        chunkRankStarts: IntArray,
        compactRankStarts: IntArray,
        rankPrefixes: IntArray,
    ): Long = 0L

    fun nativeConnectionCost(handle: Long, rid: Int, lid: Int): Int = 0
}
