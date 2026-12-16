package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import org.junit.Assert.assertTrue
import org.junit.Test

class KanaTypoCorrectorTest {

    @Test
    fun generatesSmallYouonAndCommonSlips() {
        val kyou = KanaTypoCorrector.generateVariants("きよう").map { it.reading }
        assertTrue(kyou.contains("きょう"))

        val konnichiwa = KanaTypoCorrector.generateVariants("こんにちわ").map { it.reading }
        assertTrue(konnichiwa.contains("こんにちは"))
    }

    @Test
    fun generatesMissingDakutenAndSokuonVariants() {
        val gakkou = KanaTypoCorrector.generateVariants("かっこう").map { it.reading }
        assertTrue(gakkou.contains("がっこう"))

        val sokuon = KanaTypoCorrector.generateVariants("がつこう").map { it.reading }
        assertTrue(sokuon.contains("がっこう"))
    }

    @Test
    fun singleCharInputReturnsNoVariants() {
        assertTrue(KanaTypoCorrector.generateVariants("あ").isEmpty())
    }
}
