package com.example.math

import java.math.BigInteger
import java.util.TreeMap
import kotlin.math.abs

/**
 * Single deterministic step in a Grade 9 Persian algebraic solution.
 */
data class AlgebraSolutionStep(
    val description: String,
    val mathExpression: String? = null,
)

/**
 * Rich symbolic AST supporting polynomials (any degree), fractions with variable denominators,
 * parentheses, absolute values, and exact rational constants.
 */
sealed class SymExpr {
    data class Const(val value: BigRational) : SymExpr()
    data class Var(val name: String) : SymExpr()
    data class Add(val left: SymExpr, val right: SymExpr) : SymExpr()
    data class Sub(val left: SymExpr, val right: SymExpr) : SymExpr()
    data class Mul(val left: SymExpr, val right: SymExpr) : SymExpr()
    data class Div(val left: SymExpr, val right: SymExpr) : SymExpr()
    data class Pow(val base: SymExpr, val exponent: Int) : SymExpr()
    data class Neg(val inner: SymExpr) : SymExpr()
    data class Abs(val inner: SymExpr) : SymExpr()

    fun collectVariables(out: MutableSet<String>) {
        when (this) {
            is Const -> {}
            is Var -> out.add(name)
            is Add -> { left.collectVariables(out); right.collectVariables(out) }
            is Sub -> { left.collectVariables(out); right.collectVariables(out) }
            is Mul -> { left.collectVariables(out); right.collectVariables(out) }
            is Div -> { left.collectVariables(out); right.collectVariables(out) }
            is Pow -> base.collectVariables(out)
            is Neg -> inner.collectVariables(out)
            is Abs -> inner.collectVariables(out)
        }
    }

    fun hasAbs(): Boolean = when (this) {
        is Abs -> true
        is Add -> left.hasAbs() || right.hasAbs()
        is Sub -> left.hasAbs() || right.hasAbs()
        is Mul -> left.hasAbs() || right.hasAbs()
        is Div -> left.hasAbs() || right.hasAbs()
        is Pow -> base.hasAbs()
        is Neg -> inner.hasAbs()
        else -> false
    }

    fun collectVariableDenominators(out: MutableList<SymExpr>) {
        when (this) {
            is Const, is Var -> {}
            is Add -> { left.collectVariableDenominators(out); right.collectVariableDenominators(out) }
            is Sub -> { left.collectVariableDenominators(out); right.collectVariableDenominators(out) }
            is Mul -> { left.collectVariableDenominators(out); right.collectVariableDenominators(out) }
            is Div -> {
                left.collectVariableDenominators(out)
                right.collectVariableDenominators(out)
                val vars = mutableSetOf<String>()
                right.collectVariables(vars)
                if (vars.isNotEmpty()) out.add(right)
            }
            is Pow -> {
                base.collectVariableDenominators(out)
                if (exponent < 0) {
                    val vars = mutableSetOf<String>()
                    base.collectVariables(vars)
                    if (vars.isNotEmpty()) out.add(base)
                }
            }
            is Neg -> inner.collectVariableDenominators(out)
            is Abs -> inner.collectVariableDenominators(out)
        }
    }

    fun hasVariableInDenominator(): Boolean {
        val list = mutableListOf<SymExpr>()
        collectVariableDenominators(list)
        return list.isNotEmpty()
    }

    fun evaluateAt(varValues: Map<String, BigRational>): BigRational = when (this) {
        is Const -> value
        is Var -> varValues[name] ?: throw MathEvalException.SyntaxError("مقدار متغیر $name مشخص نشده است.")
        is Add -> left.evaluateAt(varValues) + right.evaluateAt(varValues)
        is Sub -> left.evaluateAt(varValues) - right.evaluateAt(varValues)
        is Mul -> left.evaluateAt(varValues) * right.evaluateAt(varValues)
        is Div -> {
            val d = right.evaluateAt(varValues)
            if (d.isZero) throw MathEvalException.DivisionByZero()
            left.evaluateAt(varValues) / d
        }
        is Pow -> base.evaluateAt(varValues).pow(exponent)
        is Neg -> -inner.evaluateAt(varValues)
        is Abs -> inner.evaluateAt(varValues).abs()
    }

    fun substituteAst(varValues: Map<String, BigRational>): SymExpr = when (this) {
        is Const -> this
        is Var -> varValues[name]?.let { Const(it) } ?: this
        is Add -> Add(left.substituteAst(varValues), right.substituteAst(varValues))
        is Sub -> Sub(left.substituteAst(varValues), right.substituteAst(varValues))
        is Mul -> Mul(left.substituteAst(varValues), right.substituteAst(varValues))
        is Div -> Div(left.substituteAst(varValues), right.substituteAst(varValues))
        is Pow -> Pow(base.substituteAst(varValues), exponent)
        is Neg -> Neg(inner.substituteAst(varValues))
        is Abs -> Abs(inner.substituteAst(varValues))
    }

    fun formatSubstitutedPreview(varValues: Map<String, BigRational>): String = when (this) {
        is Const -> if (value.signum < 0 || !value.isInteger) "(${value.toExactString()})" else value.toExactString()
        is Var -> {
            val v = varValues[name]
            if (v != null) {
                if (v.signum < 0 || !v.isInteger) "(${v.toExactString()})" else v.toExactString()
            } else name
        }
        is Add -> "${left.formatSubstitutedPreview(varValues)} + ${right.formatSubstitutedPreview(varValues)}"
        is Sub -> "${left.formatSubstitutedPreview(varValues)} - ${right.formatSubstitutedPreview(varValues)}"
        is Mul -> {
            val l = if (left is Add || left is Sub) "(${left.formatSubstitutedPreview(varValues)})" else left.formatSubstitutedPreview(varValues)
            val r = if (right is Add || right is Sub) "(${right.formatSubstitutedPreview(varValues)})" else right.formatSubstitutedPreview(varValues)
            "$l × $r"
        }
        is Div -> {
            val l = if (left is Add || left is Sub) "(${left.formatSubstitutedPreview(varValues)})" else left.formatSubstitutedPreview(varValues)
            val r = if (right is Add || right is Sub || right is Mul || right is Div) "(${right.formatSubstitutedPreview(varValues)})" else right.formatSubstitutedPreview(varValues)
            "$l / $r"
        }
        is Pow -> {
            val b = if (base is Add || base is Sub || base is Mul || base is Div || base is Neg) {
                "(${base.formatSubstitutedPreview(varValues)})"
            } else base.formatSubstitutedPreview(varValues)
            "$b^$exponent"
        }
        is Neg -> "-${inner.formatSubstitutedPreview(varValues)}"
        is Abs -> "|${inner.formatSubstitutedPreview(varValues)}|"
    }

    fun toAlgExprOrNull(): AlgExpr? = when (this) {
        is Const -> AlgExpr.Const(value)
        is Var -> AlgExpr.Var(name)
        is Add -> {
            val l = left.toAlgExprOrNull() ?: return null
            val r = right.toAlgExprOrNull() ?: return null
            AlgExpr.Add(l, r)
        }
        is Sub -> {
            val l = left.toAlgExprOrNull() ?: return null
            val r = right.toAlgExprOrNull() ?: return null
            AlgExpr.Sub(l, r)
        }
        is Mul -> {
            val l = left.toAlgExprOrNull() ?: return null
            val r = right.toAlgExprOrNull() ?: return null
            AlgExpr.Mul(l, r)
        }
        is Div -> {
            val l = left.toAlgExprOrNull() ?: return null
            val r = right.toAlgExprOrNull() ?: return null
            AlgExpr.Div(l, r)
        }
        is Neg -> inner.toAlgExprOrNull()?.let { AlgExpr.Neg(it) }
        is Abs -> inner.toAlgExprOrNull()?.let { AlgExpr.Abs(it) }
        is Pow -> {
            val vars = mutableSetOf<String>()
            base.collectVariables(vars)
            if (vars.isEmpty() && !base.hasAbs()) {
                AlgExpr.Const(base.evaluateAt(emptyMap()).pow(exponent))
            } else if (exponent == 0) {
                AlgExpr.Const(BigRational.ONE)
            } else if (exponent == 1) {
                base.toAlgExprOrNull()
            } else {
                null
            }
        }
    }
}

object SymExprParser {
    private sealed interface Tok {
        data class Num(val text: String) : Tok
        data class Ident(val text: String) : Tok
        data class Op(val ch: Char) : Tok
        data object LParen : Tok
        data object RParen : Tok
        data object Bar : Tok
        data object Sqrt : Tok
    }

    fun parseExpression(raw: String): SymExpr {
        val tokens = tokenize(ExpressionNormalizer.normalize(raw))
        if (tokens.isEmpty()) throw MathEvalException.SyntaxError()
        val p = Parser(tokens)
        val res = p.parseAddSub()
        if (!p.isAtEnd()) throw MathEvalException.SyntaxError()
        return res
    }

    data class ComparisonSegment(
        val left: SymExpr,
        val op: CompareOp,
        val right: SymExpr,
    )

    fun hasTopLevelComparison(raw: String): Boolean {
        val norm = ExpressionNormalizer.normalize(raw)
        var depth = 0
        for (ch in norm) {
            when (ch) {
                '(', '[' -> depth++
                ')', ']' -> depth--
                '=', '<', '>' -> if (depth == 0) return true
            }
        }
        return false
    }

    fun parseComparisonChain(raw: String): List<ComparisonSegment> {
        val norm = ExpressionNormalizer.normalize(raw).trim()
        if (norm.isEmpty()) throw MathEvalException.EmptyInput()
        val segments = mutableListOf<String>()
        val ops = mutableListOf<CompareOp>()
        var parenDepth = 0
        var lastStart = 0
        var i = 0
        while (i < norm.length) {
            val ch = norm[i]
            when {
                ch == '(' || ch == '[' -> { parenDepth++; i++ }
                ch == ')' || ch == ']' -> { parenDepth--; i++ }
                parenDepth == 0 && i + 1 < norm.length && norm.substring(i, i + 2) == "<=" -> {
                    segments.add(norm.substring(lastStart, i)); ops.add(CompareOp.LE); i += 2; lastStart = i
                }
                parenDepth == 0 && i + 1 < norm.length && norm.substring(i, i + 2) == ">=" -> {
                    segments.add(norm.substring(lastStart, i)); ops.add(CompareOp.GE); i += 2; lastStart = i
                }
                parenDepth == 0 && i + 1 < norm.length && norm.substring(i, i + 2) == "!=" -> {
                    segments.add(norm.substring(lastStart, i)); ops.add(CompareOp.NEQ); i += 2; lastStart = i
                }
                parenDepth == 0 && ch == '=' -> {
                    segments.add(norm.substring(lastStart, i)); ops.add(CompareOp.EQ); i++; lastStart = i
                }
                parenDepth == 0 && ch == '<' -> {
                    segments.add(norm.substring(lastStart, i)); ops.add(CompareOp.LT); i++; lastStart = i
                }
                parenDepth == 0 && ch == '>' -> {
                    segments.add(norm.substring(lastStart, i)); ops.add(CompareOp.GT); i++; lastStart = i
                }
                else -> i++
            }
        }
        segments.add(norm.substring(lastStart))
        if (ops.isEmpty()) throw MathEvalException.SyntaxError("علامت تساوی (=) یافت نشد.")
        if (segments.any { it.trim().isEmpty() }) {
            throw MathEvalException.SyntaxError("دو طرف رابطه ریاضی باید کامل باشد.")
        }
        val exprs = segments.map { parseExpression(it) }
        return ops.mapIndexed { idx, op -> ComparisonSegment(exprs[idx], op, exprs[idx + 1]) }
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
                ch == '√' -> { out.add(Tok.Sqrt); i++ }
                ch.isLetter() -> {
                    val start = i
                    while (i < input.length && input[i].isLetter()) i++
                    val word = input.substring(start, i)
                    if (word.equals("sqrt", ignoreCase = true)) {
                        out.add(Tok.Sqrt)
                    } else {
                        for (c in word) {
                            out.add(Tok.Ident(c.toString()))
                        }
                    }
                }
                ch == '(' || ch == '[' -> { out.add(Tok.LParen); i++ }
                ch == ')' || ch == ']' -> { out.add(Tok.RParen); i++ }
                ch == '|' -> { out.add(Tok.Bar); i++ }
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
        private var absDepth = 0
        fun isAtEnd(): Boolean = pos >= tokens.size
        private fun peek(): Tok? = tokens.getOrNull(pos)
        private fun consume(): Tok = tokens[pos++]

        fun parseAddSub(): SymExpr {
            var left = parseMulDiv()
            while (true) {
                val t = peek()
                if (t is Tok.Op && (t.ch == '+' || t.ch == '-')) {
                    consume()
                    val right = parseMulDiv()
                    left = if (t.ch == '+') SymExpr.Add(left, right) else SymExpr.Sub(left, right)
                } else break
            }
            return left
        }

        private fun parseMulDiv(): SymExpr {
            var left = parseUnary()
            while (true) {
                val t = peek()
                when {
                    t is Tok.Op && (t.ch == '*' || t.ch == '/') -> {
                        consume()
                        val right = parseUnary()
                        left = if (t.ch == '*') SymExpr.Mul(left, right) else SymExpr.Div(left, right)
                    }
                    t is Tok.LParen || t is Tok.Ident || t is Tok.Sqrt || (t is Tok.Bar && absDepth == 0) -> {
                        val right = parseUnary()
                        left = SymExpr.Mul(left, right)
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseUnary(): SymExpr {
            val t = peek()
            if (t is Tok.Op && (t.ch == '+' || t.ch == '-')) {
                consume()
                val inner = parseUnary()
                return if (t.ch == '-') SymExpr.Neg(inner) else inner
            }
            return parsePower()
        }

        private fun parsePower(): SymExpr {
            val base = parsePrimary()
            val t = peek()
            if (t is Tok.Op && t.ch == '^') {
                consume()
                val exp = parseUnary()
                val expVars = mutableSetOf<String>()
                exp.collectVariables(expVars)
                if (expVars.isNotEmpty() || exp.hasAbs()) {
                    throw MathEvalException.UnsupportedError("توان شامل متغیر در این بخش پشتیبانی نمی‌شود.")
                }
                val expVal = exp.evaluateAt(emptyMap())
                if (!expVal.isInteger) {
                    throw MathEvalException.UnsupportedError("توان کسری با متغیر پشتیبانی نمی‌شود.")
                }
                val n = expVal.num.toIntOrNull()
                    ?: throw MathEvalException.UnsupportedError("توان خیلی بزرگ است.")
                if (abs(n) > 12) {
                    val baseVars = mutableSetOf<String>()
                    base.collectVariables(baseVars)
                    if (baseVars.isNotEmpty()) {
                        throw MathEvalException.UnsupportedError("حداکثر توان پشتیبانی‌شده برای چندجمله‌ای ۱۲ است.")
                    }
                    return SymExpr.Const(base.evaluateAt(emptyMap()).pow(n))
                }
                return SymExpr.Pow(base, n)
            }
            return base
        }

        private fun parsePrimary(): SymExpr {
            val t = peek() ?: throw MathEvalException.SyntaxError()
            return when (t) {
                is Tok.Num -> {
                    consume()
                    SymExpr.Const(BigRational.parseDecimal(t.text))
                }
                is Tok.Ident -> {
                    consume()
                    SymExpr.Var(t.text)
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
                    val vars = mutableSetOf<String>()
                    inner.collectVariables(vars)
                    if (vars.isNotEmpty()) {
                        throw MathEvalException.UnsupportedError("متغیر زیر رادیکال پشتیبانی نمی‌شود.")
                    }
                    val v = inner.evaluateAt(emptyMap())
                    val simp = BigRational.simplifySqrt(v)
                        ?: throw MathEvalException.DomainError("ریشه دوم عدد منفی در اعداد حقیقی تعریف نشده است.")
                    if (simp.second != BigInteger.ONE) {
                        throw MathEvalException.UnsupportedError("رادیکال غیرگویا در این بخش پشتیبانی نمی‌شود.")
                    }
                    SymExpr.Const(simp.first)
                }
                is Tok.LParen -> {
                    consume()
                    val v = parseAddSub()
                    if (peek() !is Tok.RParen) throw MathEvalException.SyntaxError("پرانتز بسته نشده است.")
                    consume()
                    v
                }
                is Tok.Bar -> {
                    consume()
                    absDepth++
                    val v = parseAddSub()
                    if (peek() !is Tok.Bar) throw MathEvalException.SyntaxError("علامت قدرمطلق بسته نشده است.")
                    consume()
                    absDepth--
                    SymExpr.Abs(v)
                }
                else -> throw MathEvalException.SyntaxError()
            }
        }
    }
}

private fun varSortRank(v: String): String = when (v) {
    "x" -> "0_x"
    "y" -> "1_y"
    "z" -> "2_z"
    else -> "3_$v"
}

/**
 * Canonical monomial product of variables with positive integer powers.
 */
data class Monomial(val powers: Map<String, Int>) : Comparable<Monomial> {
    val degree: Int get() = powers.values.sum()
    val isConstant: Boolean get() = powers.isEmpty()

    operator fun times(other: Monomial): Monomial {
        val merged = TreeMap<String, Int>(compareBy(::varSortRank))
        for ((k, v) in powers) if (v > 0) merged[k] = v
        for ((k, v) in other.powers) if (v > 0) merged[k] = (merged[k] ?: 0) + v
        return Monomial(merged)
    }

    fun pow(n: Int): Monomial {
        if (n == 0) return ONE
        return Monomial(powers.mapValues { it.value * n })
    }

    fun gcd(other: Monomial): Monomial {
        val common = TreeMap<String, Int>(compareBy(::varSortRank))
        for ((k, v) in powers) {
            val ov = other.powers[k] ?: 0
            val m = minOf(v, ov)
            if (m > 0) common[k] = m
        }
        return Monomial(common)
    }

    fun divideExact(divisor: Monomial): Monomial? {
        val out = TreeMap<String, Int>(compareBy(::varSortRank))
        for ((k, dv) in divisor.powers) {
            if ((powers[k] ?: 0) < dv) return null
        }
        for ((k, v) in powers) {
            val rem = v - (divisor.powers[k] ?: 0)
            if (rem > 0) out[k] = rem
        }
        return Monomial(out)
    }

    fun sqrtIfExact(): Monomial? {
        val out = TreeMap<String, Int>(compareBy(::varSortRank))
        for ((k, v) in powers) {
            if (v % 2 != 0) return null
            if (v > 0) out[k] = v / 2
        }
        return Monomial(out)
    }

    fun cbrtIfExact(): Monomial? {
        val out = TreeMap<String, Int>(compareBy(::varSortRank))
        for ((k, v) in powers) {
            if (v % 3 != 0) return null
            if (v > 0) out[k] = v / 3
        }
        return Monomial(out)
    }

    fun format(): String {
        if (powers.isEmpty()) return ""
        val sb = StringBuilder()
        val sortedKeys = powers.keys.sortedWith(compareBy(::varSortRank))
        for (v in sortedKeys) {
            val p = powers[v] ?: continue
            sb.append(v)
            when {
                p == 1 -> {}
                p == 2 -> sb.append("²")
                p == 3 -> sb.append("³")
                else -> sb.append("^$p")
            }
        }
        return sb.toString()
    }

    override fun compareTo(other: Monomial): Int {
        // Higher total degree first
        val degCmp = other.degree.compareTo(this.degree)
        if (degCmp != 0) return degCmp
        // Graded lexicographic order using varSortRank
        val allVars = (powers.keys + other.powers.keys).sortedWith(compareBy(::varSortRank))
        for (v in allVars) {
            val p1 = powers[v] ?: 0
            val p2 = other.powers[v] ?: 0
            if (p1 != p2) return p2.compareTo(p1)
        }
        return 0
    }

    companion object {
        val ONE = Monomial(emptyMap())
        fun single(name: String, power: Int = 1): Monomial =
            if (power == 0) ONE else Monomial(mapOf(name to power))
    }
}

/**
 * Exact multivariate polynomial over BigRational.
 */
data class Polynomial(val terms: Map<Monomial, BigRational>) {
    val isZero: Boolean get() = terms.isEmpty()
    val isConstant: Boolean get() = terms.keys.all { it.isConstant }

    fun constantValue(): BigRational = terms[Monomial.ONE] ?: BigRational.ZERO

    fun totalDegree(): Int = terms.keys.maxOfOrNull { it.degree } ?: 0

    fun degreeIn(varName: String): Int =
        terms.keys.maxOfOrNull { it.powers[varName] ?: 0 } ?: 0

    fun variables(): Set<String> {
        val out = linkedSetOf<String>()
        terms.keys.forEach { m -> out.addAll(m.powers.keys) }
        return out.sortedWith(compareBy(::varSortRank)).toCollection(linkedSetOf())
    }

    fun orderedTerms(): List<Pair<Monomial, BigRational>> =
        terms.entries
            .sortedBy { it.key }
            .map { it.key to it.value }

    fun leadingTerm(): Pair<Monomial, BigRational>? = orderedTerms().firstOrNull()

    fun leadingCoeffIn(varName: String): Polynomial {
        val deg = degreeIn(varName)
        return coeffOfPowerIn(varName, deg)
    }

    fun coeffOfPowerIn(varName: String, power: Int): Polynomial {
        val out = HashMap<Monomial, BigRational>()
        for ((m, c) in terms) {
            if ((m.powers[varName] ?: 0) == power) {
                val stripped = m.divideExact(Monomial.single(varName, power)) ?: Monomial.ONE
                out[stripped] = (out[stripped] ?: BigRational.ZERO) + c
            }
        }
        return of(out)
    }

    operator fun unaryMinus(): Polynomial = Polynomial(terms.mapValues { -it.value })

    operator fun plus(other: Polynomial): Polynomial {
        val out = terms.toMutableMap()
        for ((m, c) in other.terms) {
            val sum = (out[m] ?: BigRational.ZERO) + c
            if (sum.isZero) out.remove(m) else out[m] = sum
        }
        return Polynomial(out)
    }

    operator fun minus(other: Polynomial): Polynomial = this + (-other)

    operator fun times(other: Polynomial): Polynomial {
        if (this.isZero || other.isZero) return ZERO
        val out = HashMap<Monomial, BigRational>()
        for ((m1, c1) in terms) {
            for ((m2, c2) in other.terms) {
                val m = m1 * m2
                val sum = (out[m] ?: BigRational.ZERO) + (c1 * c2)
                if (sum.isZero) out.remove(m) else out[m] = sum
            }
        }
        return Polynomial(out)
    }

    fun scale(factor: BigRational): Polynomial {
        if (factor.isZero || this.isZero) return ZERO
        return Polynomial(terms.mapValues { it.value * factor })
    }

    fun pow(n: Int): Polynomial {
        if (n < 0) throw MathEvalException.UnsupportedError()
        if (n == 0) return ONE
        var result = ONE
        var base = this
        var exp = n
        while (exp > 0) {
            if ((exp and 1) == 1) result *= base
            exp = exp shr 1
            if (exp > 0) base *= base
        }
        return result
    }

    fun divideMonomial(factor: BigRational, mono: Monomial): Polynomial? {
        if (factor.isZero) return null
        val out = HashMap<Monomial, BigRational>()
        for ((m, c) in terms) {
            val remMono = m.divideExact(mono) ?: return null
            out[remMono] = c / factor
        }
        return of(out)
    }

    fun evaluateAt(vars: Map<String, BigRational>): BigRational {
        var total = BigRational.ZERO
        for ((m, c) in terms) {
            var termVal = c
            for ((v, p) in m.powers) {
                val vVal = vars[v] ?: throw MathEvalException.SyntaxError("مقدار متغیر $v مشخص نشده است.")
                termVal *= vVal.pow(p)
            }
            total += termVal
        }
        return total
    }

    /**
     * Exact polynomial long division for univariate polynomials in [varName].
     */
    fun divRem1D(divisor: Polynomial, varName: String): Pair<Polynomial, Polynomial>? {
        if (divisor.isZero) return null
        val otherVars = (variables() + divisor.variables()) - varName
        if (otherVars.isNotEmpty()) return null

        var rem = this
        var quot = ZERO
        val divDeg = divisor.degreeIn(varName)
        val divLead = divisor.coeffOfPowerIn(varName, divDeg).constantValue()
        if (divLead.isZero) return null

        var guard = 0
        while (!rem.isZero && rem.degreeIn(varName) >= divDeg && guard < 100) {
            guard++
            val remDeg = rem.degreeIn(varName)
            val remLead = rem.coeffOfPowerIn(varName, remDeg).constantValue()
            val coeff = remLead / divLead
            val pDiff = remDeg - divDeg
            val term = Polynomial(mapOf(Monomial.single(varName, pDiff) to coeff))
            quot += term
            rem -= term * divisor
        }
        return quot to rem
    }

    fun makeMonic1D(varName: String): Polynomial {
        if (isZero) return ZERO
        val lead = leadingCoeffIn(varName).constantValue()
        return if (lead.isZero || lead.isOne) this else scale(BigRational.ONE / lead)
    }

    fun format(): String {
        val ordered = orderedTerms()
        if (ordered.isEmpty()) return "0"
        val sb = StringBuilder()
        ordered.forEachIndexed { index, (mono, coeff) ->
            val neg = coeff.signum < 0
            val absCoeff = coeff.abs()
            if (index == 0) {
                if (neg) sb.append("-")
            } else {
                sb.append(if (neg) " - " else " + ")
            }
            val monoStr = mono.format()
            if (monoStr.isEmpty()) {
                sb.append(absCoeff.toExactString())
            } else {
                if (absCoeff.isOne) {
                    sb.append(monoStr)
                } else if (absCoeff.isInteger) {
                    sb.append("${absCoeff.num}$monoStr")
                } else {
                    sb.append("(${absCoeff.toExactString()})$monoStr")
                }
            }
        }
        return sb.toString()
    }

    companion object {
        val ZERO = Polynomial(emptyMap())
        val ONE = Polynomial(mapOf(Monomial.ONE to BigRational.ONE))

        fun constant(v: BigRational): Polynomial =
            if (v.isZero) ZERO else Polynomial(mapOf(Monomial.ONE to v))

        fun variable(name: String): Polynomial =
            Polynomial(mapOf(Monomial.single(name, 1) to BigRational.ONE))

        fun of(raw: Map<Monomial, BigRational>): Polynomial =
            Polynomial(raw.filterValues { !it.isZero })

        fun fromSymExprOrNull(expr: SymExpr): Polynomial? = when (expr) {
            is SymExpr.Const -> constant(expr.value)
            is SymExpr.Var -> variable(expr.name)
            is SymExpr.Neg -> fromSymExprOrNull(expr.inner)?.unaryMinus()
            is SymExpr.Add -> {
                val l = fromSymExprOrNull(expr.left) ?: return null
                val r = fromSymExprOrNull(expr.right) ?: return null
                l + r
            }
            is SymExpr.Sub -> {
                val l = fromSymExprOrNull(expr.left) ?: return null
                val r = fromSymExprOrNull(expr.right) ?: return null
                l - r
            }
            is SymExpr.Mul -> {
                val l = fromSymExprOrNull(expr.left) ?: return null
                val r = fromSymExprOrNull(expr.right) ?: return null
                l * r
            }
            is SymExpr.Div -> {
                val l = fromSymExprOrNull(expr.left) ?: return null
                val r = fromSymExprOrNull(expr.right) ?: return null
                if (!r.isConstant) return null
                val c = r.constantValue()
                if (c.isZero) throw MathEvalException.DivisionByZero()
                l.scale(BigRational.ONE / c)
            }
            is SymExpr.Pow -> {
                val b = fromSymExprOrNull(expr.base) ?: return null
                if (expr.exponent < 0) {
                    if (!b.isConstant) return null
                    constant(b.constantValue().pow(expr.exponent))
                } else {
                    b.pow(expr.exponent)
                }
            }
            is SymExpr.Abs -> null
        }

        fun gcd1D(a: Polynomial, b: Polynomial, varName: String): Polynomial {
            if (a.isZero) return b.makeMonic1D(varName)
            if (b.isZero) return a.makeMonic1D(varName)
            var x = a.makeMonic1D(varName)
            var y = b.makeMonic1D(varName)
            var guard = 0
            while (!y.isZero && guard < 40) {
                guard++
                val div = x.divRem1D(y, varName) ?: return ONE
                x = y
                y = div.second
            }
            return x.makeMonic1D(varName)
        }
    }
}

/**
 * Exact rational function N / D of polynomials, tracking common-factor cancellation.
 */
data class RationalPoly(
    val num: Polynomial,
    val den: Polynomial,
) {
    fun reduce(): RationalPoly {
        if (den.isZero) throw MathEvalException.DivisionByZero()
        if (num.isZero) return RationalPoly(Polynomial.ZERO, Polynomial.ONE)
        if (den.isConstant) {
            return RationalPoly(num.scale(BigRational.ONE / den.constantValue()), Polynomial.ONE)
        }
        val allVars = num.variables() + den.variables()
        if (allVars.size == 1) {
            val v = allVars.first()
            val g = Polynomial.gcd1D(num, den, v)
            val newNum = if (g.degreeIn(v) > 0) num.divRem1D(g, v)!!.first else num
            val newDen = if (g.degreeIn(v) > 0) den.divRem1D(g, v)!!.first else den
            val lead = newDen.leadingCoeffIn(v).constantValue()
            return if (!lead.isZero && !lead.isOne) {
                RationalPoly(newNum.scale(BigRational.ONE / lead), newDen.scale(BigRational.ONE / lead))
            } else {
                RationalPoly(newNum, newDen)
            }
        }
        // Constant normalization for multivariate
        val leadTerm = den.leadingTerm()
        return if (leadTerm != null && !leadTerm.second.isOne) {
            val f = BigRational.ONE / leadTerm.second
            RationalPoly(num.scale(f), den.scale(f))
        } else this
    }

    operator fun unaryMinus(): RationalPoly = RationalPoly(-num, den)

    operator fun plus(other: RationalPoly): RationalPoly {
        if (den == other.den) return RationalPoly(num + other.num, den).reduce()
        val vars = den.variables() + other.den.variables()
        if (vars.size == 1) {
            val v = vars.first()
            val g = Polynomial.gcd1D(den, other.den, v)
            val d1 = den.divRem1D(g, v)!!.first
            val d2 = other.den.divRem1D(g, v)!!.first
            return RationalPoly(num * d2 + other.num * d1, den * d2).reduce()
        }
        return RationalPoly(num * other.den + other.num * den, den * other.den).reduce()
    }

    operator fun minus(other: RationalPoly): RationalPoly = this + (-other)

    operator fun times(other: RationalPoly): RationalPoly =
        RationalPoly(num * other.num, den * other.den).reduce()

    operator fun div(other: RationalPoly): RationalPoly {
        if (other.num.isZero) throw MathEvalException.DivisionByZero()
        return RationalPoly(num * other.den, den * other.num).reduce()
    }

    fun pow(n: Int): RationalPoly = when {
        n == 0 -> RationalPoly(Polynomial.ONE, Polynomial.ONE)
        n > 0 -> RationalPoly(num.pow(n), den.pow(n)).reduce()
        else -> {
            if (num.isZero) throw MathEvalException.DivisionByZero()
            RationalPoly(den.pow(-n), num.pow(-n)).reduce()
        }
    }

    fun format(): String {
        val r = reduce()
        if (r.den == Polynomial.ONE) return r.num.format()
        val nStr = if (r.num.terms.size > 1) "(${r.num.format()})" else r.num.format()
        val dStr = if (r.den.terms.size > 1 || (r.den.orderedTerms().firstOrNull()?.let { it.first.powers.size > 1 || (!it.second.isOne && !it.first.isConstant) } == true)) {
            "(${r.den.format()})"
        } else {
            r.den.format()
        }
        return "$nStr / $dStr"
    }

    companion object {
        fun fromSymExpr(expr: SymExpr): RationalPoly = when (expr) {
            is SymExpr.Const -> RationalPoly(Polynomial.constant(expr.value), Polynomial.ONE)
            is SymExpr.Var -> RationalPoly(Polynomial.variable(expr.name), Polynomial.ONE)
            is SymExpr.Neg -> -fromSymExpr(expr.inner)
            is SymExpr.Add -> fromSymExpr(expr.left) + fromSymExpr(expr.right)
            is SymExpr.Sub -> fromSymExpr(expr.left) - fromSymExpr(expr.right)
            is SymExpr.Mul -> fromSymExpr(expr.left) * fromSymExpr(expr.right)
            is SymExpr.Div -> fromSymExpr(expr.left) / fromSymExpr(expr.right)
            is SymExpr.Pow -> fromSymExpr(expr.base).pow(expr.exponent)
            is SymExpr.Abs -> throw MathEvalException.UnsupportedError("قدرمطلق در این عبارت کسری پشتیبانی نمی‌شود.")
        }
    }
}

data class FactorizeResult(
    val formatted: String,
    val steps: List<AlgebraSolutionStep>,
    val wasFactored: Boolean,
)

/**
 * Grade 9 / Sampad exact polynomial factorizer over Q[x, y, ...].
 */
object PolynomialFactorizer {

    fun factorize(poly: Polynomial): FactorizeResult {
        if (poly.isZero || poly.isConstant) {
            return FactorizeResult(poly.format(), emptyList(), wasFactored = false)
        }
        val steps = mutableListOf<AlgebraSolutionStep>()
        steps.add(
            AlgebraSolutionStep(
                description = "عبارت چندجمله‌ای به صورت استاندارد مرتب می‌شود",
                mathExpression = poly.format(),
            )
        )

        // 1. Extract rational content & common monomial factor so primitive integer polynomial remains
        val (numContent, monoGcd, prim) = extractContentAndMonomial(poly)
        var signOut = false
        var workPrim = prim
        val lead = workPrim.leadingTerm()
        if (lead != null && lead.second.signum < 0) {
            signOut = true
            workPrim = -workPrim
        }

        val outerCoeff = if (signOut) -numContent else numContent
        val hasOuterFactor = !outerCoeff.isOne || !monoGcd.isConstant

        if (hasOuterFactor) {
            val outerStr = formatOuterFactor(outerCoeff, monoGcd)
            val innerStr = if (workPrim == Polynomial.ONE) "" else "(${workPrim.format()})"
            steps.add(
                AlgebraSolutionStep(
                    description = "فاکتورگیری از عامل مشترک ($outerStr)",
                    mathExpression = "$outerStr$innerStr",
                )
            )
        }

        // 2. Recursively factor the primitive polynomial
        val factorMultiplicity = linkedMapOf<Polynomial, Int>()
        var remainingCoeff = BigRational.ONE
        if (workPrim != Polynomial.ONE) {
            factorPrimitiveRecursive(workPrim, factorMultiplicity, steps) { c ->
                remainingCoeff *= c
            }
        }

        val totalCoeff = outerCoeff * remainingCoeff
        val formatted = formatFactorizedProduct(totalCoeff, monoGcd, factorMultiplicity)
        val totalFactorCount = factorMultiplicity.values.sum() + (if (!monoGcd.isConstant) 1 else 0)
        val changed = hasOuterFactor || totalFactorCount > 1

        if (changed) {
            steps.add(
                AlgebraSolutionStep(
                    description = "شکل تجزیه‌شده نهایی",
                    mathExpression = formatted,
                )
            )
        } else {
            steps.add(
                AlgebraSolutionStep(
                    description = "این عبارت بیش از این در اعداد گویا تجزیه‌پذیر نیست",
                    mathExpression = formatted,
                )
            )
        }
        return FactorizeResult(formatted, steps, changed)
    }

    private fun extractContentAndMonomial(poly: Polynomial): Triple<BigRational, Monomial, Polynomial> {
        val ordered = poly.orderedTerms()
        var monoGcd = ordered.first().first
        for ((m, _) in ordered) {
            monoGcd = monoGcd.gcd(m)
        }

        // Compute rational GCD of coefficients: gcd(numerators) / lcm(denominators)
        var numGcd = ordered.first().second.num.abs()
        var denLcm = ordered.first().second.den
        for ((_, c) in ordered) {
            numGcd = numGcd.gcd(c.num.abs())
            denLcm = (denLcm / denLcm.gcd(c.den)) * c.den
        }
        val content = BigRational.of(numGcd, denLcm)
        val primitive = poly.divideMonomial(content, monoGcd) ?: poly
        return Triple(content, monoGcd, primitive)
    }

    private fun factorPrimitiveRecursive(
        poly: Polynomial,
        outFactors: MutableMap<Polynomial, Int>,
        steps: MutableList<AlgebraSolutionStep>,
        onScalar: (BigRational) -> Unit,
    ) {
        if (poly == Polynomial.ONE) return
        if (poly.totalDegree() <= 1) {
            val normalized = normalizePrimitiveSignAndContent(poly, onScalar)
            outFactors[normalized] = (outFactors[normalized] ?: 0) + 1
            return
        }

        // Extract any inner common factor first
        val (innerC, innerM, innerPrim) = extractContentAndMonomial(poly)
        if (!innerC.isOne || !innerM.isConstant) {
            onScalar(innerC)
            if (!innerM.isConstant) {
                val mPoly = Polynomial(mapOf(innerM to BigRational.ONE))
                outFactors[mPoly] = (outFactors[mPoly] ?: 0) + 1
            }
            factorPrimitiveRecursive(innerPrim, outFactors, steps, onScalar)
            return
        }

        // A. Check difference of squares: A^2 - B^2 (works for both 1-var and multi-var)
        val diffSq = tryDifferenceOfSquares(poly)
        if (diffSq != null) {
            val (a, b) = diffSq
            val f1 = a - b
            val f2 = a + b
            steps.add(
                AlgebraSolutionStep(
                    description = "استفاده از اتحاد مزدوج: a² - b² = (a - b)(a + b)",
                    mathExpression = "(${f1.format()})(${f2.format()})",
                )
            )
            factorPrimitiveRecursive(f1, outFactors, steps, onScalar)
            factorPrimitiveRecursive(f2, outFactors, steps, onScalar)
            return
        }

        // B. Check perfect square trinomial: A^2 ± 2AB + B^2
        val perfSq = tryPerfectSquareTrinomial(poly)
        if (perfSq != null) {
            steps.add(
                AlgebraSolutionStep(
                    description = "تشخیص اتحاد مربع دوجمله‌ای: a² ± 2ab + b² = (a ± b)²",
                    mathExpression = "(${perfSq.format()})²",
                )
            )
            factorPrimitiveRecursive(perfSq, outFactors, steps, onScalar)
            factorPrimitiveRecursive(perfSq, outFactors, steps, onScalar)
            return
        }

        // C. Check sum / difference of cubes: A^3 ± B^3
        val cubes = trySumOrDiffOfCubes(poly)
        if (cubes != null) {
            val (lin, quad, isDiff) = cubes
            val formula = if (isDiff) "a³ - b³ = (a - b)(a² + ab + b²)" else "a³ + b³ = (a + b)(a² - ab + b²)"
            steps.add(
                AlgebraSolutionStep(
                    description = "استفاده از اتحاد مجموع/تفاضل مکعبات: $formula",
                    mathExpression = "(${lin.format()})(${quad.format()})",
                )
            )
            factorPrimitiveRecursive(lin, outFactors, steps, onScalar)
            factorPrimitiveRecursive(quad, outFactors, steps, onScalar)
            return
        }

        // D. Univariate quadratic / Rational Root Theorem
        val vars = poly.variables()
        if (vars.size == 1) {
            val v = vars.first()
            val deg = poly.degreeIn(v)
            if (deg == 2) {
                val quadFactors = tryFactorQuadratic1D(poly, v)
                if (quadFactors != null) {
                    val (cOut, f1, f2) = quadFactors
                    onScalar(cOut)
                    steps.add(
                        AlgebraSolutionStep(
                            description = "تجزیه سه‌جمله‌ای درجه ۲ به ضرب دو عامل خطی",
                            mathExpression = "(${f1.format()})(${f2.format()})",
                        )
                    )
                    factorPrimitiveRecursive(f1, outFactors, steps, onScalar)
                    factorPrimitiveRecursive(f2, outFactors, steps, onScalar)
                    return
                }
            } else if (deg >= 3) {
                val root = findRationalRoot1D(poly, v)
                if (root != null) {
                    val linFactor = buildIntegerLinearFactor(v, root)
                    val div = poly.divRem1D(linFactor, v)
                    if (div != null && div.second.isZero) {
                        val (qContent, _, qPrim) = extractContentAndMonomial(div.first)
                        onScalar(qContent)
                        steps.add(
                            AlgebraSolutionStep(
                                description = "یافتن ریشه گویای $v = ${root.toExactString()} و تقسیم چندجمله‌ای بر (${linFactor.format()})",
                                mathExpression = "(${linFactor.format()})(${qPrim.format()})",
                            )
                        )
                        factorPrimitiveRecursive(linFactor, outFactors, steps, onScalar)
                        factorPrimitiveRecursive(qPrim, outFactors, steps, onScalar)
                        return
                    }
                }
            }
        }

        // E. 4-term grouping: t1 + t2 + t3 + t4 -> (p + q)(u + v)
        if (poly.terms.size == 4) {
            val grouped = tryFourTermGrouping(poly)
            if (grouped != null) {
                val (f1, f2) = grouped
                steps.add(
                    AlgebraSolutionStep(
                        description = "تجزیه با دسته‌بندی جملات و فاکتورگیری مشترک",
                        mathExpression = "(${f1.format()})(${f2.format()})",
                    )
                )
                factorPrimitiveRecursive(f1, outFactors, steps, onScalar)
                factorPrimitiveRecursive(f2, outFactors, steps, onScalar)
                return
            }
        }

        // Irreducible over Q
        val normalized = normalizePrimitiveSignAndContent(poly, onScalar)
        outFactors[normalized] = (outFactors[normalized] ?: 0) + 1
    }

    private fun normalizePrimitiveSignAndContent(
        poly: Polynomial,
        onScalar: (BigRational) -> Unit,
    ): Polynomial {
        val (c, _, prim) = extractContentAndMonomial(poly)
        onScalar(c)
        val lead = prim.leadingTerm()
        return if (lead != null && lead.second.signum < 0) {
            onScalar(BigRational.MINUS_ONE)
            -prim
        } else {
            prim
        }
    }

    private fun exactRationalSqrt(r: BigRational): BigRational? {
        if (r.signum < 0) return null
        if (r.isZero) return BigRational.ZERO
        val ns = BigRational.exactIntRoot(r.num, 2) ?: return null
        val ds = BigRational.exactIntRoot(r.den, 2) ?: return null
        return BigRational.of(ns, ds)
    }

    private fun exactRationalCbrt(r: BigRational): BigRational? {
        val ns = BigRational.exactIntRoot(r.num, 3) ?: return null
        val ds = BigRational.exactIntRoot(r.den, 3) ?: return null
        return BigRational.of(ns, ds)
    }

    private fun tryDifferenceOfSquares(poly: Polynomial): Pair<Polynomial, Polynomial>? {
        if (poly.terms.size != 2) return null
        val list = poly.orderedTerms()
        val (m1, c1) = list[0]
        val (m2, c2) = list[1]
        if (c1.signum == c2.signum) return null
        val (posM, posC, negM, negC) = if (c1.signum > 0) {
            Quad(m1, c1, m2, -c2)
        } else {
            Quad(m2, c2, m1, -c1)
        }
        val rootC1 = exactRationalSqrt(posC) ?: return null
        val rootM1 = posM.sqrtIfExact() ?: return null
        val rootC2 = exactRationalSqrt(negC) ?: return null
        val rootM2 = negM.sqrtIfExact() ?: return null
        return Polynomial(mapOf(rootM1 to rootC1)) to Polynomial(mapOf(rootM2 to rootC2))
    }

    private fun tryPerfectSquareTrinomial(poly: Polynomial): Polynomial? {
        if (poly.terms.size != 3) return null
        val list = poly.orderedTerms()
        // Try each pair as (A^2, B^2) and remaining as ±2AB
        val pairs = listOf(Triple(0, 2, 1), Triple(0, 1, 2), Triple(1, 2, 0))
        for ((i, j, midIdx) in pairs) {
            val (m1, c1) = list[i]
            val (m2, c2) = list[j]
            val (mMid, cMid) = list[midIdx]
            if (c1.signum <= 0 || c2.signum <= 0) continue
            val rc1 = exactRationalSqrt(c1) ?: continue
            val rm1 = m1.sqrtIfExact() ?: continue
            val rc2 = exactRationalSqrt(c2) ?: continue
            val rm2 = m2.sqrtIfExact() ?: continue
            val expectedMono = rm1 * rm2
            if (expectedMono != mMid) continue
            val twoAB = BigRational.of(2) * rc1 * rc2
            if (cMid == twoAB) {
                return Polynomial(mapOf(rm1 to rc1)) + Polynomial(mapOf(rm2 to rc2))
            } else if (cMid == -twoAB) {
                return Polynomial(mapOf(rm1 to rc1)) - Polynomial(mapOf(rm2 to rc2))
            }
        }
        return null
    }

    private fun trySumOrDiffOfCubes(poly: Polynomial): Triple<Polynomial, Polynomial, Boolean>? {
        if (poly.terms.size != 2) return null
        val list = poly.orderedTerms()
        val (m1, c1) = list[0]
        val (m2, c2) = list[1]
        val rm1 = m1.cbrtIfExact() ?: return null
        val rm2 = m2.cbrtIfExact() ?: return null
        val rc1 = exactRationalCbrt(c1) ?: return null
        val rc2 = exactRationalCbrt(c2) ?: return null
        val a = Polynomial(mapOf(rm1 to rc1))
        val bSigned = Polynomial(mapOf(rm2 to rc2))
        val isDiff = rc2.signum < 0
        val lin = a + bSigned
        val quad = a * a - a * bSigned + bSigned * bSigned
        return Triple(lin, quad, isDiff)
    }

    private fun tryFactorQuadratic1D(poly: Polynomial, v: String): Triple<BigRational, Polynomial, Polynomial>? {
        val a = poly.coeffOfPowerIn(v, 2).constantValue()
        val b = poly.coeffOfPowerIn(v, 1).constantValue()
        val c = poly.coeffOfPowerIn(v, 0).constantValue()
        if (a.isZero) return null
        val disc = b * b - BigRational.of(4) * a * c
        val sqrtDisc = exactRationalSqrt(disc) ?: return null
        val twoA = BigRational.of(2) * a
        val r1 = (-b + sqrtDisc) / twoA
        val r2 = (-b - sqrtDisc) / twoA
        val f1 = buildIntegerLinearFactor(v, r1)
        val f2 = buildIntegerLinearFactor(v, r2)
        val productLead = f1.leadingCoeffIn(v).constantValue() * f2.leadingCoeffIn(v).constantValue()
        val scaleOut = a / productLead
        return Triple(scaleOut, f1, f2)
    }

    private fun buildIntegerLinearFactor(v: String, root: BigRational): Polynomial {
        // x - p/q -> q*x - p (with q > 0)
        val q = BigRational.of(root.den)
        val p = BigRational.of(root.num)
        return Polynomial(mapOf(Monomial.single(v, 1) to q, Monomial.ONE to -p))
    }

    private fun findRationalRoot1D(poly: Polynomial, v: String): BigRational? {
        val deg = poly.degreeIn(v)
        val lead = poly.coeffOfPowerIn(v, deg).constantValue()
        val c0 = poly.coeffOfPowerIn(v, 0).constantValue()
        if (c0.isZero) return BigRational.ZERO
        if (!lead.isInteger || !c0.isInteger) return null
        val aLong = abs(lead.num.toLong())
        val cLong = abs(c0.num.toLong())
        if (aLong > 10_000L || cLong > 10_000L) return null
        val pDivs = divisorsOf(cLong)
        val qDivs = divisorsOf(aLong)
        for (p in pDivs) {
            for (q in qDivs) {
                val candPos = BigRational.of(p, q)
                if (poly.evaluateAt(mapOf(v to candPos)).isZero) return candPos
                val candNeg = -candPos
                if (poly.evaluateAt(mapOf(v to candNeg)).isZero) return candNeg
            }
        }
        return null
    }

    private fun divisorsOf(n: Long): List<Long> {
        val out = mutableListOf<Long>()
        var d = 1L
        while (d * d <= n) {
            if (n % d == 0L) {
                out.add(d)
                if (d * d != n) out.add(n / d)
            }
            d++
        }
        return out
    }

    private fun tryFourTermGrouping(poly: Polynomial): Pair<Polynomial, Polynomial>? {
        val list = poly.orderedTerms()
        if (list.size != 4) return null
        val groupings = listOf(
            listOf(0, 1) to listOf(2, 3),
            listOf(0, 2) to listOf(1, 3),
            listOf(0, 3) to listOf(1, 2),
        )
        for ((g1Idx, g2Idx) in groupings) {
            val p1 = Polynomial(mapOf(list[g1Idx[0]], list[g1Idx[1]]))
            val p2 = Polynomial(mapOf(list[g2Idx[0]], list[g2Idx[1]]))
            val (c1, m1, prim1) = extractContentAndMonomial(p1)
            val (c2, m2, prim2) = extractContentAndMonomial(p2)
            val norm1 = if ((prim1.leadingTerm()?.second?.signum ?: 1) < 0) -prim1 else prim1
            val s1 = if ((prim1.leadingTerm()?.second?.signum ?: 1) < 0) -c1 else c1
            val norm2 = if ((prim2.leadingTerm()?.second?.signum ?: 1) < 0) -prim2 else prim2
            val s2 = if ((prim2.leadingTerm()?.second?.signum ?: 1) < 0) -c2 else c2
            if (norm1 == norm2) {
                val otherFactor = Polynomial(mapOf(m1 to s1)) + Polynomial(mapOf(m2 to s2))
                return norm1 to otherFactor
            }
        }
        return null
    }

    private fun formatOuterFactor(coeff: BigRational, mono: Monomial): String {
        val mStr = mono.format()
        if (mStr.isEmpty()) return coeff.toExactString()
        return when {
            coeff.isOne -> mStr
            coeff == BigRational.MINUS_ONE -> "-$mStr"
            coeff.isInteger -> "${coeff.num}$mStr"
            else -> "(${coeff.toExactString()})$mStr"
        }
    }

    private fun formatFactorizedProduct(
        coeff: BigRational,
        monoGcd: Monomial,
        factors: Map<Polynomial, Int>,
    ): String {
        val sb = StringBuilder()
        val hasFactors = factors.isNotEmpty()
        if (!monoGcd.isConstant) {
            sb.append(formatOuterFactor(coeff, monoGcd))
        } else if (!coeff.isOne || !hasFactors) {
            if (coeff == BigRational.MINUS_ONE && hasFactors) {
                sb.append("-")
            } else {
                sb.append(coeff.toExactString())
            }
        }
        for ((poly, power) in factors) {
            sb.append("(${poly.format()})")
            when {
                power == 1 -> {}
                power == 2 -> sb.append("²")
                power == 3 -> sb.append("³")
                else -> sb.append("^$power")
            }
        }
        return sb.toString()
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
