package com.kazumaproject.markdownhelperkeyboard.converter.engine

import com.kazumaproject.core.domain.extensions.hiraganaToHalfWidthKatakana
import com.kazumaproject.core.domain.extensions.hiraganaToKatakana
import com.kazumaproject.core.domain.extensions.toZenkakuAlphabet
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_CONVERSION
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_EMOJI
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_EMOTICON
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_ENGLISH
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_EXACT_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_FULL_WIDTH
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_HALF_WIDTH_KATAKANA
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_KANA_LITERAL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_KATAKANA
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_LEARNED_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_PARTIAL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_PREDICTION
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_PROVERB
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_READING_CORRECTION
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_SINGLE_KANJI
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_SYMBOL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_USER_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_USER_TEMPLATE
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.NumeralCounterOrthography
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.buildRomajiCandidates
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.KanaTypoCorrector
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.LatticeEdge
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.LiveConversionPolicy
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.NextWordPredictor
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.ViterbiLatticeConverter
import com.kazumaproject.markdownhelperkeyboard.data.SumireRepository
import com.kazumaproject.markdownhelperkeyboard.data.db.UserDictionaryEntity
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireSettings
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.datetime.KanaReadingDateTimeConverter
import com.kazumaproject.markdownhelperkeyboard.kana_typo.KanaTypoUserProtection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Unified offline conversion engine powering both IMEService and the in-app Live Sandbox.
 * Combines User Templates, Learned Words, User Dictionary, Mozc LOUDS system dictionary
 * (with ConnectionMatrix-aware N-best Viterbi beam search + predictive completion),
 * English LOUDS dictionary, NumeralCounterOrthography, Date/Time/Era, Formula ([文字]/[TeX]),
 * Calculator, Emoji/Emoticon/Symbol/Kotowaza, and Candidate Order Overrides.
 */
class JapaneseConversionEngine(
    private val dictStore: SumireDictionaryStore,
    private val repository: SumireRepository
) {
    suspend fun convert(
        input: String,
        settings: SumireSettings = SumireSettings(),
        isEnglishMode: Boolean = false,
        rawRomajiInput: String = ""
    ): List<Candidate> = withContext(Dispatchers.Default) {
        if (input.isEmpty()) return@withContext emptyList()

        val len = input.length
        val candidates = ArrayList<Candidate>(48)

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
            // 6. Bundled Mozc System Dictionary (exact + ConnectionMatrix Viterbi + predictive)
            val sys = dictStore.systemDict
            val posTable = dictStore.posTable
            val conn = dictStore.connectionMatrix
            if (sys != null) {
                val exactHits = sys.exactSearch(input, limit = 16)
                exactHits.forEach { hit ->
                    val lid = posTable?.leftId(hit.posIndex, LatticeEdge.DEFAULT_POS_ID)
                        ?: LatticeEdge.DEFAULT_POS_ID
                    val rid = posTable?.rightId(hit.posIndex, LatticeEdge.DEFAULT_POS_ID)
                        ?: LatticeEdge.DEFAULT_POS_ID
                    val bosCost = if (conn != null && lid in 0 until conn.matrixSize) conn.cost(0, lid) else 0
                    val eosCost = if (conn != null && rid in 0 until conn.matrixSize) conn.cost(rid, 0) else 0
                    candidates += Candidate(
                        string = hit.surface,
                        type = CANDIDATE_TYPE_EXACT_DICTIONARY,
                        length = len.toUByte(),
                        score = hit.cost + bosCost + eosCost + 3000,
                        yomi = input,
                        leftId = lid.toShort(),
                        rightId = rid.toShort(),
                        standaloneUnigramMatched = true,
                        fullLength = len
                    )
                }

                // Multi-bunsetsu ConnectionMatrix-aware Viterbi segmentation when input length >= 2
                if (len >= 2) {
                    candidates += buildSegmentedCandidates(sys, input, userWords)
                }

                // Predictive completions for prefixes
                if (len in 1..14) {
                    val predHits = sys.predictiveSearch(input, maxTerms = 12, limitPerTerm = 3)
                    predHits.forEach { hit ->
                        candidates += Candidate(
                            string = hit.surface,
                            type = CANDIDATE_TYPE_PREDICTION,
                            length = hit.yomi.length.coerceAtMost(255).toUByte(),
                            score = hit.cost + 7800 + (hit.yomi.length - len) * 550,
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

            // 7.5 Near-miss Kana Typo Correction (only adds penalized correction options; protected user entries win)
            if (settings.kanaTypoCorrectionEnabled && len >= 2) {
                val protectedSurfaces = candidates
                    .filter { KanaTypoUserProtection.isProtectedCandidate(it) }
                    .mapTo(HashSet()) { it.string }
                val variants = KanaTypoCorrector.generateVariants(input, maxVariants = 4)
                for (variant in variants) {
                    val vHits = sys?.exactSearch(variant.reading, limit = 3).orEmpty()
                    if (vHits.isNotEmpty()) {
                        vHits.forEachIndexed { idx, hit ->
                            if (hit.surface !in protectedSurfaces) {
                                candidates += Candidate(
                                    string = hit.surface,
                                    type = CANDIDATE_TYPE_READING_CORRECTION,
                                    length = len.toUByte(),
                                    score = hit.cost + variant.penalty + 3200 + idx * 80,
                                    yomi = variant.reading,
                                    fullLength = len
                                )
                            }
                        }
                    } else {
                        FAST_FALLBACK_LEXICON[variant.reading]?.take(2)?.forEachIndexed { idx, word ->
                            if (word !in protectedSurfaces) {
                                candidates += Candidate(
                                    string = word,
                                    type = CANDIDATE_TYPE_READING_CORRECTION,
                                    length = len.toUByte(),
                                    score = variant.penalty + 4200 + idx * 90,
                                    yomi = variant.reading,
                                    fullLength = len
                                )
                            }
                        }
                    }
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
            if (rawRomajiInput.isNotEmpty()) {
                LiveConversionPolicy.buildRomajiLatinVariants(rawRomajiInput).forEachIndexed { idx, variant ->
                    candidates += Candidate(
                        string = variant,
                        type = CANDIDATE_TYPE_ENGLISH,
                        length = len.toUByte(),
                        score = 30500 + idx * 50,
                        yomi = input,
                        fullLength = len
                    )
                }
            }
        } else {
            // English QWERTY mode: Bundled English LOUDS Dictionary + Capitalization variants + Emoji lookup
            val engDict = dictStore.englishDict
            if (engDict != null) {
                val lower = input.lowercase()
                val isTitleCase = input.firstOrNull()?.isUpperCase() == true &&
                    input.drop(1).none { it.isUpperCase() }
                val isAllUpper = input.length >= 2 &&
                    input.any { it.isLetter() } &&
                    input.all { !it.isLetter() || it.isUpperCase() }
                fun adaptCase(word: String): String = when {
                    isAllUpper -> word.uppercase()
                    isTitleCase -> word.replaceFirstChar { it.uppercaseChar() }
                    else -> word
                }
                engDict.exactSearch(lower, limit = 8).forEachIndexed { idx, hit ->
                    candidates += Candidate(
                        string = adaptCase(hit.surface),
                        type = CANDIDATE_TYPE_ENGLISH,
                        length = len.toUByte(),
                        score = hit.cost + 2400 + idx * 80,
                        yomi = input,
                        standaloneUnigramMatched = true,
                        fullLength = len
                    )
                }
                if (len in 1..16) {
                    engDict.predictiveSearch(lower, maxTerms = 14, limitPerTerm = 3)
                        .forEachIndexed { idx, hit ->
                            candidates += Candidate(
                                string = adaptCase(hit.surface),
                                type = CANDIDATE_TYPE_ENGLISH,
                                length = hit.yomi.length.coerceAtMost(255).toUByte(),
                                score = hit.cost + 4800 + (hit.yomi.length - len) * 450 + idx * 40,
                                yomi = hit.yomi,
                                fullLength = hit.yomi.length
                            )
                        }
                }
            }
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

        // Deduplicate by commitText + display label (so [文字], [TeX], and partial clause chips remain distinct)
        val seen = HashSet<String>(normalized.size)
        val deduped = ArrayList<Candidate>(normalized.size)
        for (c in normalized.sortedBy { it.score }) {
            val key = when {
                c.presentation != null -> "${c.presentation.label}:${c.string}"
                c.type == CANDIDATE_TYPE_PARTIAL -> "PARTIAL:${c.effectiveLength}:${c.string}"
                else -> c.string
            }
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
            (pinned + missingPinned + rest).take(80)
        } else {
            deduped.take(80)
        }

        KanaReadingDateTimeConverter.appendDateTimeAfterNormalCandidates(
            normalCandidates = baseCandidates,
            reading = input,
            enabled = settings.showKanaDateTimeCandidates,
            isEnglishMode = isEnglishMode
        )
    }

    suspend fun predictNextWords(
        previousWord: String,
        settings: SumireSettings = SumireSettings()
    ): List<String> = withContext(Dispatchers.Default) {
        if (!settings.nextWordPredictionEnabled || previousWord.isBlank()) {
            return@withContext emptyList()
        }
        val learned = if (settings.enableLearning) {
            repository.findLearnedBigramNextWords(previousWord)
        } else {
            emptyList()
        }
        NextWordPredictor.predict(
            previousWord = previousWord,
            learnedBigrams = learned,
            maxResults = 8
        )
    }

    /**
     * ConnectionMatrix-aware N-best Viterbi beam search over commonPrefixSearch hits from the Mozc LOUDS trie,
     * plus first-clause partial candidates for multi-bunsetsu input.
     */
    private fun buildSegmentedCandidates(
        sys: LoudsTripleDictionary,
        input: String,
        prefixUserWords: List<UserDictionaryEntity>
    ): List<Candidate> {
        val n = input.length
        val posTable = dictStore.posTable
        val conn = dictStore.connectionMatrix
        val readingCorrection = dictStore.readingCorrectionDict

        val paths = ViterbiLatticeConverter.convert(
            reading = input,
            edgesAt = { startIndex ->
                val edges = ArrayList<LatticeEdge>(24)
                val prefixHits = sys.commonPrefixSearch(input, startIndex = startIndex, limitPerLength = 10)
                for ((endIdx, hits) in prefixHits) {
                    for (h in hits) {
                        val lid = posTable?.leftId(h.posIndex, LatticeEdge.DEFAULT_POS_ID)
                            ?: LatticeEdge.DEFAULT_POS_ID
                        val rid = posTable?.rightId(h.posIndex, LatticeEdge.DEFAULT_POS_ID)
                            ?: LatticeEdge.DEFAULT_POS_ID
                        edges.add(
                            LatticeEdge(
                                endIndex = endIdx,
                                surface = h.surface,
                                wordCost = h.cost,
                                leftId = lid,
                                rightId = rid
                            )
                        )
                    }
                }
                if (startIndex == 0 && prefixUserWords.isNotEmpty()) {
                    for (uw in prefixUserWords) {
                        val endIdx = uw.reading.length
                        if (endIdx in 1..n && input.startsWith(uw.reading)) {
                            edges.add(
                                LatticeEdge(
                                    endIndex = endIdx,
                                    surface = uw.word,
                                    wordCost = 1200,
                                    leftId = LatticeEdge.DEFAULT_POS_ID,
                                    rightId = LatticeEdge.DEFAULT_POS_ID
                                )
                            )
                        }
                    }
                }
                readingCorrection?.commonPrefixSearch(input, startIndex = startIndex, limitPerLength = 2)
                    ?.forEach { (endIdx, hits) ->
                        for (h in hits) {
                            edges.add(
                                LatticeEdge(
                                    endIndex = endIdx,
                                    surface = h.surface,
                                    wordCost = h.cost + 800,
                                    leftId = LatticeEdge.DEFAULT_POS_ID,
                                    rightId = LatticeEdge.DEFAULT_POS_ID
                                )
                            )
                        }
                    }
                edges
            },
            connectionCost = { rid, lid ->
                if (conn != null && rid in 0 until conn.matrixSize && lid in 0 until conn.matrixSize) {
                    conn.cost(rid, lid)
                } else if (rid == 0 || lid == 0) {
                    1200
                } else {
                    2500
                }
            }
        )

        val out = ArrayList<Candidate>(paths.size + 4)
        paths.forEachIndexed { idx, node ->
            out += Candidate(
                string = node.surface,
                type = CANDIDATE_TYPE_CONVERSION,
                length = n.coerceAtMost(255).toUByte(),
                score = node.cost + 3000 + idx * 80,
                yomi = input,
                rightId = node.rightId.toShort(),
                conversionSegments = node.segments,
                fullLength = n
            )
        }

        val partialClauses = ViterbiLatticeConverter.extractFirstClauseCandidates(
            paths = paths,
            totalLength = n,
            maxClauses = 4
        )
        partialClauses.forEachIndexed { idx, clause ->
            val partialYomi = input.substring(0, clause.readingLength)
            out += Candidate(
                string = clause.surface,
                type = CANDIDATE_TYPE_PARTIAL,
                length = clause.readingLength.coerceAtMost(255).toUByte(),
                score = clause.baseCost + 6800 + idx * 120,
                yomi = partialYomi,
                fullLength = clause.readingLength
            )
        }
        return out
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
