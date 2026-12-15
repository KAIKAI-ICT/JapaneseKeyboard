package com.kazumaproject.markdownhelperkeyboard.converter.engine

import com.kazumaproject.core.domain.extensions.hiraganaToHalfWidthKatakana
import com.kazumaproject.core.domain.extensions.hiraganaToKatakana
import com.kazumaproject.core.domain.extensions.toZenkakuAlphabet
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_CONVERSION
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_EMOJI
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_EMOTICON
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_EXACT_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_FULL_WIDTH
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_HALF_WIDTH_KATAKANA
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_KANA_LITERAL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_KATAKANA
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_LEARNED_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_PREDICTION
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_PROVERB
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_READING_CORRECTION
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_SINGLE_KANJI
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_SYMBOL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_USER_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_USER_TEMPLATE
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CandidateConversionSegment
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.NumeralCounterOrthography
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.buildRomajiCandidates
import com.kazumaproject.markdownhelperkeyboard.data.SumireRepository
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireSettings
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.datetime.KanaReadingDateTimeConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Unified offline conversion engine powering both IMEService and the in-app Live Sandbox.
 * Combines User Templates, Learned Words, User Dictionary, Mozc LOUDS system dictionary
 * (with DP segment conversion + predictive completion), NumeralCounterOrthography,
 * Date/Time/Era, Formula ([文字]/[TeX]), Calculator, Emoji/Emoticon/Symbol/Kotowaza,
 * and Candidate Order Overrides.
 */
class JapaneseConversionEngine(
    private val dictStore: SumireDictionaryStore,
    private val repository: SumireRepository
) {
    suspend fun convert(
        input: String,
        settings: SumireSettings = SumireSettings(),
        isEnglishMode: Boolean = false
    ): List<Candidate> = withContext(Dispatchers.Default) {
        if (input.isEmpty()) return@withContext emptyList()

        val len = input.length
        val candidates = ArrayList<Candidate>(32)

        // 1. User Templates / Snippets (exact trigger match)
        val templates = repository.findTemplatesExact(input)
        templates.forEachIndexed { idx, tpl ->
            candidates += Candidate(
                string = tpl.content,
                commitText = tpl.content,
                type = CANDIDATE_TYPE_USER_TEMPLATE,
                length = len.toUByte(),
                score = 100 + idx,
                yomi = input,
                fullLength = len
            )
        }

        // 2. Learned Words (user history boost)
        if (settings.enableLearning) {
            val learned = repository.findLearnedWords(input)
            learned.forEachIndexed { idx, item ->
                val exact = item.reading == input
                candidates += Candidate(
                    string = item.surface,
                    type = CANDIDATE_TYPE_LEARNED_DICTIONARY,
                    length = item.reading.length.coerceAtMost(255).toUByte(),
                    score = (if (exact) 500 else 2500) - (item.usageCount * 50).coerceAtMost(400) + idx,
                    yomi = item.reading,
                    isManualLearnedScore = exact,
                    fullLength = item.reading.length
                )
            }
        }

        // 3. User Dictionary (forward prefix match)
        val userWords = repository.findUserWordsByPrefix(input)
        userWords.forEachIndexed { idx, uw ->
            val exact = uw.reading == input
            candidates += Candidate(
                string = uw.word,
                type = CANDIDATE_TYPE_USER_DICTIONARY,
                length = uw.reading.length.coerceAtMost(255).toUByte(),
                score = (if (exact) 900 else 3200) + idx,
                yomi = uw.reading,
                fullLength = uw.reading.length
            )
        }

        // 4. Date / Era / Time candidates
        if (settings.showDateEraCandidates) {
            candidates += DateCandidateGenerator.generate(input)
        }

        // 5. Calculation & Formula ([文字] / [TeX]) candidates
        if (settings.showCalculationCandidates) {
            candidates += FormulaEngine.buildCalculationCandidates(input, len)
        }
        if (settings.showFormulaCandidates) {
            candidates += FormulaEngine.buildFormulaCandidates(input, len)
        }

        if (!isEnglishMode) {
            // 6. Bundled Mozc System Dictionary (exact + DP segmentation + predictive)
            val sys = dictStore.systemDict
            if (sys != null) {
                val exactHits = sys.exactSearch(input, limit = 16)
                exactHits.forEach { hit ->
                    candidates += Candidate(
                        string = hit.surface,
                        type = CANDIDATE_TYPE_EXACT_DICTIONARY,
                        length = len.toUByte(),
                        score = hit.cost + 3000,
                        yomi = input,
                        standaloneUnigramMatched = true,
                        fullLength = len
                    )
                }

                // Multi-bunsetsu DP segmentation when input length >= 2
                if (len >= 2) {
                    val segmented = buildSegmentedCandidates(sys, input)
                    candidates += segmented
                }

                // Predictive completions for shorter prefixes
                if (len in 1..12) {
                    val predHits = sys.predictiveSearch(input, maxTerms = 10, limitPerTerm = 3)
                    predHits.forEach { hit ->
                        candidates += Candidate(
                            string = hit.surface,
                            type = CANDIDATE_TYPE_PREDICTION,
                            length = hit.yomi.length.coerceAtMost(255).toUByte(),
                            score = hit.cost + 8000 + (hit.yomi.length - len) * 600,
                            yomi = hit.yomi,
                            fullLength = hit.yomi.length
                        )
                    }
                }
            } else {
                // Fast fallback common Japanese lexicon while system dictionary loads in background
                FAST_FALLBACK_LEXICON[input]?.forEachIndexed { idx, word ->
                    candidates += Candidate(
                        string = word,
                        type = CANDIDATE_TYPE_EXACT_DICTIONARY,
                        length = len.toUByte(),
                        score = 3500 + idx * 120,
                        yomi = input,
                        standaloneUnigramMatched = true,
                        fullLength = len
                    )
                }
            }

            // 7. Reading Correction, Proverbs, Single Kanji
            dictStore.readingCorrectionDict?.exactSearch(input, 4)?.forEach { hit ->
                candidates += Candidate(
                    string = hit.surface,
                    type = CANDIDATE_TYPE_READING_CORRECTION,
                    length = len.toUByte(),
                    score = hit.cost + 4500,
                    yomi = input,
                    fullLength = len
                )
            }
            dictStore.kotowazaDict?.exactSearch(input, 4)?.forEach { hit ->
                candidates += Candidate(
                    string = hit.surface,
                    type = CANDIDATE_TYPE_PROVERB,
                    length = len.toUByte(),
                    score = hit.cost + 5000,
                    yomi = input,
                    fullLength = len
                )
            }
            if (len == 1) {
                dictStore.singleKanjiDict?.exactSearch(input, 12)?.forEachIndexed { idx, hit ->
                    candidates += Candidate(
                        string = hit.surface,
                        type = CANDIDATE_TYPE_SINGLE_KANJI,
                        length = 1u,
                        score = 11000 + idx * 50,
                        yomi = input,
                        fullLength = 1
                    )
                }
            }

            // 8. Emoji, Emoticon, Symbol candidates
            if (settings.enableEmojiAndKaomoji) {
                dictStore.emojiDict?.exactSearch(input, 6)?.forEachIndexed { idx, hit ->
                    candidates += Candidate(
                        string = hit.surface,
                        type = CANDIDATE_TYPE_EMOJI,
                        length = len.toUByte(),
                        score = 12000 + idx * 40,
                        yomi = input,
                        fullLength = len
                    )
                }
                dictStore.emoticonDict?.exactSearch(input, 4)?.forEachIndexed { idx, hit ->
                    candidates += Candidate(
                        string = hit.surface,
                        type = CANDIDATE_TYPE_EMOTICON,
                        length = len.toUByte(),
                        score = 13000 + idx * 40,
                        yomi = input,
                        fullLength = len
                    )
                }
            }
            dictStore.symbolDict?.exactSearch(input, 6)?.forEachIndexed { idx, hit ->
                candidates += Candidate(
                    string = hit.surface,
                    type = CANDIDATE_TYPE_SYMBOL,
                    length = len.toUByte(),
                    score = 14000 + idx * 40,
                    yomi = input,
                    fullLength = len
                )
            }

            // 9. Literal Hiragana, Katakana, Half-width Katakana, Full-width
            candidates += Candidate(
                string = input,
                type = CANDIDATE_TYPE_KANA_LITERAL,
                length = len.toUByte(),
                score = 24000,
                yomi = input,
                fullLength = len
            )
            val kata = input.hiraganaToKatakana()
            if (kata != input) {
                candidates += Candidate(
                    string = kata,
                    type = CANDIDATE_TYPE_KATAKANA,
                    length = len.toUByte(),
                    score = 24500,
                    yomi = input,
                    fullLength = len
                )
                val halfKata = input.hiraganaToHalfWidthKatakana()
                candidates += Candidate(
                    string = halfKata,
                    type = CANDIDATE_TYPE_HALF_WIDTH_KATAKANA,
                    length = len.toUByte(),
                    score = 28000,
                    yomi = input,
                    fullLength = len
                )
            }
            val fullWidth = input.toZenkakuAlphabet()
            if (fullWidth != input) {
                candidates += Candidate(
                    string = fullWidth,
                    type = CANDIDATE_TYPE_FULL_WIDTH,
                    length = len.toUByte(),
                    score = 29500,
                    yomi = input,
                    fullLength = len
                )
            }
        } else {
            // English QWERTY mode: Romaji / Width / Capitalization variants + Emoji lookup
            if (settings.enableEmojiAndKaomoji) {
                dictStore.emojiDict?.exactSearch(input.lowercase(), 5)?.forEachIndexed { idx, hit ->
                    candidates += Candidate(
                        string = hit.surface,
                        type = CANDIDATE_TYPE_EMOJI,
                        length = len.toUByte(),
                        score = 12000 + idx * 40,
                        yomi = input,
                        fullLength = len
                    )
                }
            }
            candidates += buildRomajiCandidates(len, input)
        }

        // Normalize numeral+counter candidates using preserved Sumire NumeralCounterOrthography
        val normalized = NumeralCounterOrthography.normalize(
            input = input,
            candidates = candidates
        )

        // Deduplicate by commitText + display label (so [文字] and [TeX] remain distinct if identical)
        val seen = HashSet<String>(normalized.size)
        val deduped = ArrayList<Candidate>(normalized.size)
        for (c in normalized.sortedBy { it.score }) {
            val key = if (c.presentation != null) "${c.presentation.label}:${c.string}" else c.string
            if (seen.add(key)) {
                deduped.add(c)
            }
        }

        // Apply user-configured Candidate Order Overrides at top
        val overrides = repository.findCandidateOrderOverrides(input)
        val baseCandidates = if (overrides.isNotEmpty()) {
            val pinned = deduped.filter { it.string in overrides }
                .sortedBy { overrides[it.string] ?: Int.MAX_VALUE }
            val missingPinned = overrides.entries.sortedBy { it.value }
                .map { it.key }
                .filter { s -> pinned.none { it.string == s } }
                .map { s ->
                    Candidate(
                        string = s,
                        type = CANDIDATE_TYPE_USER_DICTIONARY,
                        length = len.toUByte(),
                        score = 1,
                        yomi = input,
                        fullLength = len
                    )
                }
            val rest = deduped.filter { it.string !in overrides }
            (pinned + missingPinned + rest).take(48)
        } else {
            deduped.take(48)
        }

        KanaReadingDateTimeConverter.appendDateTimeAfterNormalCandidates(
            normalCandidates = baseCandidates,
            reading = input,
            enabled = settings.showKanaDateTimeCandidates,
            isEnglishMode = isEnglishMode
        )
    }

    /**
     * Lightweight Viterbi-style multi-bunsetsu DP over commonPrefixSearch hits from the Mozc LOUDS trie.
     */
    private fun buildSegmentedCandidates(sys: LoudsTripleDictionary, input: String): List<Candidate> {
        val n = input.length
        data class PathNode(
            val surface: String,
            val cost: Int,
            val segments: List<CandidateConversionSegment>
        )

        val beam = Array<List<PathNode>>(n + 1) { emptyList() }
        beam[0] = listOf(PathNode("", 0, emptyList()))

        for (i in 0 until n) {
            val states = beam[i]
            if (states.isEmpty()) continue
            val prefixHits = sys.commonPrefixSearch(input, startIndex = i, limitPerLength = 4)
            // Always allow 1-char kana fallback edge so DP never stalls
            val edges = ArrayList<Pair<Int, DictHit>>()
            for ((endIdx, hits) in prefixHits) {
                for (h in hits.take(3)) {
                    edges.add(endIdx to h)
                }
            }
            val singleChar = input.substring(i, i + 1)
            edges.add((i + 1) to DictHit(singleChar, singleChar, 9500))

            val bestAtStart = states.first()
            for ((endIdx, hit) in edges) {
                val newCost = bestAtStart.cost + hit.cost + 400
                val newSeg = CandidateConversionSegment(i, endIdx, hit.surface)
                val nextNode = PathNode(
                    surface = bestAtStart.surface + hit.surface,
                    cost = newCost,
                    segments = bestAtStart.segments + newSeg
                )
                val existing = beam[endIdx]
                if (existing.size < 4 || newCost < existing.last().cost) {
                    beam[endIdx] = (existing + nextNode)
                        .distinctBy { it.surface }
                        .sortedBy { it.cost }
                        .take(4)
                }
            }
        }

        return beam[n].mapIndexed { idx, node ->
            Candidate(
                string = node.surface,
                type = CANDIDATE_TYPE_CONVERSION,
                length = n.toUByte(),
                score = node.cost + 3500 + idx * 100,
                yomi = input,
                conversionSegments = node.segments,
                fullLength = n
            )
        }
    }

    companion object {
        private val FAST_FALLBACK_LEXICON: Map<String, List<String>> = mapOf(
            "あ" to listOf("亜", "あ", "ア"),
            "あい" to listOf("愛", "相", "合い", "会い"),
            "ありがとう" to listOf("ありがとう", "有難う", "ありがとうございます"),
            "おはよう" to listOf("おはよう", "お早う", "おはようございます"),
            "こんにちは" to listOf("こんにちは", "今日は"),
            "こんばんは" to listOf("こんばんは", "今晩は"),
            "すみれ" to listOf("菫", "すみれ", "スミレ", "Sumire"),
            "にほんご" to listOf("日本語"),
            "にゅうりょく" to listOf("入力"),
            "へんかん" to listOf("変換", "返還"),
            "きーぼーど" to listOf("キーボード"),
            "ぷらいばしー" to listOf("プライバシー"),
            "じしょ" to listOf("辞書", "自書"),
            "くりっぷぼーど" to listOf("クリップボード"),
            "せってい" to listOf("設定"),
            "わたし" to listOf("私", "わたし"),
            "あなた" to listOf("あなた", "貴方"),
            "おねがいします" to listOf("お願いします", "お願い致します"),
            "よろしく" to listOf("よろしく", "宜しく", "よろしくお願いします"),
            "りょうかい" to listOf("了解", "諒解"),
            "かくにん" to listOf("確認"),
            "へんしゅう" to listOf("編集"),
            "ほぞん" to listOf("保存"),
            "さくじょ" to listOf("削除"),
            "てすと" to listOf("テスト"),
            "めも" to listOf("メモ", "memo"),
            "まーくだうん" to listOf("Markdown", "マークダウン"),
            "すうしき" to listOf("数式")
        )
    }
}
