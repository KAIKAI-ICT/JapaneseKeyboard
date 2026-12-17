package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

/**
 * Pure Kotlin contextual next-word prediction (次単語予測) merging user-learned bigrams
 * with curated high-frequency Japanese & English conversational/business continuations.
 */
object NextWordPredictor {

    private val BUILTIN_BIGRAMS: Map<String, List<String>> = mapOf(
        // Greetings & business polite continuations
        "ありがとう" to listOf("ございます", "ございました", "！"),
        "有難う" to listOf("ございます", "ございました"),
        "おはよう" to listOf("ございます", "！"),
        "お早う" to listOf("ございます"),
        "いつも" to listOf("ありがとうございます", "お世話になっております"),
        "お世話に" to listOf("なっております", "なります", "なりました"),
        "お世話" to listOf("になっております", "になります"),
        "よろしく" to listOf("お願いします", "お願い致します"),
        "宜しく" to listOf("お願いします", "お願い致します"),
        "お願い" to listOf("します", "いたします", "致します"),
        "お疲れ様" to listOf("です", "でした"),
        "お疲れさま" to listOf("です", "でした"),
        "ご苦労様" to listOf("です", "でした"),
        "承知" to listOf("しました", "いたしました", "致しました"),
        "了解" to listOf("しました", "です", "！"),
        "確認" to listOf("します", "しました", "お願いします", "いたしました"),
        "連絡" to listOf("します", "しました", "ありがとうございます", "お願いします"),
        "ご連絡" to listOf("ありがとうございます", "いたします", "ください"),
        "ご検討" to listOf("よろしくお願いします", "ください"),
        "すみません" to listOf("が", "でした", "！"),
        "申し訳" to listOf("ありません", "ございません"),
        "失礼" to listOf("します", "いたしました", "しました"),
        "よろしければ" to listOf("お願いします", "ご確認ください"),
        "ただいま" to listOf("戻りました", "確認中です"),
        "お先に" to listOf("失礼します"),

        // Time / Temporal nouns
        "今日" to listOf("は", "の", "も", "から", "まで"),
        "明日" to listOf("は", "の", "も", "から", "まで"),
        "昨日" to listOf("は", "の", "も"),
        "今週" to listOf("の", "は", "も", "中"),
        "来週" to listOf("の", "は", "から"),
        "今月" to listOf("の", "は", "末"),
        "来月" to listOf("の", "は", "から"),
        "今年" to listOf("の", "は", "も"),
        "現在" to listOf("の", "は", "時刻"),
        "時間" to listOf("が", "を", "に", "は"),

        // Pronouns & common nouns -> particles
        "私" to listOf("は", "の", "も", "が"),
        "僕" to listOf("は", "の", "も", "が"),
        "これ" to listOf("は", "を", "で", "から", "まで"),
        "それ" to listOf("は", "を", "で", "なら", "とも"),
        "あれ" to listOf("は", "これ", "？"),
        "ここ" to listOf("で", "に", "は", "から", "まで"),
        "どこ" to listOf("に", "で", "から", "？"),
        "いつ" to listOf("でも", "まで", "から", "？"),
        "日本" to listOf("語", "の", "に", "は", "で"),
        "日本語" to listOf("で", "の", "を", "は"),
        "設定" to listOf("を", "の", "から", "画面"),
        "問題" to listOf("ありませ", "ない", "なく", "です"),
        "予定" to listOf("です", "があります", "を"),
        "天気" to listOf("が", "は", "予報"),

        // Sentence connectors / punctuation
        "、" to listOf("よろしく", "ありがとう", "ただ", "また", "ちなみに"),
        "。" to listOf("よろしく", "ありがとう", "また", "なお"),

        // English frequent bigrams
        "I" to listOf("am", "have", "will", "think", "would"),
        "Thank" to listOf("you", "you!"),
        "thank" to listOf("you", "you!"),
        "Good" to listOf("morning", "afternoon", "evening", "night"),
        "Please" to listOf("check", "let", "see", "send"),
        "See" to listOf("you"),
        "How" to listOf("are", "about", "to"),
        "What" to listOf("is", "are", "about", "do")
    )

    fun predict(
        previousWord: String,
        learnedBigrams: List<String> = emptyList(),
        zeroQuerySuggestions: List<String> = emptyList(),
        ngramSuggestions: List<String> = emptyList(),
        maxResults: Int = 8
    ): List<String> {
        val key = previousWord.trim()
        if (key.isEmpty()) return emptyList()

        val merged = LinkedHashSet<String>(maxResults * 2)
        for (item in learnedBigrams) {
            if (item.isNotBlank() && item != key) {
                merged.add(item)
            }
        }
        for (item in zeroQuerySuggestions) {
            if (item.isNotBlank() && item != key) {
                merged.add(item)
            }
        }
        for (item in ngramSuggestions) {
            if (item.isNotBlank() && item != key) {
                merged.add(item)
            }
        }
        BUILTIN_BIGRAMS[key]?.forEach { item ->
            if (item.isNotBlank() && item != key) {
                merged.add(item)
            }
        }
        // Fallback suffix match for ending with punctuation
        if (merged.isEmpty() && key.length >= 2) {
            val suffix = key.takeLast(1)
            BUILTIN_BIGRAMS[suffix]?.forEach { merged.add(it) }
        }
        return merged.take(maxResults)
    }
}
