package com.kazumaproject.markdownhelperkeyboard.custom_extensions.datetime

import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_DATE
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_EXACT_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_KANA_LITERAL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_TIME
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KanaReadingDateTimeConverterTest {

    @Test
    fun singleCharacterReadingProducesMonthDayHourAndMinute() {
        assertEquals(
            listOf(
                KanaDateTimeItem("1月", KanaDateTimeKind.DATE),
                KanaDateTimeItem("1日", KanaDateTimeKind.DATE),
                KanaDateTimeItem("1時", KanaDateTimeKind.TIME),
                KanaDateTimeItem("1分", KanaDateTimeKind.TIME)
            ),
            KanaReadingDateTimeConverter.generateItems("あ")
        )
        assertEquals(
            listOf(
                KanaDateTimeItem("5月", KanaDateTimeKind.DATE),
                KanaDateTimeItem("5日", KanaDateTimeKind.DATE),
                KanaDateTimeItem("5時", KanaDateTimeKind.TIME),
                KanaDateTimeItem("5分", KanaDateTimeKind.TIME)
            ),
            KanaReadingDateTimeConverter.generateItems("な")
        )
        assertEquals(
            listOf(
                KanaDateTimeItem("9月", KanaDateTimeKind.DATE),
                KanaDateTimeItem("9日", KanaDateTimeKind.DATE),
                KanaDateTimeItem("9時", KanaDateTimeKind.TIME),
                KanaDateTimeItem("9分", KanaDateTimeKind.TIME)
            ),
            KanaReadingDateTimeConverter.generateItems("ら")
        )
        assertEquals(
            listOf(
                KanaDateTimeItem("0時", KanaDateTimeKind.TIME),
                KanaDateTimeItem("0分", KanaDateTimeKind.TIME)
            ),
            KanaReadingDateTimeConverter.generateItems("わ")
        )
        assertEquals(
            listOf("2月", "2日", "2時", "2分"),
            KanaReadingDateTimeConverter.generateItems("が").map { it.text }
        )
        assertEquals(
            listOf("6月", "6日", "6時", "6分"),
            KanaReadingDateTimeConverter.generateItems("ぱ").map { it.text }
        )
        assertEquals(
            listOf(CANDIDATE_TYPE_DATE, CANDIDATE_TYPE_DATE, CANDIDATE_TYPE_TIME, CANDIDATE_TYPE_TIME),
            KanaReadingDateTimeConverter.buildCandidates("な").map { it.type }
        )
        assertTrue(KanaReadingDateTimeConverter.generateItems("ぁ").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.generateItems("ー").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.generateItems("5").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.generateItems("").isEmpty())
    }

    @Test
    fun twoDigitReadingProducesDateAndTwoDigitHourMinute() {
        val items = KanaReadingDateTimeConverter.generateItems("あか") // 12
        assertEquals(
            listOf(
                KanaDateTimeItem("1/2", KanaDateTimeKind.DATE),
                KanaDateTimeItem("1月2日", KanaDateTimeKind.DATE),
                KanaDateTimeItem("12月", KanaDateTimeKind.DATE),
                KanaDateTimeItem("12日", KanaDateTimeKind.DATE),
                KanaDateTimeItem("12時", KanaDateTimeKind.TIME),
                KanaDateTimeItem("12分", KanaDateTimeKind.TIME)
            ),
            items
        )
    }

    @Test
    fun twoDigitWholeMonthDayHourAndMinuteCoverAllBoundaries() {
        // かさ -> 23 -> 2/3, 2月3日, 23日, 23時, 23分
        assertEquals(
            listOf("2/3", "2月3日", "23日", "23時", "23分"),
            KanaReadingDateTimeConverter.generateItems("かさ").map { it.text }
        )
        // かた -> 24 -> 2/4, 2月4日, 24日, 24分 (no 24時)
        assertEquals(
            listOf("2/4", "2月4日", "24日", "24分"),
            KanaReadingDateTimeConverter.generateItems("かた").map { it.text }
        )
        // さわ -> 30 -> 30日, 30分
        assertEquals(
            listOf("30日", "30分"),
            KanaReadingDateTimeConverter.generateItems("さわ").map { it.text }
        )
        // ああ -> 11 -> 1/1, 1月1日, 11月, 11日, 11時, 11分
        assertEquals(
            listOf("1/1", "1月1日", "11月", "11日", "11時", "11分"),
            KanaReadingDateTimeConverter.generateItems("ああ").map { it.text }
        )
        // あわ -> 10 -> 10月, 10日, 10時, 10分
        assertEquals(
            listOf("10月", "10日", "10時", "10分"),
            KanaReadingDateTimeConverter.generateItems("あわ").map { it.text }
        )
        // かわ -> 20 -> 20日, 20時, 20分
        assertEquals(
            listOf("20日", "20時", "20分"),
            KanaReadingDateTimeConverter.generateItems("かわ").map { it.text }
        )
        // さあ -> 31 -> 3/1, 3月1日, 31日, 31分
        assertEquals(
            listOf("3/1", "3月1日", "31日", "31分"),
            KanaReadingDateTimeConverter.generateItems("さあ").map { it.text }
        )
        // たあ -> 41 -> 4/1, 4月1日, 41分 (no 41月/41日/41時)
        assertEquals(
            listOf("4/1", "4月1日", "41分"),
            KanaReadingDateTimeConverter.generateItems("たあ").map { it.text }
        )
        // なら -> 59 -> 5/9, 5月9日, 59分
        assertEquals(
            listOf("5/9", "5月9日", "59分"),
            KanaReadingDateTimeConverter.generateItems("なら").map { it.text }
        )
        // らら -> 99 -> 9/9, 9月9日 (no 99日/99時/99分)
        assertEquals(
            listOf("9/9", "9月9日"),
            KanaReadingDateTimeConverter.generateItems("らら").map { it.text }
        )
        // はわ -> 60, らわ -> 90 -> invalid
        assertTrue(KanaReadingDateTimeConverter.generateItems("はわ").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.generateItems("らわ").isEmpty())
    }

    @Test
    fun leadingZeroTwoDigitsIsRejectedForBothDateAndTime() {
        assertTrue(KanaReadingDateTimeConverter.generateItems("わか").isEmpty()) // 02
        assertTrue(KanaReadingDateTimeConverter.generateItems("わな").isEmpty()) // 05
        assertTrue(KanaReadingDateTimeConverter.generateItems("わわ").isEmpty()) // 00
        assertTrue(KanaReadingDateTimeConverter.buildNumericCandidates("02").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.buildNumericCandidates("05").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.buildNumericCandidates("00").isEmpty())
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
    fun exactHourAndHalfHourTimesIncludeShortFormats() {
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

        assertEquals(
            listOf(
                KanaDateTimeItem("9/30", KanaDateTimeKind.DATE),
                KanaDateTimeItem("9月30日", KanaDateTimeKind.DATE),
                KanaDateTimeItem("9:30", KanaDateTimeKind.TIME),
                KanaDateTimeItem("9時30分", KanaDateTimeKind.TIME),
                KanaDateTimeItem("9時半", KanaDateTimeKind.TIME)
            ),
            KanaReadingDateTimeConverter.generateItems("らさわ") // 930
        )

        assertEquals(
            listOf(
                KanaDateTimeItem("14:30", KanaDateTimeKind.TIME),
                KanaDateTimeItem("14時30分", KanaDateTimeKind.TIME),
                KanaDateTimeItem("14時半", KanaDateTimeKind.TIME)
            ),
            KanaReadingDateTimeConverter.generateItems("あたさわ") // 1430
        )

        assertEquals(
            listOf("0:30", "0時30分", "0時半"),
            KanaReadingDateTimeConverter.generateItems("わさわ").map { it.text } // 030
        )
        assertEquals(
            listOf("00:30", "0時30分", "0時半"),
            KanaReadingDateTimeConverter.generateItems("わわさわ").map { it.text } // 0030
        )
        assertEquals(
            listOf("23:30", "23時30分", "23時半"),
            KanaReadingDateTimeConverter.buildNumericCandidates("2330").map { it.string }
        )
        assertTrue(KanaReadingDateTimeConverter.buildNumericCandidates("2430").isEmpty())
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
                KanaDateTimeItem("2時30分", KanaDateTimeKind.TIME),
                KanaDateTimeItem("2時半", KanaDateTimeKind.TIME)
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
                KanaDateTimeItem("6時30分", KanaDateTimeKind.TIME),
                KanaDateTimeItem("6時半", KanaDateTimeKind.TIME)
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
            listOf("2/2", "2月2日", "22日", "22時", "22分"),
            KanaReadingDateTimeConverter.generateItems("がか").map { it.text }
        )
        // ぱあ -> 61 -> 6/1, 6月1日 (no 61日/時/分)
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
        assertEquals(
            listOf("赤", "1/2", "あか", "1月2日", "12月", "12日", "12時", "12分"),
            enabledResult.map { it.string }
        )
        assertEquals(CANDIDATE_TYPE_TIME, enabledResult.last().type)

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

        val built = KanaReadingDateTimeConverter.buildCandidates("あわあか")
        assertEquals(
            listOf(CANDIDATE_TYPE_DATE, CANDIDATE_TYPE_DATE, CANDIDATE_TYPE_TIME, CANDIDATE_TYPE_TIME),
            built.map { it.type }
        )
    }

    @Test
    fun mergeDateTimePromotesNonWordKanaReadingsAboveViterbiSplits() {
        val viterbiSplits = listOf(
            Candidate("な赤", CANDIDATE_TYPE_EXACT_DICTIONARY, 3u, 10899, yomi = "なあか"),
            Candidate("なアカ", CANDIDATE_TYPE_EXACT_DICTIONARY, 3u, 12095, yomi = "なあか"),
            Candidate("なあか", CANDIDATE_TYPE_KANA_LITERAL, 3u, 24000, yomi = "なあか")
        )

        val merged = KanaReadingDateTimeConverter.mergeDateTimeCandidates(
            normalCandidates = viterbiSplits,
            reading = "なあか",
            enabled = true,
            isEnglishMode = false,
            hasExactLexicalHit = false
        )

        assertEquals(
            listOf("なあか", "5/12", "5月12日", "5:12", "5時12分", "な赤", "なアカ"),
            merged.map { it.string }
        )
    }

    @Test
    fun mergeDateTimeKeepsTailOrderWhenExactLexicalHitExists() {
        val normal = listOf(
            Candidate("赤", CANDIDATE_TYPE_EXACT_DICTIONARY, 2u, 8018, yomi = "あか"),
            Candidate("アカ", CANDIDATE_TYPE_EXACT_DICTIONARY, 2u, 9134, yomi = "あか"),
            Candidate("あか", CANDIDATE_TYPE_KANA_LITERAL, 2u, 24000, yomi = "あか")
        )

        val merged = KanaReadingDateTimeConverter.mergeDateTimeCandidates(
            normalCandidates = normal,
            reading = "あか",
            enabled = true,
            isEnglishMode = false,
            hasExactLexicalHit = true
        )

        assertEquals(
            listOf("赤", "アカ", "あか", "1/2", "1月2日", "12月", "12日", "12時", "12分"),
            merged.map { it.string }
        )
    }

    @Test
    fun numericDigits1To4And6To8WorkWhile5And9PlusAreExcluded() {
        // Kana-only strictness remains intact
        assertTrue(KanaReadingDateTimeConverter.generateItems("1012").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.generateItems("20260512").isEmpty())

        // 1-digit & 2-digit direct numbers
        assertEquals(
            listOf("5月", "5日", "5時", "5分"),
            KanaReadingDateTimeConverter.buildNumericCandidates("5").map { it.string }
        )
        assertEquals(
            listOf("0時", "0分"),
            KanaReadingDateTimeConverter.buildNumericCandidates("0").map { it.string }
        )
        assertEquals(
            listOf("30日", "30分"),
            KanaReadingDateTimeConverter.buildNumericCandidates("30").map { it.string }
        )
        assertEquals(
            listOf("1/2", "1月2日", "12月", "12日", "12時", "12分"),
            KanaReadingDateTimeConverter.buildNumericCandidates("12").map { it.string }
        )
        assertEquals(
            listOf("5/9", "5月9日", "59分"),
            KanaReadingDateTimeConverter.buildNumericCandidates("59").map { it.string }
        )
        assertTrue(KanaReadingDateTimeConverter.buildNumericCandidates("60").isEmpty())

        // 3-digit & 4-digit direct numbers
        assertEquals(
            listOf("09:30", "9時30分", "9時半"),
            KanaReadingDateTimeConverter.buildNumericCandidates("0930").map { it.string }
        )
        assertEquals(
            listOf("5/12", "5月12日", "5:12", "5時12分"),
            KanaReadingDateTimeConverter.buildNumericCandidates("512").map { it.string }
        )

        // 5-digit and 9-digit excluded
        assertTrue(KanaReadingDateTimeConverter.buildNumericCandidates("12345").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.buildNumericCandidates("202605121").isEmpty())

        // Full-width digits normalized seamlessly while preserving literal in merge
        assertEquals(
            listOf("5月", "5日", "5時", "5分"),
            KanaReadingDateTimeConverter.buildNumericCandidates("５").map { it.string }
        )
        assertEquals(
            listOf("30日", "30分"),
            KanaReadingDateTimeConverter.buildNumericCandidates("３０").map { it.string }
        )
        assertEquals(
            listOf("9/30", "9月30日", "9:30", "9時30分", "9時半"),
            KanaReadingDateTimeConverter.buildNumericCandidates("９３０").map { it.string }
        )

        val fullWidthBase = listOf(Candidate("３０", CANDIDATE_TYPE_KANA_LITERAL, 2u, 24000, yomi = "３０"))
        val fullWidthMerged = KanaReadingDateTimeConverter.mergeDateTimeCandidates(
            normalCandidates = fullWidthBase,
            reading = "３０",
            enabled = true,
            isEnglishMode = false,
            hasExactLexicalHit = false
        )
        assertEquals(listOf("３０", "30日", "30分"), fullWidthMerged.map { it.string })

        // Toggle / English mode gating
        val numericBase = listOf(Candidate("1012", CANDIDATE_TYPE_KANA_LITERAL, 4u, 24000, yomi = "1012"))
        val merged = KanaReadingDateTimeConverter.mergeDateTimeCandidates(
            normalCandidates = numericBase,
            reading = "1012",
            enabled = true,
            isEnglishMode = false,
            hasExactLexicalHit = false
        )
        assertEquals(listOf("1012", "10/12", "10月12日", "10:12", "10時12分"), merged.map { it.string })
        assertEquals(
            listOf("1012"),
            KanaReadingDateTimeConverter.mergeDateTimeCandidates(
                normalCandidates = numericBase,
                reading = "1012",
                enabled = false,
                isEnglishMode = false,
                hasExactLexicalHit = false
            ).map { it.string }
        )
        assertEquals(
            listOf("1012"),
            KanaReadingDateTimeConverter.mergeDateTimeCandidates(
                normalCandidates = numericBase,
                reading = "1012",
                enabled = true,
                isEnglishMode = true,
                hasExactLexicalHit = false
            ).map { it.string }
        )
    }

    @Test
    fun sixToEightDigitFullDatesValidateLeapYearsAndReiwa() {
        // 8-digit Reiwa date
        assertEquals(
            listOf("2026/05/12", "2026-05-12", "2026年5月12日", "令和8年5月12日"),
            KanaReadingDateTimeConverter.buildNumericCandidates("20260512").map { it.string }
        )
        // Full-width 8-digit date
        assertEquals(
            listOf("2026/05/12", "2026-05-12", "2026年5月12日", "令和8年5月12日"),
            KanaReadingDateTimeConverter.buildNumericCandidates("２０２６０５１２").map { it.string }
        )
        // 6-digit YYMMDD (20YY)
        assertEquals(
            listOf("2026/05/12", "2026-05-12", "2026年5月12日", "令和8年5月12日"),
            KanaReadingDateTimeConverter.buildNumericCandidates("260512").map { it.string }
        )
        // 7-digit YYYYMD
        assertEquals(
            listOf("2026/05/12", "2026-05-12", "2026年5月12日", "令和8年5月12日"),
            KanaReadingDateTimeConverter.buildNumericCandidates("2026512").map { it.string }
        )
        // 7-digit ambiguous YYYY112 -> 1/12 and 11/2
        assertEquals(
            listOf(
                "2026/01/12", "2026-01-12", "2026年1月12日", "令和8年1月12日",
                "2026/11/02", "2026-11-02", "2026年11月2日", "令和8年11月2日"
            ),
            KanaReadingDateTimeConverter.buildNumericCandidates("2026112").map { it.string }
        )

        // Leap year validation
        assertEquals(
            listOf("2024/02/29", "2024-02-29", "2024年2月29日", "令和6年2月29日"),
            KanaReadingDateTimeConverter.buildNumericCandidates("20240229").map { it.string }
        )
        assertEquals(
            listOf("2024/02/29", "2024-02-29", "2024年2月29日", "令和6年2月29日"),
            KanaReadingDateTimeConverter.buildNumericCandidates("240229").map { it.string }
        )
        assertTrue(KanaReadingDateTimeConverter.buildNumericCandidates("20250229").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.buildNumericCandidates("250229").isEmpty())

        // Reiwa boundary: 2019-04-30 has no Reiwa label; 2019-05-01 is 令和1年5月1日
        assertEquals(
            listOf("2019/04/30", "2019-04-30", "2019年4月30日"),
            KanaReadingDateTimeConverter.buildNumericCandidates("20190430").map { it.string }
        )
        assertEquals(
            listOf("2019/05/01", "2019-05-01", "2019年5月1日", "令和1年5月1日"),
            KanaReadingDateTimeConverter.buildNumericCandidates("20190501").map { it.string }
        )

        // Year bounds: 1900..2199
        assertTrue(KanaReadingDateTimeConverter.buildNumericCandidates("18991231").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.buildNumericCandidates("22000101").isEmpty())
        assertTrue(KanaReadingDateTimeConverter.buildNumericCandidates("1899512").isEmpty())
        assertFalse(KanaReadingDateTimeConverter.buildNumericCandidates("20260512").any { it.type == CANDIDATE_TYPE_TIME })
        assertTrue(KanaReadingDateTimeConverter.buildNumericCandidates("20260512").all { it.type == CANDIDATE_TYPE_DATE })
    }

    @Test
    fun pureDigitLiteralStaysFirstEvenWhenMissingFromNormalCandidates() {
        val cappedWithoutLiteral = (1..80).map { i ->
            Candidate("候補$i", CANDIDATE_TYPE_EXACT_DICTIONARY, 1u, i * 100, yomi = "5")
        }
        val merged = KanaReadingDateTimeConverter.mergeDateTimeCandidates(
            normalCandidates = cappedWithoutLiteral,
            reading = "5",
            enabled = true,
            isEnglishMode = false,
            hasExactLexicalHit = true
        )
        assertEquals("5", merged.first().string)
        assertEquals(CANDIDATE_TYPE_KANA_LITERAL, merged.first().type)
        assertEquals(listOf("5", "5月", "5日", "5時", "5分"), merged.take(5).map { it.string })
    }
}
