package com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QwertyFlickSpecTest {

    @Test
    fun digitAndSymbolModeMapsTopRowDigitsAndLowerRowSymbols() {
        assertEquals("1", QwertyFlickSpec.flickUpOutputFor('q', QwertyFlickUpMode.DIGIT_AND_SYMBOL))
        assertEquals("0", QwertyFlickSpec.flickUpOutputFor('p', QwertyFlickUpMode.DIGIT_AND_SYMBOL))
        assertEquals("@", QwertyFlickSpec.flickUpOutputFor('a', QwertyFlickUpMode.DIGIT_AND_SYMBOL))
        assertEquals("?", QwertyFlickSpec.flickUpOutputFor('M', QwertyFlickUpMode.DIGIT_AND_SYMBOL))
    }

    @Test
    fun uppercaseAndOffModesBehaveCorrectly() {
        assertEquals("Q", QwertyFlickSpec.flickUpOutputFor('q', QwertyFlickUpMode.UPPERCASE))
        assertNull(QwertyFlickSpec.cornerHintFor('q', QwertyFlickUpMode.UPPERCASE))
        assertNull(QwertyFlickSpec.flickUpOutputFor('q', QwertyFlickUpMode.OFF))
    }
}
