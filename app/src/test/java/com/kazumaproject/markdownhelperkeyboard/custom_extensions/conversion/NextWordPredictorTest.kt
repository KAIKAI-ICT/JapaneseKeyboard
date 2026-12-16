package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NextWordPredictorTest {

    @Test
    fun learnedBigramsTakePriorityOverBuiltinContinuations() {
        val results = NextWordPredictor.predict(
            previousWord = "今日",
            learnedBigrams = listOf("の会議", "は")
        )
        assertEquals("の会議", results.first())
        assertEquals(1, results.count { it == "は" })
        assertTrue(results.contains("も"))
    }

    @Test
    fun predictsJapaneseAndEnglishContinuations() {
        val ja = NextWordPredictor.predict("ありがとう")
        assertTrue(ja.contains("ございます"))

        val en = NextWordPredictor.predict("Thank")
        assertTrue(en.contains("you"))
    }

    @Test
    fun emptyPreviousWordReturnsEmpty() {
        assertEquals(emptyList<String>(), NextWordPredictor.predict("   "))
    }
}
