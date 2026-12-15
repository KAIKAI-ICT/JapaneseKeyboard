package com.kazumaproject.markdownhelperkeyboard.custom_extensions.datetime

import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_DATE
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_EXACT_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_KANA_LITERAL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_TIME
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KanaReadingDateTimeConverterTest {

    @Test
    fun singleCharacterReadingProducesNoCandidates() {
        assertTrue(KanaReadingDateTimeConverter.generateItems("あ").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.buildCandidates("あ").isEmpty())
    }

    @Test
    fun twoDigitReadingProducesDateOnlyAndNoTime() {
        val items = KanaReadingDateTimeConverter.generateItems("あか") // 12
        assertEquals(
            listOf(
                KanaDateTimeItem("1/2", KanaDateTimeKind.DATE),
                KanaDateTimeItem("1月2日", KanaDateTimeKind.DATE)
            ),
            items
        )
    }

    @Test
    fun leadingZeroTwoDigitsIsRejectedForBothDateAndTime() {
        assertTrue(KanaReadingDateTimeConverter.generateItems("わか").isEmpty()) // 02
        assertTrue(KanaReadingDateTimeConverter.generateItems("わわ").isEmpty()) // 00
    }

    @Test
    fun leadingZeroThreeAndFourDigitsGenerateTimeOnly() {
        assertEquals(
            listOf(
                KanaDateTimeItem("0:12", KanaDateTimeKind.TIME),
                KanaDateTimeItem("0時12分", KanaDateTimeKind.TIME)
            ),
            KanaReadingDateTimeConverter.generateItems("わあか") // 012
        )

        assertEquals(
            listOf(
                KanaDateTimeItem("00:12", KanaDateTimeKind.TIME),
                KanaDateTimeItem("0時12分", KanaDateTimeKind.TIME)
            ),
            KanaReadingDateTimeConverter.generateItems("わわあか") // 0012
        )
    }

    @Test
    fun fourDigitValidDateAndTimeOrdersDateBeforeTime() {
        val items = KanaReadingDateTimeConverter.generateItems("あわあか") // 1012
        assertEquals(
            listOf(
                KanaDateTimeItem("10/12", KanaDateTimeKind.DATE),
                KanaDateTimeItem("10月12日", KanaDateTimeKind.DATE),
                KanaDateTimeItem("10:12", KanaDateTimeKind.TIME),
                KanaDateTimeItem("10時12分", KanaDateTimeKind.TIME)
            ),
            items
        )
    }

    @Test
    fun exactHourTimeIncludesShortHourFormat() {
        assertEquals(
            listOf(
                KanaDateTimeItem("10:00", KanaDateTimeKind.TIME),
                KanaDateTimeItem("10時00分", KanaDateTimeKind.TIME),
                KanaDateTimeItem("10時", KanaDateTimeKind.TIME)
            ),
            KanaReadingDateTimeConverter.generateItems("あわわわ") // 1000
        )

        assertEquals(
            listOf(
                KanaDateTimeItem("9:00", KanaDateTimeKind.TIME),
                KanaDateTimeItem("9時00分", KanaDateTimeKind.TIME),
                KanaDateTimeItem("9時", KanaDateTimeKind.TIME)
            ),
            KanaReadingDateTimeConverter.generateItems("らわわ") // 900
        )
    }

    @Test
    fun threeDigitAmbiguousDateTriesBothSplitsBeforeTime() {
        val items = KanaReadingDateTimeConverter.generateItems("あかあ") // 121
        assertEquals(
            listOf(
                KanaDateTimeItem("1/21", KanaDateTimeKind.DATE),
                KanaDateTimeItem("1月21日", KanaDateTimeKind.DATE),
                KanaDateTimeItem("12/1", KanaDateTimeKind.DATE),
                KanaDateTimeItem("12月1日", KanaDateTimeKind.DATE),
                KanaDateTimeItem("1:21", KanaDateTimeKind.TIME),
                KanaDateTimeItem("1時21分", KanaDateTimeKind.TIME)
            ),
            items
        )
    }

    @Test
    fun februaryAllows29WithoutLeapYearCheckAndRejects30() {
        val feb29 = KanaReadingDateTimeConverter.generateItems("かから") // 229
        assertEquals(
            listOf(
                KanaDateTimeItem("2/29", KanaDateTimeKind.DATE),
                KanaDateTimeItem("2月29日", KanaDateTimeKind.DATE),
                KanaDateTimeItem("2:29", KanaDateTimeKind.TIME),
                KanaDateTimeItem("2時29分", KanaDateTimeKind.TIME)
            ),
            feb29
        )

        val feb30 = KanaReadingDateTimeConverter.generateItems("かさわ") // 230
        assertEquals(
            listOf(
                KanaDateTimeItem("2:30", KanaDateTimeKind.TIME),
                KanaDateTimeItem("2時30分", KanaDateTimeKind.TIME)
            ),
            feb30
        )

        val feb31 = KanaReadingDateTimeConverter.generateItems("かさお") // 231
        assertEquals(
            listOf(
                KanaDateTimeItem("2:31", KanaDateTimeKind.TIME),
                KanaDateTimeItem("2時31分", KanaDateTimeKind.TIME)
            ),
            feb31
        )

        val jun30 = KanaReadingDateTimeConverter.generateItems("はさわ") // 630
        assertEquals(
            listOf(
                KanaDateTimeItem("6/30", KanaDateTimeKind.DATE),
                KanaDateTimeItem("6月30日", KanaDateTimeKind.DATE),
                KanaDateTimeItem("6:30", KanaDateTimeKind.TIME),
                KanaDateTimeItem("6時30分", KanaDateTimeKind.TIME)
            ),
            jun30
        )

        val jun31 = KanaReadingDateTimeConverter.generateItems("はさあ") // 631
        assertEquals(
            listOf(
                KanaDateTimeItem("6:31", KanaDateTimeKind.TIME),
                KanaDateTimeItem("6時31分", KanaDateTimeKind.TIME)
            ),
            jun31
        )
    }

    @Test
    fun longVowelSmallKanaUnmappedAndTooLongAreExcluded() {
        assertTrue(KanaReadingDateTimeConverter.generateItems("かきゅう").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.generateItems("かー").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.generateItems("あっか").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.generateItems("ぁか").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.generateItems("きゃあ").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.generateItems("12").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.generateItems("あかさたな").isEmpty())
    }

    @Test
    fun voicedAndSemiVoicedKanaAndWaWoNMapCorrectly() {
        // がか -> 22
        assertEquals(
            listOf("2/2", "2月2日"),
            KanaReadingDateTimeConverter.generateItems("がか").map { it.text }
        )
        // ぱあ -> 61
        assertEquals(
            listOf("6/1", "6月1日"),
            KanaReadingDateTimeConverter.generateItems("ぱあ").map { it.text }
        )
        // ざだば -> 346 -> date invalid (3/46, 34/6), time 3:46
        assertEquals(
            listOf("3:46", "3時46分"),
            KanaReadingDateTimeConverter.generateItems("ざだば").map { it.text }
        )
        // んあをわ -> 0100 -> time 01:00, 1時00分, 1時
        assertEquals(
            listOf("01:00", "1時00分", "1時"),
            KanaReadingDateTimeConverter.generateItems("んあをわ").map { it.text }
        )
    }

    @Test
    fun appendDateTimeAfterNormalCandidatesPreservesOrderDeduplicatesAndRespectsToggle() {
        val normal = listOf(
            Candidate("赤", CANDIDATE_TYPE_EXACT_DICTIONARY, 2u, 100, yomi = "あか"),
            Candidate("1/2", CANDIDATE_TYPE_EXACT_DICTIONARY, 2u, 200, yomi = "あか"),
            Candidate("あか", CANDIDATE_TYPE_KANA_LITERAL, 2u, 24000, yomi = "あか")
        )

        val enabledResult = KanaReadingDateTimeConverter.appendDateTimeAfterNormalCandidates(
            normalCandidates = normal,
            reading = "あか",
            enabled = true,
            isEnglishMode = false
        )
        // Existing normal candidates remain first in exact order; duplicate "1/2" is removed; "1月2日" is appended at tail
        assertEquals(listOf("赤", "1/2", "あか", "1月2日"), enabledResult.map { it.string })
        assertEquals(CANDIDATE_TYPE_DATE, enabledResult.last().type)

        val disabledResult = KanaReadingDateTimeConverter.appendDateTimeAfterNormalCandidates(
            normalCandidates = normal,
            reading = "あか",
            enabled = false,
            isEnglishMode = false
        )
        assertEquals(listOf("赤", "1/2", "あか"), disabledResult.map { it.string })

        val englishResult = KanaReadingDateTimeConverter.appendDateTimeAfterNormalCandidates(
            normalCandidates = normal,
            reading = "あか",
            enabled = true,
            isEnglishMode = true
        )
        assertEquals(listOf("赤", "1/2", "あか"), englishResult.map { it.string })

        // Verify DATE precedes TIME when built as Candidates
        val built = KanaReadingDateTimeConverter.buildCandidates("あわあか")
        assertEquals(
            listOf(CANDIDATE_TYPE_DATE, CANDIDATE_TYPE_DATE, CANDIDATE_TYPE_TIME, CANDIDATE_TYPE_TIME),
            built.map { it.type }
        )
    }
}
