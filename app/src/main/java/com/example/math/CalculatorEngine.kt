package com.example.math

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

enum class CalcDisplayMode {
    FRACTION,
    DECIMAL,
    SCIENTIFIC,
}

data class CalculatorResult(
    val exactText: String,
    val decimalText: String,
    val scientificText: String,
    val isExactRational: Boolean,
    val shouldDefaultScientific: Boolean = false,
) {
    fun displayFor(mode: CalcDisplayMode): String = when (mode) {
        CalcDisplayMode.FRACTION -> exactText
        CalcDisplayMode.DECIMAL -> decimalText
        CalcDisplayMode.SCIENTIFIC -> scientificText
    }
}

/**
 * Exact symbolic value for Grade 9 calculator expressions:
 * Supports exact rationals, simplified square roots (a + b*sqrt(k)), exact pi multiples (a*pi + b),
 * and high-precision BigDecimal fallback when expressions combine incompatible irrationals.
 */
sealed class CalcValue {
    abstract fun toBigDecimal(): BigDecimal

    data class RationalVal(val value: BigRational) : CalcValue() {
        override fun toBigDecimal(): BigDecimal = value.toBigDecimal(16)
    }

    /** Represents rationalPart + coeff * sqrt(radicand), where radicand > 1 and square-free. */
    data class SqrtVal(
        val rationalPart: BigRational,
        val coeff: BigRational,
        val radicand: BigInteger,
    ) : CalcValue() {
        override fun toBigDecimal(): BigDecimal {
            val sqrtApprox = sqrtBigDecimal(BigDecimal(radicand), 20)
            return rationalPart.toBigDecimal(18) + coeff.toBigDecimal(18) * sqrtApprox
        }
    }

    /** Represents rationalPart + piCoeff * pi. */
    data class PiVal(
        val rationalPart: BigRational,
        val piCoeff: BigRational,
    ) : CalcValue() {
        override fun toBigDecimal(): BigDecimal {
            return rationalPart.toBigDecimal(18) + piCoeff.toBigDecimal(18) * PI_BD
        }
    }

    data class DecimalVal(val value: BigDecimal) : CalcValue() {
        override fun toBigDecimal(): BigDecimal = value
    }

    companion object {
        val PI_BD = BigDecimal("3.14159265358979323846")

        fun sqrtBigDecimal(value: BigDecimal, scale: Int = 20): BigDecimal {
            if (value.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
            var x = BigDecimal(sqrt(value.toDouble()))
            if (x.compareTo(BigDecimal.ZERO) == 0) x = BigDecimal.ONE
            val two = BigDecimal(2)
            val mc = MathContext(scale + 6, RoundingMode.HALF_UP)
            for (i in 0 until 12) {
                x = x.add(value.divide(x, mc), mc).divide(two, mc)
            }
            return x.setScale(scale, RoundingMode.HALF_UP)
        }
    }
}

object CalculatorEngine {

    private sealed interface Token {
        data class Num(val text: String) : Token
        data class Ident(val name: String) : Token
        data class Op(val ch: Char) : Token
        data object LParen : Token
        data object RParen : Token
        data object Bar : Token
        data object Comma : Token
        data object Sqrt : Token
        data object Cbrt : Token
    }

    fun evaluate(rawInput: String): CalculatorResult {
        val normalized = ExpressionNormalizer.normalize(rawInput).trim()
        if (normalized.isEmpty()) throw MathEvalException.EmptyInput()
        // Support trailing '=' if student typed it
        val exprStr = if (normalized.endsWith("=")) normalized.dropLast(1).trim() else normalized
        if (exprStr.isEmpty()) throw MathEvalException.EmptyInput()

        val tokens = tokenize(exprStr)
        val parser = Parser(tokens)
        val value = parser.parseExpression()
        if (!parser.isAtEnd()) {
            throw MathEvalException.SyntaxError()
        }
        return formatResult(value)
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch.isWhitespace() -> i++
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var seenDot = ch == '.'
                    i++
                    while (i < input.length) {
                        val c = input[i]
                        if (c.isDigit()) {
                            i++
                        } else if (c == '.' && !seenDot) {
                            seenDot = true
                            i++
                        } else {
                            break
                        }
                    }
                    // Handle scientific E notation e.g. 1.25E5 or 1.25e-4
                    if (i < input.length && (input[i] == 'E' || input[i] == 'e')) {
                        val nextIdx = i + 1
                        if (nextIdx < input.length && (input[nextIdx].isDigit() ||
                                    ((input[nextIdx] == '+' || input[nextIdx] == '-') &&
                                            nextIdx + 1 < input.length && input[nextIdx + 1].isDigit()))
                        ) {
                            i++ // consume E
                            if (input[i] == '+' || input[i] == '-') i++
                            while (i < input.length && input[i].isDigit()) i++
                        }
                    }
                    val numStr = input.substring(start, i)
                    if (numStr == ".") throw MathEvalException.SyntaxError()
                    tokens.add(Token.Num(numStr))
                }
                ch == 'π' -> {
                    tokens.add(Token.Ident("pi"))
                    i++
                }
                ch == '√' -> {
                    tokens.add(Token.Sqrt)
                    i++
                }
                ch == '∛' -> {
                    tokens.add(Token.Cbrt)
                    i++
                }
                ch.isLetter() -> {
                    val start = i
                    while (i < input.length && input[i].isLetter()) i++
                    val name = input.substring(start, i).lowercase()
                    when (name) {
                        "sqrt" -> tokens.add(Token.Sqrt)
                        "cbrt" -> tokens.add(Token.Cbrt)
                        else -> tokens.add(Token.Ident(name))
                    }
                }
                ch == '(' || ch == '[' -> {
                    tokens.add(Token.LParen)
                    i++
                }
                ch == ')' || ch == ']' -> {
                    tokens.add(Token.RParen)
                    i++
                }
                ch == '|' -> {
                    tokens.add(Token.Bar)
                    i++
                }
                ch == ',' -> {
                    tokens.add(Token.Comma)
                    i++
                }
                ch == '+' || ch == '-' || ch == '*' || ch == '/' || ch == '^' -> {
                    tokens.add(Token.Op(ch))
                    i++
                }
                else -> throw MathEvalException.SyntaxError("کاراکتر ناشناخته '$ch'")
            }
        }
        return tokens
    }

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0
        private var absDepth = 0

        fun isAtEnd(): Boolean = pos >= tokens.size
        private fun peek(): Token? = tokens.getOrNull(pos)
        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): CalcValue = parseAddSub()

        private fun parseAddSub(): CalcValue {
            var left = parseMulDiv()
            while (true) {
                val t = peek()
                if (t is Token.Op && (t.ch == '+' || t.ch == '-')) {
                    consume()
                    val right = parseMulDiv()
                    left = if (t.ch == '+') addValues(left, right) else subValues(left, right)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseMulDiv(): CalcValue {
            var left = parseUnary()
            while (true) {
                val t = peek()
                when {
                    t is Token.Op && (t.ch == '*' || t.ch == '/') -> {
                        consume()
                        val right = parseUnary()
                        left = if (t.ch == '*') mulValues(left, right) else divValues(left, right)
                    }
                    canStartImplicitMul(t) -> {
                        val right = parseUnary()
                        left = mulValues(left, right)
                    }
                    else -> break
                }
            }
            return left
        }

        private fun canStartImplicitMul(t: Token?): Boolean = when (t) {
            is Token.LParen, is Token.Ident, is Token.Sqrt, is Token.Cbrt -> true
            is Token.Bar -> absDepth == 0
            else -> false
        }

        private fun parseUnary(): CalcValue {
            val t = peek()
            if (t is Token.Op && (t.ch == '+' || t.ch == '-')) {
                consume()
                val operand = parseUnary()
                return if (t.ch == '-') negValue(operand) else operand
            }
            return parsePower()
        }

        private fun parsePower(): CalcValue {
            val base = parsePrimary()
            val t = peek()
            if (t is Token.Op && t.ch == '^') {
                consume()
                val exp = parseUnary()
                return powValues(base, exp)
            }
            return base
        }

        private fun parsePrimary(): CalcValue {
            val t = peek() ?: throw MathEvalException.SyntaxError()
            return when (t) {
                is Token.Num -> {
                    consume()
                    CalcValue.RationalVal(BigRational.parseDecimal(t.text))
                }
                is Token.Ident -> {
                    consume()
                    when (t.name) {
                        "pi" -> CalcValue.PiVal(BigRational.ZERO, BigRational.ONE)
                        "e" -> CalcValue.DecimalVal(BigDecimal("2.71828182845904523536"))
                        "abs" -> {
                            expectLParen()
                            val inner = parseExpression()
                            expectRParen()
                            absValue(inner)
                        }
                        "root" -> {
                            expectLParen()
                            val nVal = parseExpression()
                            if (peek() !is Token.Comma) throw MathEvalException.SyntaxError()
                            consume()
                            val xVal = parseExpression()
                            expectRParen()
                            nthRootValue(nVal, xVal)
                        }
                        else -> throw MathEvalException.UnsupportedError("شناسه '${t.name}' در ماشین‌حساب پشتیبانی نمی‌شود.")
                    }
                }
                is Token.Sqrt -> {
                    consume()
                    val inner = if (peek() is Token.LParen) {
                        consume()
                        val v = parseExpression()
                        expectRParen()
                        v
                    } else {
                        parseUnary()
                    }
                    sqrtValue(inner)
                }
                is Token.Cbrt -> {
                    consume()
                    val inner = if (peek() is Token.LParen) {
                        consume()
                        val v = parseExpression()
                        expectRParen()
                        v
                    } else {
                        parseUnary()
                    }
                    nthRootValue(CalcValue.RationalVal(BigRational.of(3)), inner)
                }
                is Token.LParen -> {
                    consume()
                    val v = parseExpression()
                    expectRParen()
                    v
                }
                is Token.Bar -> {
                    consume()
                    absDepth++
                    val v = parseExpression()
                    if (peek() !is Token.Bar) throw MathEvalException.SyntaxError("علامت قدرمطلق بسته نشده است.")
                    consume()
                    absDepth--
                    absValue(v)
                }
                else -> throw MathEvalException.SyntaxError()
            }
        }

        private fun expectLParen() {
            if (peek() !is Token.LParen) throw MathEvalException.SyntaxError()
            consume()
        }

        private fun expectRParen() {
            if (peek() !is Token.RParen) throw MathEvalException.SyntaxError("پرانتز بسته نشده است.")
            consume()
        }
    }

    private fun negValue(v: CalcValue): CalcValue = when (v) {
        is CalcValue.RationalVal -> CalcValue.RationalVal(-v.value)
        is CalcValue.SqrtVal -> CalcValue.SqrtVal(-v.rationalPart, -v.coeff, v.radicand)
        is CalcValue.PiVal -> CalcValue.PiVal(-v.rationalPart, -v.piCoeff)
        is CalcValue.DecimalVal -> CalcValue.DecimalVal(v.value.negate())
    }

    private fun absValue(v: CalcValue): CalcValue = when (v) {
        is CalcValue.RationalVal -> CalcValue.RationalVal(v.value.abs())
        is CalcValue.SqrtVal -> if (v.toBigDecimal() < BigDecimal.ZERO) negValue(v) else v
        is CalcValue.PiVal -> if (v.toBigDecimal() < BigDecimal.ZERO) negValue(v) else v
        is CalcValue.DecimalVal -> CalcValue.DecimalVal(v.value.abs())
    }

    private fun addValues(a: CalcValue, b: CalcValue): CalcValue {
        return when {
            a is CalcValue.RationalVal && b is CalcValue.RationalVal ->
                CalcValue.RationalVal(a.value + b.value)
            a is CalcValue.RationalVal && b is CalcValue.SqrtVal ->
                CalcValue.SqrtVal(a.value + b.rationalPart, b.coeff, b.radicand)
            a is CalcValue.SqrtVal && b is CalcValue.RationalVal ->
                CalcValue.SqrtVal(a.rationalPart + b.value, a.coeff, a.radicand)
            a is CalcValue.SqrtVal && b is CalcValue.SqrtVal && a.radicand == b.radicand -> {
                val sumCoeff = a.coeff + b.coeff
                val sumRat = a.rationalPart + b.rationalPart
                if (sumCoeff.isZero) CalcValue.RationalVal(sumRat)
                else CalcValue.SqrtVal(sumRat, sumCoeff, a.radicand)
            }
            a is CalcValue.RationalVal && b is CalcValue.PiVal ->
                CalcValue.PiVal(a.value + b.rationalPart, b.piCoeff)
            a is CalcValue.PiVal && b is CalcValue.RationalVal ->
                CalcValue.PiVal(a.rationalPart + b.value, a.piCoeff)
            a is CalcValue.PiVal && b is CalcValue.PiVal -> {
                val sumPi = a.piCoeff + b.piCoeff
                val sumRat = a.rationalPart + b.rationalPart
                if (sumPi.isZero) CalcValue.RationalVal(sumRat)
                else CalcValue.PiVal(sumRat, sumPi)
            }
            else -> CalcValue.DecimalVal(a.toBigDecimal() + b.toBigDecimal())
        }
    }

    private fun subValues(a: CalcValue, b: CalcValue): CalcValue = addValues(a, negValue(b))

    private fun mulValues(a: CalcValue, b: CalcValue): CalcValue {
        return when {
            a is CalcValue.RationalVal && b is CalcValue.RationalVal ->
                CalcValue.RationalVal(a.value * b.value)
            a is CalcValue.RationalVal && a.value.isZero -> CalcValue.RationalVal(BigRational.ZERO)
            b is CalcValue.RationalVal && b.value.isZero -> CalcValue.RationalVal(BigRational.ZERO)
            a is CalcValue.RationalVal && b is CalcValue.SqrtVal ->
                CalcValue.SqrtVal(a.value * b.rationalPart, a.value * b.coeff, b.radicand)
            a is CalcValue.SqrtVal && b is CalcValue.RationalVal ->
                CalcValue.SqrtVal(a.rationalPart * b.value, a.coeff * b.value, a.radicand)
            a is CalcValue.SqrtVal && b is CalcValue.SqrtVal && a.radicand == b.radicand -> {
                val r = BigRational.of(a.radicand)
                val rat = a.rationalPart * b.rationalPart + a.coeff * b.coeff * r
                val radCoeff = a.rationalPart * b.coeff + b.rationalPart * a.coeff
                if (radCoeff.isZero) CalcValue.RationalVal(rat)
                else CalcValue.SqrtVal(rat, radCoeff, a.radicand)
            }
            a is CalcValue.SqrtVal && b is CalcValue.SqrtVal &&
                a.rationalPart.isZero && b.rationalPart.isZero -> {
                val inner = a.radicand * b.radicand
                val simplified = BigRational.simplifySqrt(BigRational.of(inner))
                if (simplified != null) {
                    val coeff = a.coeff * b.coeff * simplified.first
                    if (simplified.second == BigInteger.ONE) CalcValue.RationalVal(coeff)
                    else CalcValue.SqrtVal(BigRational.ZERO, coeff, simplified.second)
                } else {
                    CalcValue.DecimalVal(a.toBigDecimal() * b.toBigDecimal())
                }
            }
            a is CalcValue.RationalVal && b is CalcValue.PiVal ->
                CalcValue.PiVal(a.value * b.rationalPart, a.value * b.piCoeff)
            a is CalcValue.PiVal && b is CalcValue.RationalVal ->
                CalcValue.PiVal(a.rationalPart * b.value, a.piCoeff * b.value)
            else -> CalcValue.DecimalVal(a.toBigDecimal() * b.toBigDecimal())
        }
    }

    private fun divValues(a: CalcValue, b: CalcValue): CalcValue {
        val bBd = b.toBigDecimal()
        if (bBd.compareTo(BigDecimal.ZERO) == 0) throw MathEvalException.DivisionByZero()
        return when {
            a is CalcValue.RationalVal && b is CalcValue.RationalVal ->
                CalcValue.RationalVal(a.value / b.value)
            a is CalcValue.SqrtVal && b is CalcValue.RationalVal ->
                CalcValue.SqrtVal(a.rationalPart / b.value, a.coeff / b.value, a.radicand)
            a is CalcValue.PiVal && b is CalcValue.RationalVal ->
                CalcValue.PiVal(a.rationalPart / b.value, a.piCoeff / b.value)
            b is CalcValue.SqrtVal && b.rationalPart.isZero &&
                (a is CalcValue.RationalVal || (a is CalcValue.SqrtVal && a.rationalPart.isZero)) -> {
                val conj = CalcValue.SqrtVal(BigRational.ZERO, BigRational.ONE, b.radicand)
                val newNum = mulValues(a, conj)
                val newDen = b.coeff * BigRational.of(b.radicand)
                divValues(newNum, CalcValue.RationalVal(newDen))
            }
            b is CalcValue.SqrtVal && !b.rationalPart.isZero &&
                (a is CalcValue.RationalVal || (a is CalcValue.SqrtVal && a.radicand == b.radicand)) -> {
                val r = BigRational.of(b.radicand)
                val norm = b.rationalPart * b.rationalPart - b.coeff * b.coeff * r
                if (norm.isZero) throw MathEvalException.DivisionByZero()
                val conj = CalcValue.SqrtVal(b.rationalPart, -b.coeff, b.radicand)
                val newNum = mulValues(a, conj)
                divValues(newNum, CalcValue.RationalVal(norm))
            }
            else -> CalcValue.DecimalVal(
                a.toBigDecimal().divide(bBd, 16, RoundingMode.HALF_UP)
            )
        }
    }

    private fun powValues(base: CalcValue, exp: CalcValue): CalcValue {
        if (exp is CalcValue.RationalVal) {
            val rExp = exp.value
            if (rExp.isInteger) {
                val intExp = rExp.num.toIntOrNull()
                if (intExp != null && abs(intExp) <= 1000) {
                    if (base is CalcValue.RationalVal) {
                        return CalcValue.RationalVal(base.value.pow(intExp))
                    }
                    if (base is CalcValue.SqrtVal && base.rationalPart.isZero) {
                        val coeffPow = base.coeff.pow(intExp)
                        return if (intExp % 2 == 0) {
                            val radPow = BigRational.of(base.radicand).pow(intExp / 2)
                            CalcValue.RationalVal(coeffPow * radPow)
                        } else {
                            val radPow = BigRational.of(base.radicand).pow((intExp - 1) / 2)
                            CalcValue.SqrtVal(BigRational.ZERO, coeffPow * radPow, base.radicand)
                        }
                    }
                    if (base is CalcValue.SqrtVal && abs(intExp) <= 30) {
                        if (intExp == 0) return CalcValue.RationalVal(BigRational.ONE)
                        var acc: CalcValue = CalcValue.RationalVal(BigRational.ONE)
                        var cur: CalcValue = base
                        var e = abs(intExp)
                        while (e > 0) {
                            if ((e and 1) == 1) acc = mulValues(acc, cur)
                            e = e shr 1
                            if (e > 0) cur = mulValues(cur, cur)
                        }
                        return if (intExp < 0) divValues(CalcValue.RationalVal(BigRational.ONE), acc) else acc
                    }
                }
            } else if (base is CalcValue.RationalVal && rExp.den <= BigInteger.valueOf(12)) {
                val rootN = rExp.den.toInt()
                val powM = rExp.num.toIntOrNull()
                if (powM != null && abs(powM) <= 50) {
                    val rooted = nthRootRational(rootN, base.value)
                    if (rooted is CalcValue.RationalVal) {
                        return CalcValue.RationalVal(rooted.value.pow(powM))
                    }
                }
            }
        }
        val bVal = base.toBigDecimal().toDouble()
        val eVal = exp.toBigDecimal().toDouble()
        if (bVal < 0 && exp is CalcValue.RationalVal && !exp.value.isInteger) {
            throw MathEvalException.DomainError("توان کسری عدد منفی در اعداد حقیقی تعریف نشده است.")
        }
        val res = bVal.pow(eVal)
        if (res.isNaN() || res.isInfinite()) {
            throw MathEvalException.DomainError("نتیجه خارج از محدوده قابل محاسبه است.")
        }
        return CalcValue.DecimalVal(BigDecimal.valueOf(res))
    }

    private fun sqrtValue(v: CalcValue): CalcValue {
        if (v is CalcValue.RationalVal) {
            if (v.value.signum < 0) {
                throw MathEvalException.DomainError("ریشه دوم عدد منفی در اعداد حقیقی تعریف نشده است.")
            }
            val simplified = BigRational.simplifySqrt(v.value)
            if (simplified != null) {
                val (coeff, rad) = simplified
                return if (rad == BigInteger.ONE) {
                    CalcValue.RationalVal(coeff)
                } else {
                    CalcValue.SqrtVal(BigRational.ZERO, coeff, rad)
                }
            }
        }
        val bd = v.toBigDecimal()
        if (bd < BigDecimal.ZERO) {
            throw MathEvalException.DomainError("ریشه دوم عدد منفی در اعداد حقیقی تعریف نشده است.")
        }
        return CalcValue.DecimalVal(CalcValue.sqrtBigDecimal(bd, 16))
    }

    private fun nthRootValue(nVal: CalcValue, xVal: CalcValue): CalcValue {
        if (nVal !is CalcValue.RationalVal || !nVal.value.isInteger || nVal.value.signum <= 0) {
            throw MathEvalException.DomainError("فرجه ریشه باید یک عدد طبیعی بزرگ‌تر از صفر باشد.")
        }
        val n = nVal.value.num.toIntOrNull() ?: throw MathEvalException.DomainError()
        if (xVal is CalcValue.RationalVal) {
            return nthRootRational(n, xVal.value)
        }
        val bd = xVal.toBigDecimal()
        if (bd < BigDecimal.ZERO && n % 2 == 0) {
            throw MathEvalException.DomainError("ریشه زوج عدد منفی در اعداد حقیقی تعریف نشده است.")
        }
        val d = bd.toDouble()
        val res = if (d < 0) -((-d).pow(1.0 / n)) else d.pow(1.0 / n)
        if (res.isNaN() || res.isInfinite()) throw MathEvalException.DomainError()
        return CalcValue.DecimalVal(BigDecimal.valueOf(res))
    }

    private fun nthRootRational(n: Int, value: BigRational): CalcValue {
        if (n == 2) return sqrtValue(CalcValue.RationalVal(value))
        if (value.signum < 0 && n % 2 == 0) {
            throw MathEvalException.DomainError("ریشه زوج عدد منفی در اعداد حقیقی تعریف نشده است.")
        }
        val numRoot = BigRational.exactIntRoot(value.num, n)
        val denRoot = BigRational.exactIntRoot(value.den, n)
        if (numRoot != null && denRoot != null) {
            return CalcValue.RationalVal(BigRational.of(numRoot, denRoot))
        }
        val d = value.toDouble()
        val res = if (d < 0) -((-d).pow(1.0 / n)) else d.pow(1.0 / n)
        return CalcValue.DecimalVal(BigDecimal.valueOf(res))
    }

    private fun formatResult(value: CalcValue): CalculatorResult {
        return when (value) {
            is CalcValue.RationalVal -> {
                val r = value.value
                val absBd = r.toBigDecimal(16).abs()
                val shouldSci = !r.isZero && (absBd >= BigDecimal("1000000000") || absBd < BigDecimal("0.0001"))
                CalculatorResult(
                    exactText = r.toExactString(),
                    decimalText = r.toDecimalString(10),
                    scientificText = r.toScientificString(10),
                    isExactRational = true,
                    shouldDefaultScientific = shouldSci,
                )
            }
            is CalcValue.SqrtVal -> {
                val exact = formatSqrtExact(value)
                val bd = value.toBigDecimal()
                CalculatorResult(
                    exactText = exact,
                    decimalText = BigRational.formatBigDecimalClean(bd, 10),
                    scientificText = BigRational.formatBigDecimalScientific(bd, 10),
                    isExactRational = false,
                )
            }
            is CalcValue.PiVal -> {
                val exact = formatPiExact(value)
                val bd = value.toBigDecimal()
                CalculatorResult(
                    exactText = exact,
                    decimalText = BigRational.formatBigDecimalClean(bd, 10),
                    scientificText = BigRational.formatBigDecimalScientific(bd, 10),
                    isExactRational = false,
                )
            }
            is CalcValue.DecimalVal -> {
                val clean = BigRational.formatBigDecimalClean(value.value, 10)
                val sci = BigRational.formatBigDecimalScientific(value.value, 10)
                val absBd = value.value.abs()
                val shouldSci = absBd.compareTo(BigDecimal.ZERO) != 0 &&
                    (absBd >= BigDecimal("1000000000") || absBd < BigDecimal("0.0001"))
                CalculatorResult(
                    exactText = clean,
                    decimalText = clean,
                    scientificText = sci,
                    isExactRational = false,
                    shouldDefaultScientific = shouldSci,
                )
            }
        }
    }

    private fun formatSqrtExact(v: CalcValue.SqrtVal): String {
        val coeff = v.coeff
        val sqrtPart = when {
            coeff.isOne -> "√${v.radicand}"
            coeff == BigRational.MINUS_ONE -> "-√${v.radicand}"
            coeff.isInteger -> "${coeff.num}√${v.radicand}"
            else -> "(${coeff.toExactString()})√${v.radicand}"
        }
        return if (v.rationalPart.isZero) {
            sqrtPart
        } else {
            val ratStr = v.rationalPart.toExactString()
            if (coeff.signum > 0) "$ratStr + $sqrtPart"
            else "$ratStr - ${sqrtPart.removePrefix("-")}"
        }
    }

    private fun formatPiExact(v: CalcValue.PiVal): String {
        val c = v.piCoeff
        val piPart = when {
            c.isOne -> "π"
            c == BigRational.MINUS_ONE -> "-π"
            c.isInteger -> "${c.num}π"
            c.num == BigInteger.ONE -> "π/${c.den}"
            c.num == BigInteger.valueOf(-1) -> "-π/${c.den}"
            else -> "${c.num}π/${c.den}"
        }
        return if (v.rationalPart.isZero) {
            piPart
        } else {
            val ratStr = v.rationalPart.toExactString()
            if (c.signum > 0) "$ratStr + $piPart"
            else "$ratStr - ${piPart.removePrefix("-")}"
        }
    }
}
