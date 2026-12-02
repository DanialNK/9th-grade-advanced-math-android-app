package com.example.math

import java.math.BigInteger

enum class CompareOp(val symbol: String) {
    EQ("="),
    NEQ("≠"),
    LT("<"),
    LE("≤"),
    GT(">"),
    GE("≥");

    fun eval(diff: BigRational): Boolean = when (this) {
        EQ -> diff.isZero
        NEQ -> !diff.isZero
        LT -> diff.signum < 0
        LE -> diff.signum <= 0
        GT -> diff.signum > 0
        GE -> diff.signum >= 0
    }
}

sealed class AlgebraResult {
    data class VariableSolutions(val assignments: List<Pair<String, BigRational>>) : AlgebraResult() {
        fun format(): String = assignments.joinToString("\n") { (v, r) -> "$v = ${r.toExactString()}" }
    }

    data class DiscreteValues(val variable: String, val values: List<BigRational>) : AlgebraResult() {
        fun format(): String = values.joinToString("  یا  ") { "$variable = ${it.toExactString()}" }
    }

    data class IntervalSolution(
        val variable: String,
        val intervals: List<RealInterval>,
    ) : AlgebraResult() {
        fun format(): String {
            if (intervals.isEmpty()) return "جواب ندارد"
            if (intervals.size == 1 && intervals[0].isAllReals) return "تمام اعداد حقیقی (ℝ)"
            val joined = intervals.joinToString(" ∪ ") { it.formatNotation() }
            return "$variable ∈ $joined"
        }
    }

    data object NoSolution : AlgebraResult() {
        fun format(): String = "جواب ندارد"
    }

    data object InfiniteSolutions : AlgebraResult() {
        fun format(): String = "بی‌شمار جواب دارد"
    }

    fun formatDisplay(): String = when (this) {
        is VariableSolutions -> format()
        is DiscreteValues -> format()
        is IntervalSolution -> format()
        NoSolution -> "جواب ندارد"
        InfiniteSolutions -> "بی‌شمار جواب دارد"
    }
}

/**
 * Represents a real interval (lower..upper) with exact BigRational bounds (null = +-infinity).
 */
data class RealInterval(
    val lower: BigRational?,
    val lowerInclusive: Boolean,
    val upper: BigRational?,
    val upperInclusive: Boolean,
) {
    val isAllReals: Boolean get() = lower == null && upper == null
    val isPoint: Boolean get() = lower != null && upper != null && lower == upper && lowerInclusive && upperInclusive

    fun contains(x: BigRational): Boolean {
        val lowOk = lower == null || if (lowerInclusive) x >= lower else x > lower
        val highOk = upper == null || if (upperInclusive) x <= upper else x < upper
        return lowOk && highOk
    }

    fun formatNotation(): String {
        if (isPoint) return "{${lower!!.toExactString()}}"
        val leftBracket = if (lower == null) "(" else if (lowerInclusive) "[" else "("
        val rightBracket = if (upper == null) ")" else if (upperInclusive) "]" else ")"
        val leftStr = lower?.toExactString() ?: "-∞"
        val rightStr = upper?.toExactString() ?: "+∞"
        return "$leftBracket$leftStr, $rightStr$rightBracket"
    }

    companion object {
        val ALL_REALS = RealInterval(null, false, null, false)

        fun point(x: BigRational) = RealInterval(x, true, x, true)

        fun mergeAndNormalize(raw: List<RealInterval>): List<RealInterval> {
            val valid = raw.filter { iv ->
                if (iv.lower != null && iv.upper != null) {
                    val cmp = iv.lower.compareTo(iv.upper)
                    cmp < 0 || (cmp == 0 && iv.lowerInclusive && iv.upperInclusive)
                } else {
                    true
                }
            }.sortedWith(Comparator { a, b ->
                when {
                    a.lower == null && b.lower == null -> 0
                    a.lower == null -> -1
                    b.lower == null -> 1
                    else -> {
                        val cmp = a.lower.compareTo(b.lower)
                        if (cmp != 0) cmp else b.lowerInclusive.compareTo(a.lowerInclusive)
                    }
                }
            })

            if (valid.isEmpty()) return emptyList()
            val merged = mutableListOf(valid.first())
            for (i in 1 until valid.size) {
                val cur = valid[i]
                val last = merged.last()
                if (canMerge(last, cur)) {
                    merged[merged.lastIndex] = mergePair(last, cur)
                } else {
                    merged.add(cur)
                }
            }
            return merged
        }

        private fun canMerge(a: RealInterval, b: RealInterval): Boolean {
            if (a.upper == null) return true
            if (b.lower == null) return true
            val cmp = a.upper.compareTo(b.lower)
            return cmp > 0 || (cmp == 0 && (a.upperInclusive || b.lowerInclusive))
        }

        private fun mergePair(a: RealInterval, b: RealInterval): RealInterval {
            val (newUpper, newUpperInc) = when {
                a.upper == null || b.upper == null -> null to false
                else -> {
                    val cmp = a.upper.compareTo(b.upper)
                    when {
                        cmp > 0 -> a.upper to a.upperInclusive
                        cmp < 0 -> b.upper to b.upperInclusive
                        else -> a.upper to (a.upperInclusive || b.upperInclusive)
                    }
                }
            }
            return RealInterval(a.lower, a.lowerInclusive, newUpper, newUpperInc)
        }

        fun intersectLists(a: List<RealInterval>, b: List<RealInterval>): List<RealInterval> {
            val out = mutableListOf<RealInterval>()
            for (ia in a) {
                for (ib in b) {
                    val (low, lowInc) = when {
                        ia.lower == null && ib.lower == null -> null to false
                        ia.lower == null -> ib.lower to ib.lowerInclusive
                        ib.lower == null -> ia.lower to ia.lowerInclusive
                        else -> {
                            val c = ia.lower.compareTo(ib.lower)
                            when {
                                c > 0 -> ia.lower to ia.lowerInclusive
                                c < 0 -> ib.lower to ib.lowerInclusive
                                else -> ia.lower to (ia.lowerInclusive && ib.lowerInclusive)
                            }
                        }
                    }
                    val (high, highInc) = when {
                        ia.upper == null && ib.upper == null -> null to false
                        ia.upper == null -> ib.upper to ib.upperInclusive
                        ib.upper == null -> ia.upper to ia.upperInclusive
                        else -> {
                            val c = ia.upper.compareTo(ib.upper)
                            when {
                                c < 0 -> ia.upper to ia.upperInclusive
                                c > 0 -> ib.upper to ib.upperInclusive
                                else -> ia.upper to (ia.upperInclusive && ib.upperInclusive)
                            }
                        }
                    }
                    if (low == null || high == null || low < high || (low == high && lowInc && highInc)) {
                        out.add(RealInterval(low, lowInc, high, highInc))
                    }
                }
            }
            return mergeAndNormalize(out)
        }

        fun complement(intervals: List<RealInterval>): List<RealInterval> {
            val norm = mergeAndNormalize(intervals)
            if (norm.isEmpty()) return listOf(ALL_REALS)
            val out = mutableListOf<RealInterval>()
            var curLow: BigRational? = null
            var curLowInc = false
            for (iv in norm) {
                if (iv.lower != null) {
                    val seg = RealInterval(curLow, curLowInc, iv.lower, !iv.lowerInclusive)
                    if (seg.lower == null || seg.upper == null || seg.lower < seg.upper ||
                        (seg.lower == seg.upper && seg.lowerInclusive && seg.upperInclusive)
                    ) {
                        out.add(seg)
                    }
                }
                if (iv.upper == null) {
                    return mergeAndNormalize(out)
                }
                curLow = iv.upper
                curLowInc = !iv.upperInclusive
            }
            out.add(RealInterval(curLow, curLowInc, null, false))
            return mergeAndNormalize(out)
        }
    }
}

/**
 * Symbolic expression AST for linear & piecewise-linear (absolute value) algebraic expressions.
 */
sealed class AlgExpr {
    data class Const(val value: BigRational) : AlgExpr()
    data class Var(val name: String) : AlgExpr()
    data class Add(val left: AlgExpr, val right: AlgExpr) : AlgExpr()
    data class Sub(val left: AlgExpr, val right: AlgExpr) : AlgExpr()
    data class Mul(val left: AlgExpr, val right: AlgExpr) : AlgExpr()
    data class Div(val left: AlgExpr, val right: AlgExpr) : AlgExpr()
    data class Neg(val inner: AlgExpr) : AlgExpr()
    data class Abs(val inner: AlgExpr) : AlgExpr()

    fun collectVariables(out: MutableSet<String>) {
        when (this) {
            is Const -> {}
            is Var -> out.add(name)
            is Add -> { left.collectVariables(out); right.collectVariables(out) }
            is Sub -> { left.collectVariables(out); right.collectVariables(out) }
            is Mul -> { left.collectVariables(out); right.collectVariables(out) }
            is Div -> { left.collectVariables(out); right.collectVariables(out) }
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
        is Neg -> inner.hasAbs()
        else -> false
    }

    fun evaluateAt(varValues: Map<String, BigRational>): BigRational = when (this) {
        is Const -> value
        is Var -> varValues[name] ?: throw MathEvalException.SyntaxError()
        is Add -> left.evaluateAt(varValues) + right.evaluateAt(varValues)
        is Sub -> left.evaluateAt(varValues) - right.evaluateAt(varValues)
        is Mul -> left.evaluateAt(varValues) * right.evaluateAt(varValues)
        is Div -> {
            val d = right.evaluateAt(varValues)
            if (d.isZero) throw MathEvalException.DivisionByZero()
            left.evaluateAt(varValues) / d
        }
        is Neg -> -inner.evaluateAt(varValues)
        is Abs -> inner.evaluateAt(varValues).abs()
    }
}

/** Represents exact linear form: sum(coeffs[var] * var) + constant */
data class LinearForm(
    val coeffs: Map<String, BigRational>,
    val constant: BigRational,
) {
    operator fun plus(other: LinearForm): LinearForm {
        val merged = coeffs.toMutableMap()
        for ((k, v) in other.coeffs) {
            val sum = (merged[k] ?: BigRational.ZERO) + v
            if (sum.isZero) merged.remove(k) else merged[k] = sum
        }
        return LinearForm(merged, constant + other.constant)
    }

    operator fun minus(other: LinearForm): LinearForm = this + (-other)

    operator fun unaryMinus(): LinearForm = LinearForm(
        coeffs.mapValues { -it.value },
        -constant,
    )

    fun scale(factor: BigRational): LinearForm {
        if (factor.isZero) return LinearForm(emptyMap(), BigRational.ZERO)
        return LinearForm(coeffs.mapValues { it.value * factor }, constant * factor)
    }

    fun toLinear1D(varName: String): Pair<BigRational, BigRational> {
        val a = coeffs[varName] ?: BigRational.ZERO
        return a to constant
    }

    companion object {
        fun fromAlgExpr(expr: AlgExpr): LinearForm = when (expr) {
            is AlgExpr.Const -> LinearForm(emptyMap(), expr.value)
            is AlgExpr.Var -> LinearForm(mapOf(expr.name to BigRational.ONE), BigRational.ZERO)
            is AlgExpr.Add -> fromAlgExpr(expr.left) + fromAlgExpr(expr.right)
            is AlgExpr.Sub -> fromAlgExpr(expr.left) - fromAlgExpr(expr.right)
            is AlgExpr.Neg -> -fromAlgExpr(expr.inner)
            is AlgExpr.Mul -> {
                val l = fromAlgExpr(expr.left)
                val r = fromAlgExpr(expr.right)
                when {
                    l.coeffs.isEmpty() -> r.scale(l.constant)
                    r.coeffs.isEmpty() -> l.scale(r.constant)
                    else -> throw MathEvalException.UnsupportedError("ضرب متغیرها در معادلات خطی پشتیبانی نمی‌شود.")
                }
            }
            is AlgExpr.Div -> {
                val l = fromAlgExpr(expr.left)
                val r = fromAlgExpr(expr.right)
                if (r.coeffs.isNotEmpty()) {
                    throw MathEvalException.UnsupportedError("تقسیم بر عبارت شامل متغیر پشتیبانی نمی‌شود.")
                }
                if (r.constant.isZero) throw MathEvalException.DivisionByZero()
                l.scale(BigRational.ONE / r.constant)
            }
            is AlgExpr.Abs -> throw MathEvalException.UnsupportedError()
        }
    }
}

object AlgebraExprParser {
    private sealed interface Tok {
        data class Num(val text: String) : Tok
        data class Ident(val text: String) : Tok
        data class Op(val ch: Char) : Tok
        data object LParen : Tok
        data object RParen : Tok
        data object Bar : Tok
        data object Sqrt : Tok
    }

    fun parseExpression(raw: String): AlgExpr {
        val tokens = tokenize(ExpressionNormalizer.normalize(raw))
        if (tokens.isEmpty()) throw MathEvalException.SyntaxError()
        val p = Parser(tokens)
        val res = p.parseAddSub()
        if (!p.isAtEnd()) throw MathEvalException.SyntaxError()
        return res
    }

    fun parseComparisonChain(raw: String): List<Triple<AlgExpr, CompareOp, AlgExpr>> {
        val norm = ExpressionNormalizer.normalize(raw).trim()
        if (norm.isEmpty()) throw MathEvalException.EmptyInput()

        // Scan top-level comparison operators outside parentheses/abs bars
        val parts = mutableListOf<String>()
        val ops = mutableListOf<CompareOp>()
        var parenDepth = 0
        var inAbs = false // track parity only at top-level? Better: track token-based split!
        // Use token-level splitting for 100% accuracy with |...|
        val rawSplits = splitComparisonTokens(norm)
        if (rawSplits.ops.isEmpty()) {
            throw MathEvalException.SyntaxError("علامت تساوی یا نامساوی (=، <، >، ≤، ≥) یافت نشد.")
        }
        val exprs = rawSplits.segments.map { parseExpression(it) }
        return rawSplits.ops.mapIndexed { idx, op -> Triple(exprs[idx], op, exprs[idx + 1]) }
    }

    private data class SplitResult(val segments: List<String>, val ops: List<CompareOp>)

    private fun splitComparisonTokens(norm: String): SplitResult {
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
                    segments.add(norm.substring(lastStart, i))
                    ops.add(CompareOp.LE)
                    i += 2
                    lastStart = i
                }
                parenDepth == 0 && i + 1 < norm.length && norm.substring(i, i + 2) == ">=" -> {
                    segments.add(norm.substring(lastStart, i))
                    ops.add(CompareOp.GE)
                    i += 2
                    lastStart = i
                }
                parenDepth == 0 && i + 1 < norm.length && norm.substring(i, i + 2) == "!=" -> {
                    segments.add(norm.substring(lastStart, i))
                    ops.add(CompareOp.NEQ)
                    i += 2
                    lastStart = i
                }
                parenDepth == 0 && ch == '=' -> {
                    segments.add(norm.substring(lastStart, i))
                    ops.add(CompareOp.EQ)
                    i++
                    lastStart = i
                }
                parenDepth == 0 && ch == '<' -> {
                    segments.add(norm.substring(lastStart, i))
                    ops.add(CompareOp.LT)
                    i++
                    lastStart = i
                }
                parenDepth == 0 && ch == '>' -> {
                    segments.add(norm.substring(lastStart, i))
                    ops.add(CompareOp.GT)
                    i++
                    lastStart = i
                }
                else -> i++
            }
        }
        segments.add(norm.substring(lastStart))
        if (segments.any { it.trim().isEmpty() }) {
            throw MathEvalException.SyntaxError("دو طرف رابطه ریاضی باید کامل باشد.")
        }
        return SplitResult(segments, ops)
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
                    } else if (word.length == 1) {
                        out.add(Tok.Ident(word))
                    } else {
                        // Implicit multiplication of adjacent single-letter variables like xy -> x * y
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

        fun parseAddSub(): AlgExpr {
            var left = parseMulDiv()
            while (true) {
                val t = peek()
                if (t is Tok.Op && (t.ch == '+' || t.ch == '-')) {
                    consume()
                    val right = parseMulDiv()
                    left = if (t.ch == '+') AlgExpr.Add(left, right) else AlgExpr.Sub(left, right)
                } else break
            }
            return left
        }

        private fun parseMulDiv(): AlgExpr {
            var left = parseUnary()
            while (true) {
                val t = peek()
                when {
                    t is Tok.Op && (t.ch == '*' || t.ch == '/') -> {
                        consume()
                        val right = parseUnary()
                        left = if (t.ch == '*') AlgExpr.Mul(left, right) else AlgExpr.Div(left, right)
                    }
                    t is Tok.LParen || t is Tok.Ident || t is Tok.Sqrt || (t is Tok.Bar && absDepth == 0) -> {
                        val right = parseUnary()
                        left = AlgExpr.Mul(left, right)
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseUnary(): AlgExpr {
            val t = peek()
            if (t is Tok.Op && (t.ch == '+' || t.ch == '-')) {
                consume()
                val inner = parseUnary()
                return if (t.ch == '-') AlgExpr.Neg(inner) else inner
            }
            return parsePower()
        }

        private fun parsePower(): AlgExpr {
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
                val n = expVal.num.toIntOrNull() ?: throw MathEvalException.UnsupportedError()
                if (n == 0) return AlgExpr.Const(BigRational.ONE)
                if (n == 1) return base
                val baseVars = mutableSetOf<String>()
                base.collectVariables(baseVars)
                if (baseVars.isNotEmpty()) {
                    throw MathEvalException.UnsupportedError("معادله با متغیر توان‌دار (درجه ۲ یا بالاتر) در حل‌کننده خطی پشتیبانی نمی‌شود.")
                }
                return AlgExpr.Const(base.evaluateAt(emptyMap()).pow(n))
            }
            return base
        }

        private fun parsePrimary(): AlgExpr {
            val t = peek() ?: throw MathEvalException.SyntaxError()
            return when (t) {
                is Tok.Num -> {
                    consume()
                    AlgExpr.Const(BigRational.parseDecimal(t.text))
                }
                is Tok.Ident -> {
                    consume()
                    AlgExpr.Var(t.text)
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
                        ?: throw MathEvalException.DomainError("ریشه دوم عدد منفی تعریف نشده است.")
                    if (simp.second != BigInteger.ONE) {
                        throw MathEvalException.UnsupportedError("رادیکال غیرگویا در معادله خطی دقیق پشتیبانی نمی‌شود.")
                    }
                    AlgExpr.Const(simp.first)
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
                    AlgExpr.Abs(v)
                }
                else -> throw MathEvalException.SyntaxError()
            }
        }
    }
}

object AlgebraSolverEngine {

    fun solve(rawInput: String): AlgebraResult {
        val norm = ExpressionNormalizer.normalize(rawInput).trim()
        if (norm.isEmpty()) throw MathEvalException.EmptyInput()

        val lines = norm.split('\n', ';').map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) throw MathEvalException.EmptyInput()

        val comparisons = lines.flatMap { AlgebraExprParser.parseComparisonChain(it) }
        val vars = mutableSetOf<String>()
        var anyAbs = false
        var anyInequality = false
        for ((l, op, r) in comparisons) {
            l.collectVariables(vars)
            r.collectVariables(vars)
            if (l.hasAbs() || r.hasAbs()) anyAbs = true
            if (op != CompareOp.EQ) anyInequality = true
        }

        if (vars.isEmpty()) {
            val allTrue = comparisons.all { (l, op, r) ->
                val diff = l.evaluateAt(emptyMap()) - r.evaluateAt(emptyMap())
                op.eval(diff)
            }
            return if (allTrue) AlgebraResult.InfiniteSolutions else AlgebraResult.NoSolution
        }

        if (anyInequality || anyAbs) {
            if (vars.size > 1) {
                throw MathEvalException.UnsupportedError("قدرمطلق و نامعادله در این بخش برای یک متغیر پشتیبانی می‌شود.")
            }
            val variable = vars.first()
            return solvePiecewise1D(variable, comparisons)
        }

        // Pure linear system (1, 2, or 3+ variables)
        if (vars.size > 3) {
            throw MathEvalException.UnsupportedError("حداکثر ۳ متغیر (مانند x, y, z) پشتیبانی می‌شود.")
        }
        val orderedVars = vars.sortedWith(compareBy<String> {
            when (it) {
                "x" -> 0
                "y" -> 1
                "z" -> 2
                else -> 3
            }
        }.thenBy { it })

        return solveLinearSystem(orderedVars, comparisons)
    }

    private fun solveLinearSystem(
        vars: List<String>,
        equations: List<Triple<AlgExpr, CompareOp, AlgExpr>>,
    ): AlgebraResult {
        val nCols = vars.size
        val rows = equations.map { (l, _, r) ->
            val form = LinearForm.fromAlgExpr(l) - LinearForm.fromAlgExpr(r)
            val row = Array(nCols + 1) { BigRational.ZERO }
            vars.forEachIndexed { idx, v ->
                row[idx] = form.coeffs[v] ?: BigRational.ZERO
            }
            row[nCols] = -form.constant
            row
        }.toMutableList()

        // Exact Gauss-Jordan RREF over BigRational
        var pivotRow = 0
        for (col in 0 until nCols) {
            var found = -1
            for (r in pivotRow until rows.size) {
                if (!rows[r][col].isZero) {
                    found = r
                    break
                }
            }
            if (found == -1) continue
            if (found != pivotRow) {
                val tmp = rows[pivotRow]
                rows[pivotRow] = rows[found]
                rows[found] = tmp
            }
            val pivotVal = rows[pivotRow][col]
            for (c in col..nCols) {
                rows[pivotRow][c] = rows[pivotRow][c] / pivotVal
            }
            for (r in rows.indices) {
                if (r != pivotRow && !rows[r][col].isZero) {
                    val factor = rows[r][col]
                    for (c in col..nCols) {
                        rows[r][c] = rows[r][c] - factor * rows[pivotRow][c]
                    }
                }
            }
            pivotRow++
        }

        // Check inconsistency: 0*x1 + ... + 0*xn = c with c != 0
        for (r in rows.indices) {
            val allZeroCoeffs = (0 until nCols).all { rows[r][it].isZero }
            if (allZeroCoeffs && !rows[r][nCols].isZero) {
                return AlgebraResult.NoSolution
            }
        }

        if (pivotRow < nCols) {
            return AlgebraResult.InfiniteSolutions
        }

        val solutions = vars.mapIndexed { idx, name ->
            name to rows[idx][nCols]
        }
        return AlgebraResult.VariableSolutions(solutions)
    }

    /**
     * Solves a conjunction of piecewise-linear comparisons in 1 variable exactly.
     */
    fun solvePiecewise1D(
        varName: String,
        comparisons: List<Triple<AlgExpr, CompareOp, AlgExpr>>,
    ): AlgebraResult {
        val intervals = solvePiecewiseIntervals(varName, comparisons)
        if (intervals.isEmpty()) return AlgebraResult.NoSolution

        val allEquations = comparisons.all { it.second == CompareOp.EQ }
        if (allEquations) {
            if (intervals.size == 1 && intervals[0].isAllReals) {
                return AlgebraResult.InfiniteSolutions
            }
            if (intervals.all { it.isPoint }) {
                return AlgebraResult.DiscreteValues(varName, intervals.map { it.lower!! })
            }
            return AlgebraResult.IntervalSolution(varName, intervals)
        }
        return AlgebraResult.IntervalSolution(varName, intervals)
    }

    fun solvePiecewiseIntervals(
        varName: String,
        comparisons: List<Triple<AlgExpr, CompareOp, AlgExpr>>,
    ): List<RealInterval> {
        var current = listOf(RealInterval.ALL_REALS)
        for ((left, op, right) in comparisons) {
            val diff = AlgExpr.Sub(left, right)
            val sol = solveSingleDiff(varName, diff, op)
            current = RealInterval.intersectLists(current, sol)
            if (current.isEmpty()) return emptyList()
        }
        return current
    }

    private fun solveSingleDiff(
        varName: String,
        diff: AlgExpr,
        op: CompareOp,
    ): List<RealInterval> {
        val breakpoints = collectBreakpoints(varName, diff).sorted().distinct()
        val boundaries = listOf<BigRational?>(null) + breakpoints + listOf<BigRational?>(null)
        val result = mutableListOf<RealInterval>()

        // Test every breakpoint directly
        for (bp in breakpoints) {
            val valAtBp = diff.evaluateAt(mapOf(varName to bp))
            if (op.eval(valAtBp)) {
                result.add(RealInterval.point(bp))
            }
        }

        // On each open interval (boundaries[i], boundaries[i+1]), every Abs has constant sign!
        for (i in 0 until boundaries.size - 1) {
            val low = boundaries[i]
            val high = boundaries[i + 1]
            val sample = pickSampleBetween(low, high)
            val linear = collapseAbsOnSample(diff, varName, sample)
            val (a, b) = linear.toLinear1D(varName) // expression is a*x + b
            val openMatch = solveLinearOpenInterval(a, b, op, low, high)
            result.addAll(openMatch)
        }

        return RealInterval.mergeAndNormalize(result)
    }

    private fun collectBreakpoints(varName: String, expr: AlgExpr): List<BigRational> {
        return when (expr) {
            is AlgExpr.Const, is AlgExpr.Var -> emptyList()
            is AlgExpr.Neg -> collectBreakpoints(varName, expr.inner)
            is AlgExpr.Add -> collectBreakpoints(varName, expr.left) + collectBreakpoints(varName, expr.right)
            is AlgExpr.Sub -> collectBreakpoints(varName, expr.left) + collectBreakpoints(varName, expr.right)
            is AlgExpr.Mul -> collectBreakpoints(varName, expr.left) + collectBreakpoints(varName, expr.right)
            is AlgExpr.Div -> collectBreakpoints(varName, expr.left) + collectBreakpoints(varName, expr.right)
            is AlgExpr.Abs -> {
                val innerBps = collectBreakpoints(varName, expr.inner).sorted().distinct()
                val bounds = listOf<BigRational?>(null) + innerBps + listOf<BigRational?>(null)
                val newBps = mutableListOf<BigRational>()
                newBps.addAll(innerBps)
                for (bp in innerBps) {
                    if (expr.inner.evaluateAt(mapOf(varName to bp)).isZero) {
                        newBps.add(bp)
                    }
                }
                for (i in 0 until bounds.size - 1) {
                    val low = bounds[i]
                    val high = bounds[i + 1]
                    val sample = pickSampleBetween(low, high)
                    val linear = collapseAbsOnSample(expr.inner, varName, sample)
                    val (a, b) = linear.toLinear1D(varName)
                    if (!a.isZero) {
                        val root = -b / a
                        val inOpen = (low == null || root > low) && (high == null || root < high)
                        if (inOpen) newBps.add(root)
                    }
                }
                newBps
            }
        }
    }

    private fun collapseAbsOnSample(expr: AlgExpr, varName: String, sample: BigRational): LinearForm {
        return when (expr) {
            is AlgExpr.Const -> LinearForm(emptyMap(), expr.value)
            is AlgExpr.Var -> LinearForm(mapOf(expr.name to BigRational.ONE), BigRational.ZERO)
            is AlgExpr.Neg -> -collapseAbsOnSample(expr.inner, varName, sample)
            is AlgExpr.Add -> collapseAbsOnSample(expr.left, varName, sample) + collapseAbsOnSample(expr.right, varName, sample)
            is AlgExpr.Sub -> collapseAbsOnSample(expr.left, varName, sample) - collapseAbsOnSample(expr.right, varName, sample)
            is AlgExpr.Mul -> {
                val l = collapseAbsOnSample(expr.left, varName, sample)
                val r = collapseAbsOnSample(expr.right, varName, sample)
                when {
                    l.coeffs.isEmpty() -> r.scale(l.constant)
                    r.coeffs.isEmpty() -> l.scale(r.constant)
                    else -> throw MathEvalException.UnsupportedError("ضرب متغیرها در این بخش پشتیبانی نمی‌شود.")
                }
            }
            is AlgExpr.Div -> {
                val l = collapseAbsOnSample(expr.left, varName, sample)
                val r = collapseAbsOnSample(expr.right, varName, sample)
                if (r.coeffs.isNotEmpty()) throw MathEvalException.UnsupportedError("تقسیم بر متغیر پشتیبانی نمی‌شود.")
                if (r.constant.isZero) throw MathEvalException.DivisionByZero()
                l.scale(BigRational.ONE / r.constant)
            }
            is AlgExpr.Abs -> {
                val innerLinear = collapseAbsOnSample(expr.inner, varName, sample)
                val valAtSample = expr.inner.evaluateAt(mapOf(varName to sample))
                if (valAtSample.signum >= 0) innerLinear else -innerLinear
            }
        }
    }

    private fun pickSampleBetween(low: BigRational?, high: BigRational?): BigRational = when {
        low == null && high == null -> BigRational.ZERO
        low == null -> high!! - BigRational.ONE
        high == null -> low + BigRational.ONE
        else -> (low + high) / BigRational.of(2)
    }

    private fun solveLinearOpenInterval(
        a: BigRational,
        b: BigRational,
        op: CompareOp,
        low: BigRational?,
        high: BigRational?,
    ): List<RealInterval> {
        val openRegion = RealInterval(low, false, high, false)
        if (a.isZero) {
            return if (op.eval(b)) listOf(openRegion) else emptyList()
        }
        val root = -b / a
        val rootInOpen = (low == null || root > low) && (high == null || root < high)
        val regionForSign = when (op) {
            CompareOp.EQ -> return if (rootInOpen) listOf(RealInterval.point(root)) else emptyList()
            CompareOp.NEQ -> {
                return if (!rootInOpen) {
                    listOf(openRegion)
                } else {
                    listOf(
                        RealInterval(low, false, root, false),
                        RealInterval(root, false, high, false),
                    )
                }
            }
            CompareOp.LT, CompareOp.LE -> {
                if (a.signum > 0) RealInterval(null, false, root, op == CompareOp.LE)
                else RealInterval(root, op == CompareOp.LE, null, false)
            }
            CompareOp.GT, CompareOp.GE -> {
                if (a.signum > 0) RealInterval(root, op == CompareOp.GE, null, false)
                else RealInterval(null, false, root, op == CompareOp.GE)
            }
        }
        return RealInterval.intersectLists(listOf(openRegion), listOf(regionForSign))
    }
}
