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

enum class AlgebraMode(val persianLabel: String) {
    AUTO("حل / خودکار"),
    SIMPLIFY("ساده و بسط"),
    FACTOR("تجزیه"),
}

data class AlgebraSolveResponse(
    val result: AlgebraResult,
    val steps: List<AlgebraSolutionStep> = emptyList(),
)

sealed class AlgebraResult {
    data class VariableSolutions(val assignments: List<Pair<String, BigRational>>) : AlgebraResult() {
        fun format(): String = assignments.joinToString("\n") { (v, r) -> "$v = ${r.toExactString()}" }
    }

    data class DiscreteValues(val variable: String, val values: List<BigRational>) : AlgebraResult() {
        fun format(): String = values.joinToString("  یا  ") { "$variable = ${it.toExactString()}" }
    }

    data class ExpressionResult(
        val expression: String,
        val isFactored: Boolean = false,
    ) : AlgebraResult() {
        fun format(): String = expression
    }

    data class ParametricSolution(
        val variable: String,
        val condition: String,
        val generalSolution: String,
        val specialCases: List<String> = emptyList(),
    ) : AlgebraResult() {
        fun format(): String = buildString {
            append("$condition  ⇒  $variable = $generalSolution")
            if (specialCases.isNotEmpty()) {
                append("\n")
                append(specialCases.joinToString("\n"))
            }
        }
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
        is ExpressionResult -> format()
        is ParametricSolution -> format()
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
 * Preserved for SetVisualizerEngine inequality solving and 1D absolute-value equation solving.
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

    private val primaryUnknownOrder = setOf("x", "y", "z")

    fun solve(
        rawInput: String,
        mode: AlgebraMode = AlgebraMode.AUTO,
    ): AlgebraResult = solveWithSteps(rawInput, mode, includeSteps = false).result

    fun solveWithSteps(
        rawInput: String,
        mode: AlgebraMode = AlgebraMode.AUTO,
        includeSteps: Boolean = true,
    ): AlgebraSolveResponse {
        val norm = ExpressionNormalizer.normalize(rawInput).trim()
        if (norm.isEmpty()) throw MathEvalException.EmptyInput()

        val lines = norm.split('\n', ';').map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) throw MathEvalException.EmptyInput()

        // Explicitly reject inequalities in the Algebra module
        val comparisonLines = mutableListOf<List<SymExprParser.ComparisonSegment>>()
        val plainExprLines = mutableListOf<String>()

        for (line in lines) {
            if (SymExprParser.hasTopLevelComparison(line)) {
                val segs = SymExprParser.parseComparisonChain(line)
                if (segs.any { it.op != CompareOp.EQ }) {
                    throw MathEvalException.UnsupportedError(
                        "حل نامعادلات در بخش «حل معادله» پشتیبانی نمی‌شود. برای نامعادله‌ها از بخش «مجموعه‌ها» استفاده کنید."
                    )
                }
                comparisonLines.add(segs)
            } else {
                plainExprLines.add(line)
            }
        }

        // Case 1: Pure expression or Expression + Substitution assignments (e.g. `3x + 5; x = 2`)
        if (plainExprLines.isNotEmpty()) {
            return solveExpressionOrSubstitution(
                plainExprLines = plainExprLines,
                assignmentLines = comparisonLines,
                mode = mode,
                includeSteps = includeSteps,
            )
        }

        // All lines are equations (`=`)
        val equations = comparisonLines.flatten()
        if (equations.isEmpty()) throw MathEvalException.EmptyInput()

        val allVars = linkedSetOf<String>()
        var anyAbs = false
        var anyVarDenom = false
        for (eq in equations) {
            eq.left.collectVariables(allVars)
            eq.right.collectVariables(allVars)
            if (eq.left.hasAbs() || eq.right.hasAbs()) anyAbs = true
            if (eq.left.hasVariableInDenominator() || eq.right.hasVariableInDenominator()) anyVarDenom = true
        }

        // Constant identity / contradiction
        if (allVars.isEmpty()) {
            val steps = mutableListOf<AlgebraSolutionStep>()
            val allTrue = equations.all { eq ->
                val lVal = eq.left.evaluateAt(emptyMap())
                val rVal = eq.right.evaluateAt(emptyMap())
                if (includeSteps) {
                    steps.add(
                        AlgebraSolutionStep(
                            description = "محاسبه مقدار عددی دو طرف تساوی",
                            mathExpression = "${lVal.toExactString()} = ${rVal.toExactString()}",
                        )
                    )
                }
                lVal == rVal
            }
            val result = if (allTrue) AlgebraResult.InfiniteSolutions else AlgebraResult.NoSolution
            if (includeSteps) {
                steps.add(
                    AlgebraSolutionStep(
                        description = if (allTrue) {
                            "دو طرف همواره برابرند؛ بنابراین معادله بی‌شمار جواب دارد."
                        } else {
                            "تساوی نادرست است؛ بنابراین معادله جواب ندارد."
                        }
                    )
                )
            }
            return AlgebraSolveResponse(result, if (includeSteps) steps else emptyList())
        }

        // Absolute-value equations
        if (anyAbs) {
            if (anyVarDenom) {
                throw MathEvalException.UnsupportedError("ترکیب قدرمطلق و کسر با متغیر در مخرج در این بخش پشتیبانی نمی‌شود.")
            }
            if (allVars.size > 1) {
                throw MathEvalException.UnsupportedError("معادلات قدرمطلق در این بخش فقط برای یک متغیر پشتیبانی می‌شود.")
            }
            val varName = allVars.first()
            return solveAbsEquationsWithSteps(varName, equations, includeSteps)
        }

        // Rational equations (variable in denominator)
        if (anyVarDenom) {
            if (equations.size > 1 || allVars.size > 1) {
                throw MathEvalException.UnsupportedError("معادلات گویا (کسری با متغیر در مخرج) برای یک معادله و یک متغیر پشتیبانی می‌شود.")
            }
            val varName = allVars.first()
            return solveRationalEquationWithSteps(varName, equations.first(), includeSteps)
        }

        // Single polynomial/linear equation vs multi-equation system
        if (equations.size == 1) {
            return solveSinglePolynomialEquation(equations.first(), includeSteps)
        }

        return solveLinearSystemEntry(equations, allVars, includeSteps)
    }

    // -------------------------------------------------------------------------
    // 1. Algebraic Expressions: Simplification, Expansion, Factorization, Substitution
    // -------------------------------------------------------------------------

    private fun solveExpressionOrSubstitution(
        plainExprLines: List<String>,
        assignmentLines: List<List<SymExprParser.ComparisonSegment>>,
        mode: AlgebraMode,
        includeSteps: Boolean,
    ): AlgebraSolveResponse {
        if (plainExprLines.size > 1) {
            throw MathEvalException.SyntaxError("برای حل دستگاه، هر خط باید یک معادله با علامت = باشد.")
        }
        val targetExpr = SymExprParser.parseExpression(plainExprLines.first())
        val steps = mutableListOf<AlgebraSolutionStep>()

        // Substitution case: e.g. `3x + 5; x = 2` or `y = x + 1; x = 2; y + x`
        if (assignmentLines.isNotEmpty()) {
            val pending = mutableListOf<Pair<String, SymExpr>>()
            for (chain in assignmentLines) {
                if (chain.size != 1) {
                    throw MathEvalException.SyntaxError("ساختار مقداردهی متغیر نامعتبر است.")
                }
                val seg = chain.first()
                val varNode = seg.left as? SymExpr.Var
                    ?: throw MathEvalException.SyntaxError("در جایگذاری، سمت چپ باید نام یک متغیر باشد (مانند x = 2).")
                pending.add(varNode.name to seg.right)
            }
            val env = linkedMapOf<String, BigRational>()
            var remaining = pending.toMutableList()
            while (remaining.isNotEmpty()) {
                var progressed = false
                val nextRemaining = mutableListOf<Pair<String, SymExpr>>()
                for ((name, rhsExpr) in remaining) {
                    val needed = linkedSetOf<String>()
                    rhsExpr.collectVariables(needed)
                    if (needed.all { it in env }) {
                        env[name] = rhsExpr.evaluateAt(env)
                        progressed = true
                    } else {
                        nextRemaining.add(name to rhsExpr)
                    }
                }
                if (!progressed) {
                    val unresolved = nextRemaining.first().second
                    // Triggers exact missing-variable error
                    unresolved.evaluateAt(env)
                }
                remaining = nextRemaining
            }

            if (includeSteps) {
                val assignText = env.entries.joinToString("، ") { "${it.key} = ${it.value.toExactString()}" }
                steps.add(
                    AlgebraSolutionStep(
                        description = "مقدار متغیرها در عبارت جایگذاری می‌شود ($assignText)",
                        mathExpression = targetExpr.formatSubstitutedPreview(env),
                    )
                )
            }
            val value = targetExpr.evaluateAt(env)
            if (includeSteps) {
                steps.add(
                    AlgebraSolutionStep(
                        description = "محاسبه و ساده‌سازی حاصل نهایی",
                        mathExpression = value.toExactString(),
                    )
                )
            }
            return AlgebraSolveResponse(
                result = AlgebraResult.ExpressionResult(value.toExactString()),
                steps = if (includeSteps) steps else emptyList(),
            )
        }

        // Pure expression (no `=`)
        val vars = linkedSetOf<String>()
        targetExpr.collectVariables(vars)
        if (vars.isEmpty()) {
            val value = targetExpr.evaluateAt(emptyMap())
            if (includeSteps) {
                steps.add(
                    AlgebraSolutionStep(
                        description = "محاسبه مقدار عددی عبارت",
                        mathExpression = value.toExactString(),
                    )
                )
            }
            return AlgebraSolveResponse(
                result = AlgebraResult.ExpressionResult(value.toExactString()),
                steps = if (includeSteps) steps else emptyList(),
            )
        }

        if (targetExpr.hasAbs()) {
            throw MathEvalException.UnsupportedError("برای حل معادله قدرمطلق، علامت تساوی (=) وارد کنید.")
        }

        // Rational expression (variable in denominator)
        if (targetExpr.hasVariableInDenominator()) {
            val rp = RationalPoly.fromSymExpr(targetExpr).reduce()
            val formatted = if (mode == AlgebraMode.FACTOR) {
                formatFactoredRational(rp, steps, includeSteps)
            } else {
                if (includeSteps) {
                    steps.add(
                        AlgebraSolutionStep(
                            description = "مخرج‌مشترک و ساده کردن عبارت کسری",
                            mathExpression = rp.format(),
                        )
                    )
                }
                rp.format()
            }
            return AlgebraSolveResponse(
                result = AlgebraResult.ExpressionResult(formatted, isFactored = mode == AlgebraMode.FACTOR),
                steps = if (includeSteps) steps else emptyList(),
            )
        }

        val poly = Polynomial.fromSymExprOrNull(targetExpr)
            ?: throw MathEvalException.UnsupportedError()

        if (mode == AlgebraMode.FACTOR) {
            val facRes = PolynomialFactorizer.factorize(poly)
            return AlgebraSolveResponse(
                result = AlgebraResult.ExpressionResult(facRes.formatted, isFactored = true),
                steps = if (includeSteps) facRes.steps else emptyList(),
            )
        }

        // AUTO or SIMPLIFY: expand products/powers and combine like terms
        val simplified = poly.format()
        if (includeSteps) {
            steps.add(
                AlgebraSolutionStep(
                    description = "بسط پرانتزها، توان‌ها و جمع جملات متشابه",
                    mathExpression = simplified,
                )
            )
        }
        return AlgebraSolveResponse(
            result = AlgebraResult.ExpressionResult(simplified, isFactored = false),
            steps = if (includeSteps) steps else emptyList(),
        )
    }

    private fun formatFactoredRational(
        rp: RationalPoly,
        steps: MutableList<AlgebraSolutionStep>,
        includeSteps: Boolean,
    ): String {
        val numFac = PolynomialFactorizer.factorize(rp.num)
        val denFac = PolynomialFactorizer.factorize(rp.den)
        val resultStr = if (rp.den == Polynomial.ONE) {
            numFac.formatted
        } else {
            val nStr = if (numFac.wasFactored || rp.num.terms.size <= 1) numFac.formatted else "(${numFac.formatted})"
            val dStr = if (denFac.wasFactored || rp.den.terms.size <= 1) denFac.formatted else "(${denFac.formatted})"
            "$nStr / $dStr"
        }
        if (includeSteps) {
            steps.add(
                AlgebraSolutionStep(
                    description = "ساده‌سازی و تجزیه صورت و مخرج عبارت گویا",
                    mathExpression = resultStr,
                )
            )
        }
        return resultStr
    }

    // -------------------------------------------------------------------------
    // 2. Single Polynomial / Linear / Parametric Linear Equation (Degree <= 1)
    // -------------------------------------------------------------------------

    private fun solveSinglePolynomialEquation(
        eq: SymExprParser.ComparisonSegment,
        includeSteps: Boolean,
    ): AlgebraSolveResponse {
        val lhsPoly = Polynomial.fromSymExprOrNull(eq.left)
            ?: throw MathEvalException.UnsupportedError()
        val rhsPoly = Polynomial.fromSymExprOrNull(eq.right)
            ?: throw MathEvalException.UnsupportedError()
        val diff = lhsPoly - rhsPoly
        val steps = mutableListOf<AlgebraSolutionStep>()

        if (includeSteps) {
            steps.add(
                AlgebraSolutionStep(
                    description = "بسط و ساده‌سازی دو طرف معادله",
                    mathExpression = "${lhsPoly.format()} = ${rhsPoly.format()}",
                )
            )
        }

        if (diff.isZero) {
            if (includeSteps) {
                steps.add(
                    AlgebraSolutionStep(
                        description = "با انتقال همه جملات به یک طرف، عبارت 0 = 0 حاصل می‌شود؛ بنابراین معادله بی‌شمار جواب دارد.",
                        mathExpression = "0 = 0",
                    )
                )
            }
            return AlgebraSolveResponse(AlgebraResult.InfiniteSolutions, if (includeSteps) steps else emptyList())
        }

        if (diff.isConstant) {
            if (includeSteps) {
                steps.add(
                    AlgebraSolutionStep(
                        description = "پس از ساده‌سازی به تساوی نادرست می‌رسیم؛ بنابراین معادله جواب ندارد.",
                        mathExpression = "${diff.format()} = 0",
                    )
                )
            }
            return AlgebraSolveResponse(AlgebraResult.NoSolution, if (includeSteps) steps else emptyList())
        }

        val vars = diff.variables()
        if (vars.size == 1) {
            val v = vars.first()
            val deg = diff.degreeIn(v)
            if (deg > 1) {
                throw MathEvalException.UnsupportedError(
                    "حل معادلات درجه ۲ و بالاتر در این بخش پشتیبانی نمی‌شود (فقط معادلات درجه یک)."
                )
            }
            val a = diff.coeffOfPowerIn(v, 1).constantValue()
            val b = diff.coeffOfPowerIn(v, 0).constantValue()
            val rhsConst = -b
            val root = rhsConst / a

            if (includeSteps) {
                val lhsTerm = Polynomial(mapOf(Monomial.single(v, 1) to a)).format()
                steps.add(
                    AlgebraSolutionStep(
                        description = "انتقال جملات متغیر به سمت چپ و اعداد معلوم به سمت راست",
                        mathExpression = "$lhsTerm = ${rhsConst.toExactString()}",
                    )
                )
                if (!a.isOne) {
                    steps.add(
                        AlgebraSolutionStep(
                            description = "تقسیم دو طرف بر ضریب متغیر (${a.toExactString()})",
                            mathExpression = "$v = ${root.toExactString()}",
                        )
                    )
                }
            }
            return AlgebraSolveResponse(
                result = AlgebraResult.VariableSolutions(listOf(v to root)),
                steps = if (includeSteps) steps else emptyList(),
            )
        }

        // Multi-variable single equation: check parametric linear vs underdetermined
        val unknowns = vars.filter { it in primaryUnknownOrder }
        val params = vars.filter { it !in primaryUnknownOrder }

        if (unknowns.size == 1 && params.isNotEmpty()) {
            val u = unknowns.first()
            if (diff.degreeIn(u) > 1) {
                throw MathEvalException.UnsupportedError(
                    "حل معادلات درجه ۲ و بالاتر در این بخش پشتیبانی نمی‌شود (فقط معادلات درجه یک)."
                )
            }
            val pPoly = diff.coeffOfPowerIn(u, 1)
            val qPoly = diff.coeffOfPowerIn(u, 0)
            val rhsPoly = -qPoly

            if (includeSteps) {
                val pFormatted = if (pPoly.terms.size > 1) "(${pPoly.format()})$u" else "${pPoly.format()}$u"
                steps.add(
                    AlgebraSolutionStep(
                        description = "جدا کردن ضریب مجهول ($u) و انتقال سایر جملات به سمت راست",
                        mathExpression = "$pFormatted = ${rhsPoly.format()}",
                    )
                )
            }

            if (pPoly.isConstant) {
                val c = pPoly.constantValue()
                val solvedRhs = rhsPoly.scale(BigRational.ONE / c).format()
                if (includeSteps) {
                    steps.add(
                        AlgebraSolutionStep(
                            description = "تقسیم دو طرف بر ${c.toExactString()}",
                            mathExpression = "$u = $solvedRhs",
                        )
                    )
                }
                return AlgebraSolveResponse(
                    result = AlgebraResult.ExpressionResult("$u = $solvedRhs"),
                    steps = if (includeSteps) steps else emptyList(),
                )
            }

            // General parametric case: P(params) * u = -Q(params)
            val reduced = RationalPoly(rhsPoly, pPoly).reduce()
            val generalSol = reduced.format()
            val condition = buildNonZeroCondition(pPoly)
            val specialCases = buildParametricSpecialCases(u, pPoly, rhsPoly)

            if (includeSteps) {
                steps.add(
                    AlgebraSolutionStep(
                        description = "بررسی شرط ناصفر بودن ضریب مجهول ($condition) و تقسیم دو طرف",
                        mathExpression = "$u = $generalSol",
                    )
                )
                for (sc in specialCases) {
                    steps.add(AlgebraSolutionStep(description = sc))
                }
            }

            return AlgebraSolveResponse(
                result = AlgebraResult.ParametricSolution(
                    variable = u,
                    condition = condition,
                    generalSolution = generalSol,
                    specialCases = specialCases,
                ),
                steps = if (includeSteps) steps else emptyList(),
            )
        }

        // Otherwise 2+ unknowns in 1 equation -> Underdetermined! Check degree <= 1 first.
        if (diff.totalDegree() > 1) {
            throw MathEvalException.UnsupportedError(
                "حل معادلات درجه ۲ و بالاتر (یا ضرب متغیرها) در این بخش پشتیبانی نمی‌شود."
            )
        }
        if (includeSteps) {
            steps.add(
                AlgebraSolutionStep(
                    description = "یک معادله با ${vars.size} مجهول (${vars.joinToString(", ")}) دستگاه نامعین است و جواب یکتا ندارد (بی‌شمار جواب دارد).",
                    mathExpression = "${diff.format()} = 0",
                )
            )
        }
        return AlgebraSolveResponse(AlgebraResult.InfiniteSolutions, if (includeSteps) steps else emptyList())
    }

    private fun buildNonZeroCondition(pPoly: Polynomial): String {
        val vars = pPoly.variables()
        if (vars.size == 1 && pPoly.degreeIn(vars.first()) == 1) {
            val v = vars.first()
            val a = pPoly.coeffOfPowerIn(v, 1).constantValue()
            val b = pPoly.coeffOfPowerIn(v, 0).constantValue()
            val root = -b / a
            return "$v ≠ ${root.toExactString()}"
        }
        return "${pPoly.format()} ≠ 0"
    }

    private fun buildParametricSpecialCases(
        u: String,
        pPoly: Polynomial,
        rhsPoly: Polynomial,
    ): List<String> {
        val pVars = pPoly.variables()
        if (pVars.size != 1 || pPoly.degreeIn(pVars.first()) != 1) return emptyList()
        val pVar = pVars.first()
        val a = pPoly.coeffOfPowerIn(pVar, 1).constantValue()
        val b = pPoly.coeffOfPowerIn(pVar, 0).constantValue()
        val zeroVal = -b / a

        val rhsVars = rhsPoly.variables()
        return if (rhsVars.isEmpty()) {
            val c = rhsPoly.constantValue()
            if (c.isZero) {
                listOf("اگر $pVar = ${zeroVal.toExactString()}: 0$u = 0 ⇐ بی‌شمار جواب")
            } else {
                listOf("اگر $pVar = ${zeroVal.toExactString()}: 0$u = ${c.toExactString()} ⇐ جواب ندارد")
            }
        } else if (rhsVars == setOf(pVar)) {
            val rhsAtZero = rhsPoly.evaluateAt(mapOf(pVar to zeroVal))
            if (rhsAtZero.isZero) {
                listOf("اگر $pVar = ${zeroVal.toExactString()}: 0$u = 0 ⇐ بی‌شمار جواب")
            } else {
                listOf("اگر $pVar = ${zeroVal.toExactString()}: 0$u = ${rhsAtZero.toExactString()} ⇐ جواب ندارد")
            }
        } else {
            val rhsClean = rhsPoly.format()
            listOf(
                "اگر $pVar = ${zeroVal.toExactString()} و $rhsClean = 0: بی‌شمار جواب",
                "اگر $pVar = ${zeroVal.toExactString()} و $rhsClean ≠ 0: جواب ندارد",
            )
        }
    }

    // -------------------------------------------------------------------------
    // 3. Systems of 2x2 and 3x3 Linear Equations (Gauss-Jordan RREF + Steps)
    // -------------------------------------------------------------------------

    private fun solveLinearSystemEntry(
        equations: List<SymExprParser.ComparisonSegment>,
        allVars: Set<String>,
        includeSteps: Boolean,
    ): AlgebraSolveResponse {
        if (allVars.size > 3) {
            throw MathEvalException.UnsupportedError("حداکثر ۳ مجهول (مانند x, y, z) پشتیبانی می‌شود.")
        }
        val orderedVars = allVars.sortedWith(compareBy<String> {
            when (it) {
                "x" -> 0
                "y" -> 1
                "z" -> 2
                else -> 3
            }
        }.thenBy { it })

        val steps = mutableListOf<AlgebraSolutionStep>()
        val nCols = orderedVars.size
        val rows = equations.map { eq ->
            val lPoly = Polynomial.fromSymExprOrNull(eq.left)
                ?: throw MathEvalException.UnsupportedError()
            val rPoly = Polynomial.fromSymExprOrNull(eq.right)
                ?: throw MathEvalException.UnsupportedError()
            val diff = lPoly - rPoly
            if (diff.totalDegree() > 1) {
                throw MathEvalException.UnsupportedError(
                    "دستگاه شامل معادله غیرخطی (درجه ۲ یا بالاتر) است و در این بخش پشتیبانی نمی‌شود."
                )
            }
            val row = Array(nCols + 1) { BigRational.ZERO }
            orderedVars.forEachIndexed { idx, v ->
                row[idx] = diff.coeffOfPowerIn(v, 1).constantValue()
            }
            row[nCols] = -diff.constantValue()
            row
        }.toMutableList()

        if (includeSteps) {
            val stdForm = rows.joinToString("\n") { formatLinearRow(orderedVars, it) }
            steps.add(
                AlgebraSolutionStep(
                    description = "مرتب‌سازی معادلات دستگاه به شکل استاندارد",
                    mathExpression = stdForm,
                )
            )
        }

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
            if (!pivotVal.isOne) {
                for (c in col..nCols) {
                    rows[pivotRow][c] = rows[pivotRow][c] / pivotVal
                }
            }
            var eliminatedAny = false
            for (r in rows.indices) {
                if (r != pivotRow && !rows[r][col].isZero) {
                    val factor = rows[r][col]
                    for (c in col..nCols) {
                        rows[r][c] = rows[r][c] - factor * rows[pivotRow][c]
                    }
                    eliminatedAny = true
                }
            }
            if (includeSteps && eliminatedAny) {
                val varName = orderedVars[col]
                steps.add(
                    AlgebraSolutionStep(
                        description = "حذف متغیر $varName از سایر معادلات",
                        mathExpression = rows.joinToString("\n") { formatLinearRow(orderedVars, it) },
                    )
                )
            }
            pivotRow++
        }

        // Check inconsistency: 0 = c with c != 0
        for (r in rows.indices) {
            val allZeroCoeffs = (0 until nCols).all { rows[r][it].isZero }
            if (allZeroCoeffs && !rows[r][nCols].isZero) {
                if (includeSteps) {
                    steps.add(
                        AlgebraSolutionStep(
                            description = "به معادله متناقض می‌رسیم؛ بنابراین دستگاه جواب ندارد.",
                            mathExpression = "0 = ${rows[r][nCols].toExactString()}",
                        )
                    )
                }
                return AlgebraSolveResponse(AlgebraResult.NoSolution, if (includeSteps) steps else emptyList())
            }
        }

        // Check underdetermined / linearly dependent equations
        if (pivotRow < nCols) {
            if (includeSteps) {
                steps.add(
                    AlgebraSolutionStep(
                        description = "تعداد معادلات مستقل ($pivotRow) کمتر از تعداد مجهولات ($nCols) است؛ دستگاه نامعین است و جواب یکتا ندارد (بی‌شمار جواب دارد).",
                    )
                )
            }
            return AlgebraSolveResponse(AlgebraResult.InfiniteSolutions, if (includeSteps) steps else emptyList())
        }

        val solutions = orderedVars.mapIndexed { idx, name ->
            name to rows[idx][nCols]
        }
        if (includeSteps) {
            steps.add(
                AlgebraSolutionStep(
                    description = "به دست آوردن مقدار یکتای هر مجهول",
                    mathExpression = solutions.joinToString("\n") { "${it.first} = ${it.second.toExactString()}" },
                )
            )
        }
        return AlgebraSolveResponse(
            result = AlgebraResult.VariableSolutions(solutions),
            steps = if (includeSteps) steps else emptyList(),
        )
    }

    private fun formatLinearRow(vars: List<String>, row: Array<BigRational>): String {
        val lhsTerms = mutableMapOf<Monomial, BigRational>()
        vars.forEachIndexed { idx, v ->
            if (!row[idx].isZero) lhsTerms[Monomial.single(v, 1)] = row[idx]
        }
        val lhsStr = Polynomial.of(lhsTerms).format()
        return "$lhsStr = ${row[vars.size].toExactString()}"
    }

    // -------------------------------------------------------------------------
    // 4. Absolute-Value Equations (Multiple solutions, no solution, verification)
    // -------------------------------------------------------------------------

    private fun solveAbsEquationsWithSteps(
        varName: String,
        equations: List<SymExprParser.ComparisonSegment>,
        includeSteps: Boolean,
    ): AlgebraSolveResponse {
        val algComparisons = equations.map { eq ->
            val l = eq.left.toAlgExprOrNull()
                ?: throw MathEvalException.UnsupportedError("حل معادلات درجه ۲ و بالاتر در این بخش پشتیبانی نمی‌شود (فقط معادلات درجه یک).")
            val r = eq.right.toAlgExprOrNull()
                ?: throw MathEvalException.UnsupportedError("حل معادلات درجه ۲ و بالاتر در این بخش پشتیبانی نمی‌شود (فقط معادلات درجه یک).")
            Triple(l, CompareOp.EQ, r)
        }

        val steps = mutableListOf<AlgebraSolutionStep>()
        val firstEq = equations.first()

        // Generate intuitive Grade 9 steps for single simple |A(x)| = c when applicable
        val simpleAbsHandled = if (includeSteps && equations.size == 1) {
            tryAddSimpleAbsSteps(varName, firstEq.left, firstEq.right, steps)
        } else false

        val intervals = solvePiecewiseIntervals(varName, algComparisons)
        if (intervals.isEmpty()) {
            if (includeSteps && !simpleAbsHandled) {
                steps.add(
                    AlgebraSolutionStep(
                        description = "بررسی تمام بازه‌های علامت قدرمطلق؛ هیچ مقداری معادله را برقرار نمی‌کند (جواب ندارد)."
                    )
                )
            }
            return AlgebraSolveResponse(AlgebraResult.NoSolution, if (includeSteps) steps else emptyList())
        }

        if (intervals.size == 1 && intervals[0].isAllReals) {
            if (includeSteps) {
                steps.add(
                    AlgebraSolutionStep(
                        description = "در تمام بازه‌ها دو طرف معادله همواره برابرند؛ بنابراین بی‌شمار جواب دارد."
                    )
                )
            }
            return AlgebraSolveResponse(AlgebraResult.InfiniteSolutions, if (includeSteps) steps else emptyList())
        }

        if (intervals.all { it.isPoint }) {
            val roots = intervals.map { it.lower!! }
            if (includeSteps && !simpleAbsHandled) {
                val bps = collectBreakpoints(varName, AlgExpr.Sub(algComparisons[0].first, algComparisons[0].third))
                    .sorted()
                    .distinct()
                if (bps.isNotEmpty()) {
                    steps.add(
                        AlgebraSolutionStep(
                            description = "یافتن نقاط بحرانی (ریشه‌های داخل قدرمطلق) و بررسی علامت در هر بازه",
                            mathExpression = bps.joinToString(", ") { "$varName = ${it.toExactString()}" },
                        )
                    )
                }
                steps.add(
                    AlgebraSolutionStep(
                        description = "بررسی و راستی‌آزمایی جواب‌ها در معادله اصلی",
                        mathExpression = roots.joinToString("  ,  ") { "$varName = ${it.toExactString()}" },
                    )
                )
            }
            return AlgebraSolveResponse(
                result = AlgebraResult.DiscreteValues(varName, roots),
                steps = if (includeSteps) steps else emptyList(),
            )
        }

        if (includeSteps) {
            steps.add(
                AlgebraSolutionStep(
                    description = "بازه جواب‌هایی که معادله قدرمطلق را برقرار می‌کنند",
                    mathExpression = intervals.joinToString(" ∪ ") { it.formatNotation() },
                )
            )
        }
        return AlgebraSolveResponse(
            result = AlgebraResult.IntervalSolution(varName, intervals),
            steps = if (includeSteps) steps else emptyList(),
        )
    }

    private fun tryAddSimpleAbsSteps(
        varName: String,
        left: SymExpr,
        right: SymExpr,
        steps: MutableList<AlgebraSolutionStep>,
    ): Boolean {
        val (absInner, constSide) = when {
            left is SymExpr.Abs && !left.inner.hasAbs() && isConstantExpr(right) ->
                left.inner to right.evaluateAt(emptyMap())
            right is SymExpr.Abs && !right.inner.hasAbs() && isConstantExpr(left) ->
                right.inner to left.evaluateAt(emptyMap())
            else -> return false
        }
        val innerPoly = Polynomial.fromSymExprOrNull(absInner) ?: return false
        if (innerPoly.degreeIn(varName) != 1) return false
        val a = innerPoly.coeffOfPowerIn(varName, 1).constantValue()
        val b = innerPoly.coeffOfPowerIn(varName, 0).constantValue()

        return when {
            constSide.signum < 0 -> {
                steps.add(
                    AlgebraSolutionStep(
                        description = "چون حاصل قدرمطلق نمی‌تواند منفی باشد (${constSide.toExactString()} < 0)، معادله جواب ندارد.",
                        mathExpression = "|${innerPoly.format()}| = ${constSide.toExactString()}",
                    )
                )
                true
            }
            constSide.isZero -> {
                val root = -b / a
                steps.add(
                    AlgebraSolutionStep(
                        description = "قدرمطلق یک عبارت برابر صفر است؛ پس خود عبارت برابر صفر قرار داده می‌شود",
                        mathExpression = "${innerPoly.format()} = 0  ⇒  $varName = ${root.toExactString()}",
                    )
                )
                true
            }
            else -> {
                val r1 = (constSide - b) / a
                val r2 = (-constSide - b) / a
                steps.add(
                    AlgebraSolutionStep(
                        description = "عبارت داخل قدرمطلق را در دو حالت مثبت و منفی مساوی ${constSide.toExactString()} قرار می‌دهیم",
                        mathExpression = "${innerPoly.format()} = ${constSide.toExactString()}   یا   ${innerPoly.format()} = ${(-constSide).toExactString()}",
                    )
                )
                steps.add(
                    AlgebraSolutionStep(
                        description = "حل دو معادله درجه یک و بررسی در معادله اصلی",
                        mathExpression = "$varName = ${r1.toExactString()}   یا   $varName = ${r2.toExactString()}",
                    )
                )
                true
            }
        }
    }

    private fun isConstantExpr(expr: SymExpr): Boolean {
        val vars = mutableSetOf<String>()
        expr.collectVariables(vars)
        return vars.isEmpty()
    }

    // -------------------------------------------------------------------------
    // 5. Rational Equations (Variables in denominators + domain restrictions)
    // -------------------------------------------------------------------------

    private fun solveRationalEquationWithSteps(
        varName: String,
        eq: SymExprParser.ComparisonSegment,
        includeSteps: Boolean,
    ): AlgebraSolveResponse {
        val steps = mutableListOf<AlgebraSolutionStep>()
        val rawDenoms = mutableListOf<SymExpr>()
        eq.left.collectVariableDenominators(rawDenoms)
        eq.right.collectVariableDenominators(rawDenoms)

        // Find all excluded values making any denominator zero
        val excludedValues = sortedSetOf<BigRational>()
        for (denExpr in rawDenoms) {
            val rp = RationalPoly.fromSymExpr(denExpr)
            excludedValues.addAll(findRealZerosOfPoly(rp.num, varName))
        }

        if (includeSteps && excludedValues.isNotEmpty()) {
            val restStr = excludedValues.joinToString(" , ") { "$varName ≠ ${it.toExactString()}" }
            steps.add(
                AlgebraSolutionStep(
                    description = "تعیین مقادیر غیرمجاز (ریشه‌های مخرج‌ها که نباید جواب باشند)",
                    mathExpression = restStr,
                )
            )
        }

        // Convert both sides to reduced RationalPoly and clear denominators using LCM
        val lhsRp = RationalPoly.fromSymExpr(eq.left).reduce()
        val rhsRp = RationalPoly.fromSymExpr(eq.right).reduce()

        val gDen = Polynomial.gcd1D(lhsRp.den, rhsRp.den, varName)
        val lMult = rhsRp.den.divRem1D(gDen, varName)!!.first
        val rMult = lhsRp.den.divRem1D(gDen, varName)!!.first
        val commonDen = (lhsRp.den * lMult).makeMonic1D(varName)

        val rawCleared = lhsRp.num * lMult - rhsRp.num * rMult
        val diffRp = (lhsRp - rhsRp).reduce()
        val clearedPoly = if (rawCleared.degreeIn(varName) > 1 && diffRp.num.degreeIn(varName) <= 1) {
            diffRp.num
        } else {
            rawCleared
        }

        if (includeSteps) {
            val lNew = (lhsRp.num * lMult).format()
            val rNew = (rhsRp.num * rMult).format()
            val denNote = if (commonDen != Polynomial.ONE) " (مخرج مشترک: ${commonDen.format()})" else ""
            steps.add(
                AlgebraSolutionStep(
                    description = "حذف مخرج‌ها با ضرب در مخرج مشترک$denNote",
                    mathExpression = "$lNew = $rNew",
                )
            )
            if (clearedPoly != rawCleared) {
                steps.add(
                    AlgebraSolutionStep(
                        description = "ساده‌سازی و حذف عبارت‌های متشابه دو طرف",
                        mathExpression = "${clearedPoly.format()} = 0",
                    )
                )
            }
        }

        val deg = clearedPoly.degreeIn(varName)
        if (deg > 1) {
            throw MathEvalException.UnsupportedError(
                "معادله پس از مخرج‌مشترک به معادله درجه ۲ یا بالاتر تبدیل می‌شود و در این بخش حل نمی‌شود."
            )
        }

        if (clearedPoly.isZero) {
            if (includeSteps) {
                val domainNote = if (excludedValues.isNotEmpty()) {
                    " (به جز ${excludedValues.joinToString(", ") { "$varName = ${it.toExactString()}" }})"
                } else ""
                steps.add(
                    AlgebraSolutionStep(
                        description = "معادله به اتحاد 0 = 0 تبدیل می‌شود؛ بنابراین برای تمام اعداد مجاز برقرار است$domainNote.",
                        mathExpression = "0 = 0",
                    )
                )
            }
            return AlgebraSolveResponse(AlgebraResult.InfiniteSolutions, if (includeSteps) steps else emptyList())
        }

        if (deg == 0) {
            if (includeSteps) {
                steps.add(
                    AlgebraSolutionStep(
                        description = "معادله به تساوی نادرست می‌رسد؛ بنابراین جواب ندارد.",
                        mathExpression = "${clearedPoly.format()} = 0",
                    )
                )
            }
            return AlgebraSolveResponse(AlgebraResult.NoSolution, if (includeSteps) steps else emptyList())
        }

        val a = clearedPoly.coeffOfPowerIn(varName, 1).constantValue()
        val b = clearedPoly.coeffOfPowerIn(varName, 0).constantValue()
        val candidate = -b / a

        if (includeSteps) {
            steps.add(
                AlgebraSolutionStep(
                    description = "حل معادله خطی حاصل برای به دست آوردن ریشه احتمالی",
                    mathExpression = "$varName = ${candidate.toExactString()}",
                )
            )
        }

        if (candidate in excludedValues) {
            if (includeSteps) {
                steps.add(
                    AlgebraSolutionStep(
                        description = "چون $varName = ${candidate.toExactString()} مخرج را صفر می‌کند، ریشه اضافی است و قابل قبول نیست؛ بنابراین معادله جواب ندارد.",
                    )
                )
            }
            return AlgebraSolveResponse(AlgebraResult.NoSolution, if (includeSteps) steps else emptyList())
        }

        // Direct verification against original LHS and RHS ASTs
        val verified = try {
            val lCheck = eq.left.evaluateAt(mapOf(varName to candidate))
            val rCheck = eq.right.evaluateAt(mapOf(varName to candidate))
            lCheck == rCheck
        } catch (_: MathEvalException.DivisionByZero) {
            false
        }

        if (!verified) {
            if (includeSteps) {
                steps.add(
                    AlgebraSolutionStep(
                        description = "جایگذاری در معادله اصلی مخرج را صفر می‌کند یا تساوی برقرار نیست؛ معادله جواب ندارد.",
                    )
                )
            }
            return AlgebraSolveResponse(AlgebraResult.NoSolution, if (includeSteps) steps else emptyList())
        }

        if (includeSteps) {
            steps.add(
                AlgebraSolutionStep(
                    description = "بررسی جواب در معادله اصلی: مخرج‌ها مخالف صفر و دو طرف برابرند (قابل قبول).",
                    mathExpression = "$varName = ${candidate.toExactString()}",
                )
            )
        }
        return AlgebraSolveResponse(
            result = AlgebraResult.VariableSolutions(listOf(varName to candidate)),
            steps = if (includeSteps) steps else emptyList(),
        )
    }

    private fun findRealZerosOfPoly(poly: Polynomial, varName: String): Set<BigRational> {
        if (poly.isConstant) return emptySet()
        val out = sortedSetOf<BigRational>()
        var remaining = poly
        val minPower = remaining.terms.keys.minOfOrNull { it.powers[varName] ?: 0 } ?: 0
        if (minPower > 0) {
            out.add(BigRational.ZERO)
            remaining = remaining.divideMonomial(BigRational.ONE, Monomial.single(varName, minPower)) ?: remaining
        }
        when (remaining.degreeIn(varName)) {
            1 -> {
                val a = remaining.coeffOfPowerIn(varName, 1).constantValue()
                val b = remaining.coeffOfPowerIn(varName, 0).constantValue()
                if (!a.isZero) out.add(-b / a)
            }
            2 -> {
                val a = remaining.coeffOfPowerIn(varName, 2).constantValue()
                val b = remaining.coeffOfPowerIn(varName, 1).constantValue()
                val c = remaining.coeffOfPowerIn(varName, 0).constantValue()
                val disc = b * b - BigRational.of(4) * a * c
                if (disc.signum >= 0) {
                    val ns = BigRational.exactIntRoot(disc.num, 2)
                    val ds = BigRational.exactIntRoot(disc.den, 2)
                    if (ns != null && ds != null) {
                        val sqrtD = BigRational.of(ns, ds)
                        val twoA = BigRational.of(2) * a
                        out.add((-b + sqrtD) / twoA)
                        out.add((-b - sqrtD) / twoA)
                    }
                }
            }
            else -> {
                // Factorize if possible or test simple rational roots for higher-degree denominators
                val deg = remaining.degreeIn(varName)
                val lead = remaining.coeffOfPowerIn(varName, deg).constantValue()
                val c0 = remaining.coeffOfPowerIn(varName, 0).constantValue()
                if (lead.isInteger && c0.isInteger && !c0.isZero) {
                    val aAbs = kotlin.math.abs(lead.num.toLong())
                    val cAbs = kotlin.math.abs(c0.num.toLong())
                    if (aAbs <= 2000L && cAbs <= 2000L) {
                        for (p in 1L..cAbs) {
                            if (cAbs % p != 0L) continue
                            for (q in 1L..aAbs) {
                                if (aAbs % q != 0L) continue
                                val pos = BigRational.of(p, q)
                                if (remaining.evaluateAt(mapOf(varName to pos)).isZero) out.add(pos)
                                if (remaining.evaluateAt(mapOf(varName to -pos)).isZero) out.add(-pos)
                            }
                        }
                    }
                }
            }
        }
        return out
    }

    // -------------------------------------------------------------------------
    // 6. Piecewise 1D Engine (Shared with SetVisualizerEngine & Abs Equations)
    // -------------------------------------------------------------------------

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

        for (bp in breakpoints) {
            val valAtBp = diff.evaluateAt(mapOf(varName to bp))
            if (op.eval(valAtBp)) {
                result.add(RealInterval.point(bp))
            }
        }

        for (i in 0 until boundaries.size - 1) {
            val low = boundaries[i]
            val high = boundaries[i + 1]
            val sample = pickSampleBetween(low, high)
            val linear = collapseAbsOnSample(diff, varName, sample)
            val (a, b) = linear.toLinear1D(varName)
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
