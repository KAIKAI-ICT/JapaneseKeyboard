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
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.EnglishSpellCorrector
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.FullNameCandidateBuilder
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.KanaTypoCorrector
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.LatticeEdge
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.LiveConversionPolicy
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.NextWordPredictor
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.ViterbiLatticeConverter
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.ZeroQueryDictionary
import com.kazumaproject.markdownhelperkeyboard.data.ConversionRepositorySource
import com.kazumaproject.markdownhelperkeyboard.data.db.LearnedWordEntity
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
    private val dictStore: ConversionDictionarySource,
    private val repository: ConversionRepositorySource
) {
    suspend fun convert(
        input: String,
        settings: SumireSettings = SumireSettings(),
        isEnglishMode: Boolean = false,
        rawRomajiInput: String = "",
        previousWord: String = ""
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
        val containedLearnedWords = if (settings.enableLearning) {
            repository.findLearnedWordsContainedIn(input)
        } else {
            emptyList()
        }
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

        // 3. User Dictionary (forward prefix match + contained words for lattice & full-name splits)
        val userWords = repository.findUserWordsByPrefix(input)
        val containedUserWords = repository.findUserWordsContainedIn(input)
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

        var hasExactLexicalHit = templates.isNotEmpty()
        if (settings.enableLearning) {
            val learnedExactCheck = candidates.any { it.type == CANDIDATE_TYPE_LEARNED_DICTIONARY && it.isManualLearnedScore }
            if (learnedExactCheck) hasExactLexicalHit = true
        }
        if (userWords.any { it.reading == input }) {
            hasExactLexicalHit = true
        }

        // 4. Date / Era / Time candidates
        if (settings.showDateEraCandidates) {
            val dateEraCandidates = DateCandidateGenerator.generate(input)
            if (dateEraCandidates.isNotEmpty()) {
                hasExactLexicalHit = true
                candidates += dateEraCandidates
            }
        }

        // 5. Calculation & Formula ([文字] / [TeX]) candidates
        if (settings.showCalculationCandidates) {
            candidates += FormulaEngine.buildCalculationCandidates(input, len)
        }
        if (settings.showFormulaCandidates) {
            candidates += FormulaEngine.buildFormulaCandidates(input, len)
        }

        if (!isEnglishMode) {
            // 6. Bundled Mozc System Dictionary (exact + ConnectionMatrix/Segmenter/N-gram Viterbi + predictive)
            val sys = dictStore.systemDict
            val posTable = dictStore.posTable
            val conn = dictStore.connectionMatrix
            val segmenter = if (settings.ngramScoringEnabled) dictStore.segmenterTable else null
            val ngramScorer = if (settings.ngramScoringEnabled) dictStore.ngramScorer else null
            if (sys != null) {
                val exactHits = sys.exactSearch(input, limit = 32)
                if (exactHits.isNotEmpty()) hasExactLexicalHit = true
                exactHits.forEach { hit ->
                    val lid = posTable?.leftId(hit.posIndex, LatticeEdge.DEFAULT_POS_ID)
                        ?: LatticeEdge.DEFAULT_POS_ID
                    val rid = posTable?.rightId(hit.posIndex, LatticeEdge.DEFAULT_POS_ID)
                        ?: LatticeEdge.DEFAULT_POS_ID
                    val bosCost = if (conn != null && lid in 0 until conn.matrixSize) conn.cost(0, lid) else 0
                    val eosCost = if (conn != null && rid in 0 until conn.matrixSize) conn.cost(rid, 0) else 0
                    val segAdj = if (segmenter != null) {
                        segmenter.boundaryCostAdjustment(0, lid) + segmenter.boundaryCostAdjustment(rid, 0)
                    } else {
                        0
                    }
                    val ngramBonus = ngramScorer?.scoreSingleSurface(hit.surface, isStandalone = true) ?: 0
                    candidates += Candidate(
                        string = hit.surface,
                        type = CANDIDATE_TYPE_EXACT_DICTIONARY,
                        length = len.toUByte(),
                        score = hit.cost + bosCost + eosCost + segAdj + 3000 + ngramBonus,
                        yomi = input,
                        leftId = lid.toShort(),
                        rightId = rid.toShort(),
                        standaloneUnigramMatched = true,
                        fullLength = len
                    )
                }

                // Multi-bunsetsu ConnectionMatrix + Mozc Segmenter + N-gram Viterbi when input length >= 2
                if (len >= 2) {
                    candidates += buildSegmentedCandidates(
                        sys = sys,
                        input = input,
                        containedUserWords = containedUserWords,
                        containedLearnedWords = containedLearnedWords,
                        useNgramAndSegmenter = settings.ngramScoringEnabled
                    )
                }

                // Full-name (surname + given name) candidate builder combining learned history, user dict & Mozc person names
                if (len >= 3) {
                    candidates += FullNameCandidateBuilder.build(
                        input = input,
                        sys = sys,
                        posTable = posTable,
                        conn = conn,
                        segmenter = segmenter,
                        containedUserWords = containedUserWords,
                        containedLearnedWords = containedLearnedWords
                    )
                }

                // Predictive completions for prefixes
                if (len in 1..14) {
                    val predHits = sys.predictiveSearch(input, maxTerms = 14, limitPerTerm = 4)
                    predHits.forEach { hit ->
                        val ngramBonus = ngramScorer?.scoreSingleSurface(hit.surface, isStandalone = false) ?: 0
                        candidates += Candidate(
                            string = hit.surface,
                            type = CANDIDATE_TYPE_PREDICTION,
                            length = hit.yomi.length.coerceAtMost(255).toUByte(),
                            score = hit.cost + 7800 + (hit.yomi.length - len) * 550 + ngramBonus,
                            yomi = hit.yomi,
                            fullLength = hit.yomi.length
                        )
                    }
                }
            } else {
                // Fast fallback common Japanese lexicon while system dictionary loads in background
                val fallbackHits = FAST_FALLBACK_LEXICON[input]
                if (!fallbackHits.isNullOrEmpty()) hasExactLexicalHit = true
                fallbackHits?.forEachIndexed { idx, word ->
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

            // 6.5 Bundled Category Dictionaries (lazy-loaded per user toggle, modest +4600 priority)
            if (settings.enabledCategoryDictionaries.isNotEmpty()) {
                val categoryHits = dictStore.searchCategoryHits(
                    reading = input,
                    enabledIds = settings.enabledCategoryDictionaries
                )
                if (categoryHits.isNotEmpty()) {
                    hasExactLexicalHit = true
                    categoryHits.forEachIndexed { idx, hit ->
                        val lid = posTable?.leftId(hit.posIndex, LatticeEdge.DEFAULT_POS_ID)
                            ?: LatticeEdge.DEFAULT_POS_ID
                        val rid = posTable?.rightId(hit.posIndex, LatticeEdge.DEFAULT_POS_ID)
                            ?: LatticeEdge.DEFAULT_POS_ID
                        val bosCost = if (conn != null && lid in 0 until conn.matrixSize) conn.cost(0, lid) else 0
                        val eosCost = if (conn != null && rid in 0 until conn.matrixSize) conn.cost(rid, 0) else 0
                        val segAdj = if (segmenter != null) {
                            segmenter.boundaryCostAdjustment(0, lid) + segmenter.boundaryCostAdjustment(rid, 0)
                        } else {
                            0
                        }
                        val ngramBonus = ngramScorer?.scoreSingleSurface(hit.surface, isStandalone = true) ?: 0
                        candidates += Candidate(
                            string = hit.surface,
                            type = CANDIDATE_TYPE_EXACT_DICTIONARY,
                            length = len.toUByte(),
                            score = hit.cost + bosCost + eosCost + segAdj +
                                CategoryDictionaryCatalog.CATEGORY_SCORE_OFFSET + ngramBonus + idx * 60,
                            yomi = input,
                            leftId = lid.toShort(),
                            rightId = rid.toShort(),
                            standaloneUnigramMatched = true,
                            fullLength = len
                        )
                    }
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

            // 7.8 Japanese reading -> English word lookup (`english_reading` LOUDS dictionary)
            dictStore.englishReadingDict?.exactSearch(input, limit = 6)?.forEachIndexed { idx, hit ->
                candidates += Candidate(
                    string = hit.surface,
                    type = CANDIDATE_TYPE_ENGLISH,
                    length = len.toUByte(),
                    score = hit.cost + 4400 + idx * 90,
                    yomi = input,
                    fullLength = len
                )
            }

            // 8. Emoji, Emoticon, Symbol & Zero-Query media candidates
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
                dictStore.zeroQueryDict?.lookupMediaForReading(input, 5)?.forEachIndexed { idx, zq ->
                    val zType = if (zq.type == ZeroQueryDictionary.TYPE_EMOJI) {
                        CANDIDATE_TYPE_EMOJI
                    } else {
                        CANDIDATE_TYPE_EMOTICON
                    }
                    candidates += Candidate(
                        string = zq.value,
                        type = zType,
                        length = len.toUByte(),
                        score = 12600 + idx * 50,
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
            val literalFloor = computeLiteralScoreFloor(candidates, len)
            candidates += Candidate(
                string = input,
                type = CANDIDATE_TYPE_KANA_LITERAL,
                length = len.toUByte(),
                score = maxOf(LITERAL_HIRAGANA_BASE_SCORE, literalFloor),
                yomi = input,
                fullLength = len
            )
            val kata = input.hiraganaToKatakana()
            if (kata != input) {
                candidates += Candidate(
                    string = kata,
                    type = CANDIDATE_TYPE_KATAKANA,
                    length = len.toUByte(),
                    score = maxOf(LITERAL_KATAKANA_BASE_SCORE, literalFloor),
                    yomi = input,
                    fullLength = len
                )
                val halfKata = input.hiraganaToHalfWidthKatakana()
                candidates += Candidate(
                    string = halfKata,
                    type = CANDIDATE_TYPE_HALF_WIDTH_KATAKANA,
                    length = len.toUByte(),
                    score = maxOf(LITERAL_HALF_WIDTH_KATAKANA_BASE_SCORE, literalFloor),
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
            // English QWERTY mode: Bundled English LOUDS Dictionary + QWERTY Spell Correction + Capitalization + Emoji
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
                val exactHits = engDict.exactSearch(lower, limit = 8)
                exactHits.forEachIndexed { idx, hit ->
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
                // QWERTY edit-distance spell correction when exact hits are sparse
                if (settings.englishSpellCorrectionEnabled && len >= 3 && exactHits.size <= 1) {
                    val pool = ArrayList<Pair<String, Int>>(24)
                    val variants = EnglishSpellCorrector.generateQueryVariants(lower)
                    for (variant in variants) {
                        engDict.exactSearch(variant, limit = 2).forEach { hit ->
                            pool.add(hit.surface to hit.cost)
                        }
                    }
                    if (len >= 3) {
                        val prefixSeed = lower.take(minOf(3, len))
                        engDict.predictiveSearch(prefixSeed, maxTerms = 16, limitPerTerm = 1).forEach { hit ->
                            pool.add(hit.surface to hit.cost)
                        }
                    }
                    val rankedCorrections = EnglishSpellCorrector.rankCorrections(
                        input = lower,
                        candidates = pool,
                        maxResults = 4
                    )
                    rankedCorrections.forEachIndexed { idx, corr ->
                        candidates += Candidate(
                            string = adaptCase(corr.word),
                            type = CANDIDATE_TYPE_ENGLISH,
                            length = len.toUByte(),
                            score = 3100 + corr.penalty + idx * 60,
                            yomi = input,
                            fullLength = len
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

        // Apply previous-word context bigram boost for multi-word flow
        val contextBoosted = if (!isEnglishMode && previousWord.isNotBlank()) {
            val learnedNext = if (settings.enableLearning) {
                repository.findLearnedBigramNextWords(previousWord)
            } else {
                emptyList()
            }
            val ngramNext = if (settings.ngramScoringEnabled) {
                dictStore.ngramScorer?.nextWords(previousWord, maxResults = 12).orEmpty()
            } else {
                emptyList()
            }
            applyContextBigramBoost(candidates, learnedNext, ngramNext)
        } else {
            candidates
        }

        // Normalize numeral+counter candidates using preserved Sumire NumeralCounterOrthography
        val normalized = NumeralCounterOrthography.normalize(
            input = input,
            candidates = contextBoosted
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

        KanaReadingDateTimeConverter.mergeDateTimeCandidates(
            normalCandidates = baseCandidates,
            reading = input,
            enabled = settings.showKanaDateTimeCandidates,
            isEnglishMode = isEnglishMode,
            hasExactLexicalHit = hasExactLexicalHit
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
        val zeroQuery = dictStore.zeroQueryDict?.predictNext(
            previousWord = previousWord,
            includeEmojiAndEmoticon = settings.enableEmojiAndKaomoji,
            maxResults = 8
        ).orEmpty()
        val ngramNext = if (settings.ngramScoringEnabled) {
            dictStore.ngramScorer?.nextWords(previousWord, maxResults = 5).orEmpty()
        } else {
            emptyList()
        }
        NextWordPredictor.predict(
            previousWord = previousWord,
            learnedBigrams = learned,
            zeroQuerySuggestions = zeroQuery,
            ngramSuggestions = ngramNext,
            maxResults = 10
        )
    }

    /**
     * ConnectionMatrix-aware N-best Viterbi beam search over commonPrefixSearch hits from the Mozc LOUDS trie,
     * plus Mozc Segmenter boundary adjustments, N-gram path re-ranking, and first-clause partial candidates.
     */
    private fun buildSegmentedCandidates(
        sys: LoudsTripleDictionary,
        input: String,
        containedUserWords: List<UserDictionaryEntity>,
        containedLearnedWords: List<LearnedWordEntity>,
        useNgramAndSegmenter: Boolean
    ): List<Candidate> {
        val n = input.length
        val posTable = dictStore.posTable
        val conn = dictStore.connectionMatrix
        val readingCorrection = dictStore.readingCorrectionDict
        val segmenter = if (useNgramAndSegmenter) dictStore.segmenterTable else null
        val ngramScorer = if (useNgramAndSegmenter) dictStore.ngramScorer else null

        val paths = ViterbiLatticeConverter.convert(
            reading = input,
            edgesAt = { startIndex ->
                val edges = ArrayList<LatticeEdge>(36)
                val prefixHits = sys.commonPrefixSearch(
                    text = input,
                    startIndex = startIndex,
                    extraPredicate = if (posTable != null) ({ posTable.isPersonName(it) }) else null,
                    extraLimit = 6
                ) { segLen ->
                    if (segLen <= 2) 28 else 18
                }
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
                if (containedUserWords.isNotEmpty()) {
                    for (uw in containedUserWords) {
                        val endIdx = startIndex + uw.reading.length
                        if (endIdx <= n && input.startsWith(uw.reading, startIndex)) {
                            val uwPosId = userDictPosId(uw.pos)
                            edges.add(
                                LatticeEdge(
                                    endIndex = endIdx,
                                    surface = uw.word,
                                    wordCost = 1100,
                                    leftId = uwPosId,
                                    rightId = uwPosId
                                )
                            )
                        }
                    }
                }
                if (containedLearnedWords.isNotEmpty()) {
                    for (lw in containedLearnedWords) {
                        val endIdx = startIndex + lw.reading.length
                        if (endIdx <= n && input.startsWith(lw.reading, startIndex)) {
                            val matched = sys.exactSearch(lw.reading, limit = 16).firstOrNull { it.surface == lw.surface }
                            val lid = matched?.let { posTable?.leftId(it.posIndex, LatticeEdge.DEFAULT_POS_ID) }
                                ?: LatticeEdge.DEFAULT_POS_ID
                            val rid = matched?.let { posTable?.rightId(it.posIndex, LatticeEdge.DEFAULT_POS_ID) }
                                ?: LatticeEdge.DEFAULT_POS_ID
                            val learnedCost = minOf(
                                (matched?.cost ?: 2200) - 900,
                                1500 - (lw.usageCount * 100).coerceAtMost(600)
                            ).coerceAtLeast(500)
                            edges.add(
                                LatticeEdge(
                                    endIndex = endIdx,
                                    surface = lw.surface,
                                    wordCost = learnedCost,
                                    leftId = lid,
                                    rightId = rid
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
            },
            segmentTransitionAdjustment = { rid, lid ->
                segmenter?.boundaryCostAdjustment(rid, lid) ?: 0
            },
            pathScoreAdjustment = { segments ->
                ngramScorer?.scoreSegments(segments) ?: 0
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

    private fun applyContextBigramBoost(
        candidates: List<Candidate>,
        learnedNext: List<String>,
        ngramNext: List<String>
    ): List<Candidate> {
        if (learnedNext.isEmpty() && ngramNext.isEmpty()) return candidates
        val learnedRankBonus = HashMap<String, Int>(learnedNext.size)
        learnedNext.forEachIndexed { idx, word ->
            learnedRankBonus.putIfAbsent(word, (750 - idx * 80).coerceAtLeast(300))
        }
        val ngramRankBonus = HashMap<String, Int>(ngramNext.size)
        ngramNext.forEachIndexed { idx, word ->
            ngramRankBonus.putIfAbsent(word, (420 - idx * 30).coerceAtLeast(180))
        }
        return candidates.map { cand ->
            val eligible = cand.type == CANDIDATE_TYPE_EXACT_DICTIONARY ||
                cand.type == CANDIDATE_TYPE_CONVERSION ||
                cand.type == CANDIDATE_TYPE_PREDICTION ||
                cand.type == CANDIDATE_TYPE_LEARNED_DICTIONARY
            if (!eligible) return@map cand
            val firstSegment = cand.conversionSegments.firstOrNull()?.output
            val bonus = learnedRankBonus[cand.string]
                ?: firstSegment?.let { learnedRankBonus[it] }
                ?: ngramRankBonus[cand.string]
                ?: firstSegment?.let { ngramRankBonus[it] }
                ?: 0
            if (bonus > 0) {
                cand.copy(score = (cand.score - bonus).coerceAtLeast(200))
            } else {
                cand
            }
        }
    }

    private fun userDictPosId(pos: String): Int = when {
        pos.contains("人名") -> 1921
        pos.contains("地名") || pos.contains("地域") -> 1924
        pos.contains("サ変") -> 1841
        pos.contains("動詞") -> 763
        pos.contains("副詞") -> 12
        pos.contains("感動詞") -> 2591
        pos.contains("記号") -> 2644
        else -> LatticeEdge.DEFAULT_POS_ID
    }

    companion object {
        internal const val LITERAL_HIRAGANA_BASE_SCORE = 24000
        internal const val LITERAL_KATAKANA_BASE_SCORE = 24500
        internal const val LITERAL_HALF_WIDTH_KATAKANA_BASE_SCORE = 28000

        internal fun computeLiteralScoreFloor(
            candidates: List<Candidate>,
            inputLength: Int
        ): Int {
            val maxTopScore = candidates
                .asSequence()
                .filter {
                    it.type != CANDIDATE_TYPE_PARTIAL &&
                        it.type != CANDIDATE_TYPE_PREDICTION &&
                        (it.type == CANDIDATE_TYPE_CONVERSION || it.type == CANDIDATE_TYPE_EXACT_DICTIONARY) &&
                        it.effectiveLength == inputLength
                }
                .sortedBy { it.score }
                .distinctBy { it.string }
                .take(3)
                .map { it.score }
                .lastOrNull()
                ?: return Int.MIN_VALUE
            return maxTopScore + 1
        }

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
