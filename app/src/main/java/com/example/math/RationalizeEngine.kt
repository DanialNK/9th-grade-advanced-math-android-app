package com.example.math

import java.math.BigInteger
import java.util.TreeMap
import kotlin.math.abs

/**
 * Exact representation of rational + linear combination of square roots of square-free integers > 1:
 *   rational + sum(terms[k] * sqrt(k))
 */
data class RadicalSum(
    val rational: BigRational = BigRational.ZERO,
    val terms: Map<BigInteger, BigRational> = emptyMap(),
) {
    val isZero: Boolean get() = rational.isZero && terms.isEmpty()
    val isRational: Boolean get() = terms.isEmpty()
    val totalTermCount: Int get() = (if (rational.isZero) 0 else 1) + terms.size

    operator fun unaryMinus(): RadicalSum = RadicalSum(
        rational = -rational,
        terms = terms.mapValues { -it.value },
    )

    operator fun plus(other: RadicalSum): RadicalSum {
        val merged = TreeMap(terms)
        for ((k, c) in other.terms) {
            val sum = (merged[k] ?: BigRational.ZERO) + c
            if (sum.isZero) merged.remove(k) else merged[k] = sum
        }
        return RadicalSum(rational + other.rational, merged)
    }

    operator fun minus(other: RadicalSum): RadicalSum = this + (-other)

    fun scale(factor: BigRational): RadicalSum {
        if (factor.isZero || isZero) return ZERO
        val scaledTerms = TreeMap<BigInteger, BigRational>()
        for ((k, c) in terms) {
            val p = c * factor
            if (!p.isZero) scaledTerms[k] = p
        }
        return RadicalSum(rational * factor, scaledTerms)
    }

    operator fun times(other: RadicalSum): RadicalSum {
        if (isZero || other.isZero) return ZERO
        var accRat = rational * other.rational
        val accTerms = TreeMap<BigInteger, BigRational>()

        fun addTerm(rad: BigInteger, coeff: BigRational) {
            if (coeff.isZero) return
            if (rad == BigInteger.ONE) {
                accRat += coeff
            } else {
                val sum = (accTerms[rad] ?: BigRational.ZERO) + coeff
                if (sum.isZero) accTerms.remove(rad) else accTerms[rad] = sum
            }
        }

        if (!rational.isZero) {
            for ((k2, c2) in other.terms) addTerm(k2, rational * c2)
        }
        if (!other.rational.isZero) {
            for ((k1, c1) in terms) addTerm(k1, c1 * other.rational)
        }
        for ((k1, c1) in terms) {
            for ((k2, c2) in other.terms) {
                val prod = BigRational.of(k1 * k2)
                val simp = BigRational.simplifySqrt(prod)
                    ?: throw MathEvalException.DomainError()
                addTerm(simp.second, c1 * c2 * simp.first)
            }
        }
        return RadicalSum(accRat, accTerms)
    }

    /**
     * Formats linear combination cleanly without factoring out a common denominator.
     */
    fun formatLinear(): String {
        if (isZero) return "0"
        val items = orderedSignedComponents()
        val sb = StringBuilder()
        items.forEachIndexed { idx, (rad, coeff) ->
            val neg = coeff.signum < 0
            val absC = coeff.abs()
            if (idx == 0) {
                if (neg) sb.append("-")
            } else {
                sb.append(if (neg) " - " else " + ")
            }
            sb.append(formatSingleTerm(absC, rad))
        }
        return sb.toString()
    }

    /**
     * Formats as a canonical reduced fraction when denominators > 1 exist, e.g. `(√5 + √2) / 3` or `√2 / 2`.
     */
    fun formatAsFraction(): String {
        if (isZero) return "0"
        val items = orderedSignedComponents()
        var denLcm = BigInteger.ONE
        for ((_, c) in items) {
            denLcm = (denLcm / denLcm.gcd(c.den)) * c.den
        }
        if (denLcm == BigInteger.ONE) {
            return formatLinear()
        }
        if (items.size == 1 && items[0].first == BigInteger.ONE) {
            return rational.toExactString()
        }

        val scaledItems = items.map { (rad, c) -> rad to (c * BigRational.of(denLcm)) }
        val numText = buildString {
            scaledItems.forEachIndexed { idx, (rad, coeff) ->
                val neg = coeff.signum < 0
                val absC = coeff.abs()
                if (idx == 0) {
                    if (neg) append("-")
                } else {
                    append(if (neg) " - " else " + ")
                }
                append(formatSingleTerm(absC, rad))
            }
        }
        return if (scaledItems.size > 1) {
            "($numText) / $denLcm"
        } else {
            "$numText / $denLcm"
        }
    }

    fun formatGroupedIfNeeded(): String {
        val linear = formatLinear()
        return if (totalTermCount > 1) "($linear)" else linear
    }

    private fun orderedSignedComponents(): List<Pair<BigInteger, BigRational>> {
        val out = mutableListOf<Pair<BigInteger, BigRational>>()
        if (!rational.isZero) {
            out.add(BigInteger.ONE to rational)
        }
        val sortedTerms = terms.entries
            .filter { !it.value.isZero }
            .sortedWith(
                compareByDescending<Map.Entry<BigInteger, BigRational>> { it.value.signum > 0 }
                    .thenBy { it.key }
            )
        for ((k, c) in sortedTerms) {
            out.add(k to c)
        }
        return out
    }

    private fun formatSingleTerm(absCoeff: BigRational, rad: BigInteger): String {
        if (rad == BigInteger.ONE) return absCoeff.toExactString()
        return when {
            absCoeff.isOne -> "√$rad"
            absCoeff.isInteger -> "${absCoeff.num}√$rad"
            absCoeff.num == BigInteger.ONE -> "√$rad/${absCoeff.den}"
            else -> "${absCoeff.num}√$rad/${absCoeff.den}"
        }
    }

    companion object {
        val ZERO = RadicalSum()
        val ONE = RadicalSum(rational = BigRational.ONE)

        fun ofRational(r: BigRational): RadicalSum = RadicalSum(rational = r)

        fun ofSqrt(value: BigRational): RadicalSum {
            if (value.signum < 0) {
                throw MathEvalException.DomainError("ریشه دوم عدد منفی در اعداد حقیقی تعریف نشده است.")
            }
            val simplified = BigRational.simplifySqrt(value) ?: throw MathEvalException.DomainError()
            val (coeff, rad) = simplified
            return if (rad == BigInteger.ONE) {
                RadicalSum(rational = coeff)
            } else {
                RadicalSum(terms = mapOf(rad to coeff))
            }
        }
    }
}

data class RationalizeResult(
    val numeratorInput: String,
    val denominatorInput: String,
    val simplifiedNumeratorText: String,
    val simplifiedDenominatorText: String,
    val conjugateText: String?,
    val alreadyRational: Boolean,
    val finalText: String,
    val steps: List<AlgebraSolutionStep> = emptyList(),
)

/**
 * Exact Square-Root Denominator Rationalization engine for Grade 9 / Sampad math.
 * Supports monomial (`a / √b`, `a / (c√b)`), binomial (`a / (b ± √c)`, `a / (√b ± √c)`),
 * radical simplification (`√8 -> 2√2`), already-rational detection, and 6-step solutions.
 */
object RationalizeEngine {

    fun rationalizeExpression(
        rawFraction: String,
        includeSteps: Boolean = false,
    ): RationalizeResult {
        val norm = ExpressionNormalizer.normalize(rawFraction).trim()
        if (norm.isEmpty()) throw MathEvalException.EmptyInput()
        val slashIdx = findTopLevelDivision(norm)
        if (slashIdx == -1) {
            throw MathEvalException.SyntaxError("کسر را به صورت صورت/مخرج وارد کنید (مانند 1/(2 + √3)).")
        }
        val numStr = norm.substring(0, slashIdx).trim()
        val denStr = norm.substring(slashIdx + 1).trim()
        return rationalize(numStr, denStr, includeSteps)
    }

    fun rationalize(
        numeratorRaw: String,
        denominatorRaw: String,
        includeSteps: Boolean = false,
    ): RationalizeResult {
        val normNum = ExpressionNormalizer.normalize(numeratorRaw).trim()
        val normDen = ExpressionNormalizer.normalize(denominatorRaw).trim()
        if (normNum.isEmpty() || normDen.isEmpty()) {
            throw MathEvalException.EmptyInput()
        }

        val numSum = parseRadicalExpr(normNum)
        val denSum = parseRadicalExpr(normDen)
        if (denSum.isZero) {
            throw MathEvalException.DivisionByZero()
        }

        val origFracDisplay = "${numSum.formatGroupedIfNeeded()} / ${denSum.formatGroupedIfNeeded()}"

        // Case 1: Denominator is already rational
        if (denSum.isRational) {
            val resultSum = numSum.scale(BigRational.ONE / denSum.rational)
            val finalStr = resultSum.formatAsFraction()
            val steps = if (includeSteps) {
                buildAlreadyRationalSteps(origFracDisplay, numSum, denSum, resultSum, finalStr)
            } else emptyList()

            return RationalizeResult(
                numeratorInput = normNum,
                denominatorInput = normDen,
                simplifiedNumeratorText = numSum.formatLinear(),
                simplifiedDenominatorText = denSum.formatLinear(),
                conjugateText = null,
                alreadyRational = true,
                finalText = finalStr,
                steps = steps,
            )
        }

        // Choose rationalizing multiplier / conjugate
        val multiplier: RadicalSum = when {
            denSum.rational.isZero && denSum.terms.size == 1 -> {
                val rad = denSum.terms.keys.first()
                RadicalSum(terms = mapOf(rad to BigRational.ONE))
            }
            !denSum.rational.isZero && denSum.terms.size == 1 -> {
                val (rad, coeff) = denSum.terms.entries.first()
                RadicalSum(rational = denSum.rational, terms = mapOf(rad to -coeff))
            }
            denSum.rational.isZero && denSum.terms.size == 2 -> {
                val entries = denSum.terms.entries
                    .sortedWith(
                        compareByDescending<Map.Entry<BigInteger, BigRational>> { it.value.signum > 0 }
                            .thenBy { it.key }
                    )
                val first = entries[0]
                val second = entries[1]
                RadicalSum(terms = mapOf(first.key to first.value, second.key to -second.value))
            }
            else -> throw MathEvalException.UnsupportedError(
                "گویا کردن مخرج با بیش از دو جمله گنگ در این بخش پشتیبانی نمی‌شود."
            )
        }

        val newDen = denSum * multiplier
        if (!newDen.isRational || newDen.isZero) {
            throw MathEvalException.DivisionByZero()
        }
        val newNum = numSum * multiplier
        val finalSum = newNum.scale(BigRational.ONE / newDen.rational)
        val finalStr = finalSum.formatAsFraction()

        val steps = if (includeSteps) {
            buildRationalizationSteps(
                origFracDisplay = origFracDisplay,
                numSum = numSum,
                denSum = denSum,
                multiplier = multiplier,
                newNum = newNum,
                newDen = newDen,
                finalStr = finalStr,
            )
        } else emptyList()

        return RationalizeResult(
            numeratorInput = normNum,
            denominatorInput = normDen,
            simplifiedNumeratorText = numSum.formatLinear(),
            simplifiedDenominatorText = denSum.formatLinear(),
            conjugateText = multiplier.formatLinear(),
            alreadyRational = false,
            finalText = finalStr,
            steps = steps,
        )
    }

    private fun findTopLevelDivision(s: String): Int {
        var depth = 0
        var found = -1
        for (i in s.indices) {
            when (s[i]) {
                '(', '[' -> depth++
                ')', ']' -> depth--
                '/' -> if (depth == 0) {
                    if (found != -1) {
                        throw MathEvalException.SyntaxError("برای ابهام‌زدایی بین چند تقسیم، صورت یا مخرج را در پرانتز بگذارید.")
                    }
                    found = i
                }
            }
        }
        return found
    }

    // --- Recursive Descent Parser for Square-Root Expressions ---

    private sealed interface Tok {
        data class Num(val text: String) : Tok
        data class Op(val ch: Char) : Tok
        data object LParen : Tok
        data object RParen : Tok
        data object Sqrt : Tok
    }

    fun parseRadicalExpr(raw: String): RadicalSum {
        val norm = ExpressionNormalizer.normalize(raw).trim()
        if (norm.isEmpty()) throw MathEvalException.EmptyInput()
        val tokens = tokenize(norm)
        if (tokens.isEmpty()) throw MathEvalException.SyntaxError()
        val parser = Parser(tokens)
        val res = parser.parseAddSub()
        if (!parser.isAtEnd()) throw MathEvalException.SyntaxError()
        return res
    }

    private fun tokenize(input: String): List<Tok> {
        val out = mutableListOf<Tok>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch.isWhitespace() -> i++
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var dot = ch == '.'
                    i++
                    while (i < input.length && (input[i].isDigit() || (input[i] == '.' && !dot))) {
                        if (input[i] == '.') dot = true
                        i++
                    }
                    val numStr = input.substring(start, i)
                    if (numStr == ".") throw MathEvalException.SyntaxError()
                    out.add(Tok.Num(numStr))
                }
                ch == '√' -> {
                    out.add(Tok.Sqrt)
                    i++
                }
                ch == '∛' -> throw MathEvalException.UnsupportedError(
                    "در این بخش فقط رادیکال با فرجه ۲ (ریشه دوم) پشتیبانی می‌شود."
                )
                ch.isLetter() -> {
                    val start = i
                    while (i < input.length && input[i].isLetter()) i++
                    val word = input.substring(start, i).lowercase()
                    when (word) {
                        "sqrt" -> out.add(Tok.Sqrt)
                        "cbrt", "root" -> throw MathEvalException.UnsupportedError(
                            "در این بخش فقط رادیکال با فرجه ۲ (ریشه دوم) پشتیبانی می‌شود."
                        )
                        else -> throw MathEvalException.UnsupportedError(
                            "متغیر یا عبارت «$word» در گویا کردن مخرج پشتیبانی نمی‌شود."
                        )
                    }
                }
                ch == '(' || ch == '[' -> { out.add(Tok.LParen); i++ }
                ch == ')' || ch == ']' -> { out.add(Tok.RParen); i++ }
                ch == '+' || ch == '-' || ch == '*' || ch == '/' || ch == '^' -> {
                    out.add(Tok.Op(ch)); i++
                }
                else -> throw MathEvalException.SyntaxError("کاراکتر نامعتبر '$ch'")
            }
        }
        return out
    }

    private class Parser(private val tokens: List<Tok>) {
        private var pos = 0
        fun isAtEnd(): Boolean = pos >= tokens.size
        private fun peek(): Tok? = tokens.getOrNull(pos)
        private fun consume(): Tok = tokens[pos++]

        fun parseAddSub(): RadicalSum {
            var left = parseMulDiv()
            while (true) {
                val t = peek()
                if (t is Tok.Op && (t.ch == '+' || t.ch == '-')) {
                    consume()
                    val right = parseMulDiv()
                    left = if (t.ch == '+') left + right else left - right
                } else break
            }
            return left
        }

        private fun parseMulDiv(): RadicalSum {
            var left = parseUnary()
            while (true) {
                val t = peek()
                when {
                    t is Tok.Op && (t.ch == '*' || t.ch == '/') -> {
                        consume()
                        val right = parseUnary()
                        left = if (t.ch == '*') left * right else divideRadicalSums(left, right)
                    }
                    t is Tok.LParen || t is Tok.Sqrt -> {
                        val right = parseUnary()
                        left *= right
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseUnary(): RadicalSum {
            val t = peek()
            if (t is Tok.Op && (t.ch == '+' || t.ch == '-')) {
                consume()
                val inner = parseUnary()
                return if (t.ch == '-') -inner else inner
            }
            return parsePower()
        }

        private fun parsePower(): RadicalSum {
            val base = parsePrimary()
            val t = peek()
            if (t is Tok.Op && t.ch == '^') {
                consume()
                val exp = parseUnary()
                if (!exp.isRational || !exp.rational.isInteger) {
                    throw MathEvalException.UnsupportedError("فقط توان‌های صحیح در این بخش پشتیبانی می‌شوند.")
                }
                val n = exp.rational.num.toIntOrNull()
                    ?: throw MathEvalException.UnsupportedError("توان خیلی بزرگ است.")
                if (abs(n) > 20) throw MathEvalException.UnsupportedError("توان خیلی بزرگ است.")
                return powRadicalSum(base, n)
            }
            return base
        }

        private fun parsePrimary(): RadicalSum {
            val t = peek() ?: throw MathEvalException.SyntaxError()
            return when (t) {
                is Tok.Num -> {
                    consume()
                    RadicalSum.ofRational(BigRational.parseDecimal(t.text))
                }
                is Tok.Sqrt -> {
                    consume()
                    val inner = if (peek() is Tok.LParen) {
                        consume()
                        val v = parseAddSub()
                        if (peek() !is Tok.RParen) throw MathEvalException.SyntaxError("پرانتز بسته نشده است.")
                        consume()
                        v
                    } else parseUnary()
                    if (!inner.isRational) {
                        throw MathEvalException.UnsupportedError("رادیکال تو در تو با ریشه غیرگویا پشتیبانی نمی‌شود.")
                    }
                    RadicalSum.ofSqrt(inner.rational)
                }
                is Tok.LParen -> {
                    consume()
                    val v = parseAddSub()
                    if (peek() !is Tok.RParen) throw MathEvalException.SyntaxError("پرانتز بسته نشده است.")
                    consume()
                    v
                }
                else -> throw MathEvalException.SyntaxError()
            }
        }

        private fun powRadicalSum(base: RadicalSum, exp: Int): RadicalSum {
            if (exp == 0) {
                if (base.isZero) return RadicalSum.ONE
                return RadicalSum.ONE
            }
            if (exp < 0) {
                val pos = powRadicalSum(base, -exp)
                return divideRadicalSums(RadicalSum.ONE, pos)
            }
            var res = RadicalSum.ONE
            var cur = base
            var e = exp
            while (e > 0) {
                if ((e and 1) == 1) res *= cur
                e = e shr 1
                if (e > 0) cur *= cur
            }
            return res
        }

        private fun divideRadicalSums(a: RadicalSum, b: RadicalSum): RadicalSum {
            if (b.isZero) throw MathEvalException.DivisionByZero()
            if (b.isRational) return a.scale(BigRational.ONE / b.rational)
            val mult = when {
                b.rational.isZero && b.terms.size == 1 ->
                    RadicalSum(terms = mapOf(b.terms.keys.first() to BigRational.ONE))
                !b.rational.isZero && b.terms.size == 1 -> {
                    val (rad, coeff) = b.terms.entries.first()
                    RadicalSum(rational = b.rational, terms = mapOf(rad to -coeff))
                }
                b.rational.isZero && b.terms.size == 2 -> {
                    val entries = b.terms.entries.sortedBy { it.key }
                    RadicalSum(terms = mapOf(entries[0].key to entries[0].value, entries[1].key to -entries[1].value))
                }
                else -> throw MathEvalException.UnsupportedError(
                    "تقسیم بر عبارت رادیکالی پیچیده در صورت یا مخرج پشتیبانی نمی‌شود."
                )
            }
            val newDen = b * mult
            return (a * mult).scale(BigRational.ONE / newDen.rational)
        }
    }

    private fun buildAlreadyRationalSteps(
        origFracDisplay: String,
        numSum: RadicalSum,
        denSum: RadicalSum,
        resultSum: RadicalSum,
        finalStr: String,
    ): List<AlgebraSolutionStep> = listOf(
        AlgebraSolutionStep(
            description = "بررسی کسر اولیه و ساده‌سازی رادیکال‌ها",
            mathExpression = origFracDisplay,
        ),
        AlgebraSolutionStep(
            description = "مخرج کسر (${denSum.formatLinear()}) از قبل یک عدد گویا است و نیازی به گویا کردن ندارد.",
            mathExpression = denSum.formatLinear(),
        ),
        AlgebraSolutionStep(
            description = "تقسیم و ساده‌سازی صورت بر مخرج برای رسیدن به پاسخ نهایی",
            mathExpression = if (numSum == resultSum) finalStr else "$origFracDisplay = $finalStr",
        ),
    )

    private fun buildRationalizationSteps(
        origFracDisplay: String,
        numSum: RadicalSum,
        denSum: RadicalSum,
        multiplier: RadicalSum,
        newNum: RadicalSum,
        newDen: RadicalSum,
        finalStr: String,
    ): List<AlgebraSolutionStep> {
        val isSingleRadical = denSum.rational.isZero && denSum.terms.size == 1
        val multDisplay = multiplier.formatLinear()
        val multGrouped = multiplier.formatGroupedIfNeeded()
        val numGrouped = numSum.formatGroupedIfNeeded()
        val denGrouped = denSum.formatGroupedIfNeeded()

        return listOf(
            AlgebraSolutionStep(
                description = "نوشتن کسر اولیه و ساده‌سازی رادیکال‌های صورت و مخرج در صورت نیاز",
                mathExpression = origFracDisplay,
            ),
            AlgebraSolutionStep(
                description = if (isSingleRadical) {
                    "انتخاب عامل گویاکننده ($multDisplay) برای تبدیل رادیکال مخرج به عدد گویا"
                } else {
                    "انتخاب مزدوج مخرج ($multDisplay) برای استفاده از اتحاد مزدوج (a - b)(a + b) = a² - b²"
                },
                mathExpression = multDisplay,
            ),
            AlgebraSolutionStep(
                description = "ضرب صورت و مخرج کسر در عامل گویاکننده",
                mathExpression = "($numGrouped × $multGrouped) / ($denGrouped × $multGrouped)",
            ),
            AlgebraSolutionStep(
                description = if (isSingleRadical) {
                    "ساده‌سازی مخرج با محاسبه ضرب رادیکال"
                } else {
                    "ساده‌سازی مخرج با اتحاد مزدوج (حذف کامل رادیکال‌ها از مخرج)"
                },
                mathExpression = "$denGrouped × $multGrouped = ${newDen.formatLinear()}",
            ),
            AlgebraSolutionStep(
                description = "بسط و ساده‌سازی صورت کسر",
                mathExpression = "$numGrouped × $multGrouped = ${newNum.formatLinear()}",
            ),
            AlgebraSolutionStep(
                description = "تقسیم بر عامل مشترک و نوشتن کسر گویاشده نهایی",
                mathExpression = finalStr,
            ),
        )
    }
}
