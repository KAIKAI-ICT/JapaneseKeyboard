package com.kazumaproject.markdownhelperkeyboard.converter.engine

import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_CALCULATION
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_FORMULA_TEX
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_FORMULA_UNICODE
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate
import com.kazumaproject.markdownhelperkeyboard.converter.utility.FormulaCandidatePresentation
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Implements Sumire's opt-in Formula (`∑ 数式候補`: `[文字]` Unicode and `[TeX]` normalized LaTeX)
 * and arithmetic calculation candidates.
 */
object FormulaEngine {

    private val SUPERSCRIPTS = mapOf(
        '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
        '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
        '+' to '⁺', '-' to '⁻', '=' to '⁼', '(' to '⁽', ')' to '⁾',
        'n' to 'ⁿ', 'i' to 'ⁱ', 'x' to 'ˣ', 'y' to 'ʸ'
    )

    private val SUBSCRIPTS = mapOf(
        '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
        '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
        '+' to '₊', '-' to '₋', '=' to '₌', '(' to '₍', ')' to '₎'
    )

    private val UNICODE_FRACTIONS = mapOf(
        "1/2" to "½", "1/3" to "⅓", "2/3" to "⅔", "1/4" to "¼", "3/4" to "¾",
        "1/5" to "⅕", "2/5" to "⅖", "3/5" to "⅗", "4/5" to "⅘",
        "1/6" to "⅙", "5/6" to "⅚", "1/8" to "⅛", "3/8" to "⅜", "5/8" to "⅝", "7/8" to "⅞"
    )

    private val GREEK_SHORTHAND = mapOf(
        "alpha" to ("α" to "\\alpha"),
        "beta" to ("β" to "\\beta"),
        "gamma" to ("γ" to "\\gamma"),
        "delta" to ("δ" to "\\delta"),
        "theta" to ("θ" to "\\theta"),
        "lambda" to ("λ" to "\\lambda"),
        "pi" to ("π" to "\\pi"),
        "sigma" to ("σ" to "\\sigma"),
        "omega" to ("ω" to "\\omega"),
        "sum" to ("∑" to "\\sum"),
        "int" to ("∫" to "\\int"),
        "inf" to ("∞" to "\\infty"),
        "infty" to ("∞" to "\\infty")
    )

    fun buildFormulaCandidates(input: String, readingLength: Int): List<Candidate> {
        val raw = input.trim().removePrefix("$").removeSuffix("$").trim()
        if (raw.isEmpty()) return emptyList()

        val unicodeAndTex = convertToUnicodeAndTex(raw) ?: return emptyList()
        val (unicodeText, texText) = unicodeAndTex
        if (unicodeText == raw && texText == raw) return emptyList()

        return listOf(
            Candidate(
                string = unicodeText,
                commitText = unicodeText,
                type = CANDIDATE_TYPE_FORMULA_UNICODE,
                length = readingLength.toUByte(),
                score = 26000,
                fullLength = readingLength,
                presentation = FormulaCandidatePresentation(
                    label = "[文字]",
                    unicodeText = unicodeText,
                    texSource = texText,
                    isTex = false
                )
            ),
            Candidate(
                string = texText,
                commitText = texText,
                type = CANDIDATE_TYPE_FORMULA_TEX,
                length = readingLength.toUByte(),
                score = 26001,
                fullLength = readingLength,
                presentation = FormulaCandidatePresentation(
                    label = "[TeX]",
                    unicodeText = unicodeText,
                    texSource = texText,
                    isTex = true
                )
            )
        )
    }

    private fun convertToUnicodeAndTex(raw: String): Pair<String, String>? {
        GREEK_SHORTHAND[raw.lowercase()]?.let { return it }

        var hasFormulaFeature = false
        var unicode = raw
        var tex = raw

        // sqrt(...) -> √(...) and \sqrt{...}
        val sqrtRegex = Regex("""sqrt\(([^()]+)\)""")
        if (sqrtRegex.containsMatchIn(unicode)) {
            hasFormulaFeature = true
            unicode = sqrtRegex.replace(unicode) { "√(${it.groupValues[1]})" }
            tex = sqrtRegex.replace(tex) { "\\sqrt{${it.groupValues[1]}}" }
        }

        // Exponents: a^2 or a^{2} or a^(n+1)
        val expBraceRegex = Regex("""\^\{([^{}]+)\}""")
        val expSimpleRegex = Regex("""\^([0-9a-zA-Z+\-]+)""")
        if (expBraceRegex.containsMatchIn(unicode) || expSimpleRegex.containsMatchIn(unicode)) {
            hasFormulaFeature = true
            unicode = expBraceRegex.replace(unicode) { m -> toSuperscript(m.groupValues[1]) ?: "^(${m.groupValues[1]})" }
            unicode = expSimpleRegex.replace(unicode) { m -> toSuperscript(m.groupValues[1]) ?: "^${m.groupValues[1]}" }
            tex = expSimpleRegex.replace(tex) { m -> "^{${m.groupValues[1]}}" }
        }

        // Subscripts: a_1 or a_{1}
        val subBraceRegex = Regex("""_\{([^{}]+)\}""")
        val subSimpleRegex = Regex("""_([0-9]+)""")
        if (subBraceRegex.containsMatchIn(unicode) || subSimpleRegex.containsMatchIn(unicode)) {
            hasFormulaFeature = true
            unicode = subBraceRegex.replace(unicode) { m -> toSubscript(m.groupValues[1]) ?: "_(${m.groupValues[1]})" }
            unicode = subSimpleRegex.replace(unicode) { m -> toSubscript(m.groupValues[1]) ?: "_${m.groupValues[1]}" }
            tex = subSimpleRegex.replace(tex) { m -> "_{${m.groupValues[1]}}" }
        }

        // Fractions: 1/2 or a/b
        val fracRegex = Regex("""^([a-zA-Z0-9]+)\s*/\s*([a-zA-Z0-9]+)$""")
        fracRegex.matchEntire(raw)?.let { m ->
            hasFormulaFeature = true
            val key = "${m.groupValues[1]}/${m.groupValues[2]}"
            unicode = UNICODE_FRACTIONS[key] ?: "${m.groupValues[1]}/${m.groupValues[2]}"
            tex = "\\frac{${m.groupValues[1]}}{${m.groupValues[2]}}"
        }

        // Operators
        val ops = listOf("<=" to ("≤" to "\\leq"), ">=" to ("≥" to "\\geq"), "!=" to ("≠" to "\\neq"), "->" to ("→" to "\\rightarrow"))
        for ((src, pair) in ops) {
            if (unicode.contains(src)) {
                hasFormulaFeature = true
                unicode = unicode.replace(src, pair.first)
                tex = tex.replace(src, pair.second)
            }
        }

        return if (hasFormulaFeature) unicode to tex else null
    }

    private fun toSuperscript(s: String): String? {
        val out = StringBuilder(s.length)
        for (c in s) {
            out.append(SUPERSCRIPTS[c] ?: return null)
        }
        return out.toString()
    }

    private fun toSubscript(s: String): String? {
        val out = StringBuilder(s.length)
        for (c in s) {
            out.append(SUBSCRIPTS[c] ?: return null)
        }
        return out.toString()
    }

    fun buildCalculationCandidates(input: String, readingLength: Int): List<Candidate> {
        val expr = input.trim().removeSuffix("=").trim()
        if (expr.length < 3) return emptyList()
        if (!expr.any { it in setOf('+', '-', '*', '/', '^') }) return emptyList()
        if (expr.any { it !in '0'..'9' && it !in setOf('+', '-', '*', '/', '^', '.', '(', ')', ' ') }) {
            return emptyList()
        }
        val value = runCatching { evalExpr(expr) }.getOrNull() ?: return emptyList()
        if (value.isNaN() || value.isInfinite()) return emptyList()

        val formatted = if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1e14) {
            value.toLong().toString()
        } else {
            BigDecimal.valueOf(value).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        }

        return listOf(
            Candidate(
                string = formatted,
                commitText = formatted,
                type = CANDIDATE_TYPE_CALCULATION,
                length = readingLength.toUByte(),
                score = 18000,
                fullLength = readingLength
            ),
            Candidate(
                string = "$expr=$formatted",
                commitText = "$expr=$formatted",
                type = CANDIDATE_TYPE_CALCULATION,
                length = readingLength.toUByte(),
                score = 18100,
                fullLength = readingLength
            )
        )
    }

    private fun evalExpr(s: String): Double {
        var pos = -1
        var ch = 0
        fun nextChar() { ch = if (++pos < s.length) s[pos].code else -1 }
        fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) { nextChar(); return true }
            return false
        }
        lateinit var parseExpression: () -> Double
        fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
            } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                x = s.substring(startPos, pos).toDouble()
            } else {
                throw IllegalArgumentException("Unexpected char")
            }
            if (eat('^'.code)) x = x.pow(parseFactor())
            return x
        }
        fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> x / parseFactor()
                    else -> return x
                }
            }
        }
        parseExpression = {
            var x = parseTerm()
            var loop = true
            while (loop) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> loop = false
                }
            }
            x
        }
        nextChar()
        val result = parseExpression()
        if (pos < s.length) throw IllegalArgumentException("Trailing char")
        return result
    }
}
