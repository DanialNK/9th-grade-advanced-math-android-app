package com.example.math

import java.math.BigInteger

enum class NumberDomain(val symbol: String, val persianLabel: String) {
    REAL("ℝ", "اعداد حقیقی (ℝ)"),
    RATIONAL("ℚ", "اعداد گویا (ℚ)"),
    INTEGER("ℤ", "اعداد صحیح (ℤ)"),
    NATURAL("ℕ", "اعداد طبیعی (ℕ)");

    companion object {
        fun fromSymbol(raw: String): NumberDomain? = when (raw.trim()) {
            "ℝ", "R" -> REAL
            "ℚ", "Q" -> RATIONAL
            "ℤ", "Z" -> INTEGER
            "ℕ", "N" -> NATURAL
            else -> null
        }
    }
}

/**
 * Exact mathematical set supporting continuous ℝ intervals, dense ℚ intervals,
 * integer/natural discrete sets (including unbounded integer rays), and finite rational points.
 */
data class MathSet(
    val realIntervals: List<RealInterval> = emptyList(),
    val rationalIntervals: List<RealInterval> = emptyList(),
    val integerIntervals: List<RealInterval> = emptyList(),
    val discretePoints: Set<BigRational> = emptySet(),
) {
    val isEmpty: Boolean
        get() = realIntervals.isEmpty() &&
            rationalIntervals.isEmpty() &&
            integerIntervals.isEmpty() &&
            discretePoints.isEmpty()

    val hasContinuousReal: Boolean get() = realIntervals.isNotEmpty()
    val hasDenseRational: Boolean get() = rationalIntervals.isNotEmpty()
    val hasDiscreteOnly: Boolean get() = realIntervals.isEmpty() && rationalIntervals.isEmpty() &&
        (integerIntervals.isNotEmpty() || discretePoints.isNotEmpty())

    fun normalized(): MathSet {
        val normReal = RealInterval.mergeAndNormalize(realIntervals)
        // Remove rational intervals already covered by realIntervals
        val normRat = RealInterval.mergeAndNormalize(rationalIntervals)
        val normInt = normalizeIntegerIntervals(integerIntervals)

        // Filter discretePoints that are already inside realIntervals or integer points inside integerIntervals
        val remainingPts = discretePoints.filterTo(sortedSetOf()) { pt ->
            val inReal = normReal.any { it.contains(pt) }
            val inInt = pt.isInteger && normInt.any { it.contains(pt) }
            !inReal && !inInt
        }

        // Extract single-point realIntervals into discretePoints ONLY when there are no non-point continuous intervals?
        // Actually keep real point intervals if part of ℝ, or format nicely.
        return MathSet(normReal, normRat, normInt, remainingPts)
    }

    fun union(other: MathSet): MathSet {
        return MathSet(
            realIntervals = realIntervals + other.realIntervals,
            rationalIntervals = rationalIntervals + other.rationalIntervals,
            integerIntervals = integerIntervals + other.integerIntervals,
            discretePoints = discretePoints + other.discretePoints,
        ).normalized()
    }

    fun intersect(other: MathSet): MathSet {
        val outReal = mutableListOf<RealInterval>()
        val outRat = mutableListOf<RealInterval>()
        val outInt = mutableListOf<RealInterval>()
        val outPts = mutableSetOf<BigRational>()

        // 1. ℝ ∩ ℝ -> ℝ
        outReal.addAll(RealInterval.intersectLists(realIntervals, other.realIntervals))

        // 2. ℝ ∩ ℚ or ℚ ∩ ℝ or ℚ ∩ ℚ -> ℚ
        outRat.addAll(RealInterval.intersectLists(realIntervals, other.rationalIntervals))
        outRat.addAll(RealInterval.intersectLists(rationalIntervals, other.realIntervals))
        outRat.addAll(RealInterval.intersectLists(rationalIntervals, other.rationalIntervals))

        // 3. (ℝ or ℚ or ℤ) ∩ ℤ -> ℤ
        val leftAllContAndInt = realIntervals + rationalIntervals + integerIntervals
        val rightAllContAndInt = other.realIntervals + other.rationalIntervals + other.integerIntervals
        outInt.addAll(RealInterval.intersectLists(leftAllContAndInt, other.integerIntervals))
        outInt.addAll(RealInterval.intersectLists(integerIntervals, rightAllContAndInt))

        // 4. Discrete points against all parts of the other set
        for (p in discretePoints) {
            if (other.containsPoint(p)) outPts.add(p)
        }
        for (p in other.discretePoints) {
            if (containsPoint(p)) outPts.add(p)
        }

        return MathSet(outReal, outRat, outInt, outPts).normalized()
    }

    fun difference(other: MathSet): MathSet {
        // Remove continuous intervals / dense rational intervals / discrete points present in `other`.
        val compOtherReal = RealInterval.complement(other.realIntervals)
        var newReal = if (other.realIntervals.isEmpty()) realIntervals
        else RealInterval.intersectLists(realIntervals, compOtherReal)

        val compOtherRatAndReal = RealInterval.complement(other.realIntervals + other.rationalIntervals)
        var newRat = if (other.realIntervals.isEmpty() && other.rationalIntervals.isEmpty()) rationalIntervals
        else RealInterval.intersectLists(rationalIntervals, compOtherRatAndReal)

        // Subtract points in other.discretePoints and bounded other.integerIntervals from newReal & newRat
        val removablePoints = mutableListOf<BigRational>()
        removablePoints.addAll(other.discretePoints)
        for (iv in other.integerIntervals) {
            val lo = iv.lower
            val hi = iv.upper
            if (lo != null && hi != null && (hi.num - lo.num) <= BigInteger.valueOf(200)) {
                var cur = lo.num
                while (cur <= hi.num) {
                    removablePoints.add(BigRational.of(cur))
                    cur += BigInteger.ONE
                }
            }
        }
        if (removablePoints.isNotEmpty() && (newReal.isNotEmpty() || newRat.isNotEmpty())) {
            val excludedIntervals = RealInterval.complement(removablePoints.map { RealInterval.point(it) })
            if (newReal.isNotEmpty()) {
                newReal = RealInterval.intersectLists(newReal, excludedIntervals)
            }
            if (newRat.isNotEmpty()) {
                newRat = RealInterval.intersectLists(newRat, excludedIntervals)
            }
        }

        // Subtract points in other.discretePoints or other.integerIntervals from integerIntervals
        var newInt = if (other.realIntervals.isEmpty() && other.rationalIntervals.isEmpty() && other.integerIntervals.isEmpty()) {
            integerIntervals
        } else {
            val compAll = RealInterval.complement(other.realIntervals + other.rationalIntervals + other.integerIntervals)
            RealInterval.intersectLists(integerIntervals, compAll)
        }
        for (pt in other.discretePoints) {
            if (pt.isInteger) {
                val excludingPt = listOf(
                    RealInterval(null, false, pt, false),
                    RealInterval(pt, false, null, false),
                )
                newInt = RealInterval.intersectLists(newInt, excludingPt)
            }
        }
        val newPts = discretePoints.filterTo(sortedSetOf()) { !other.containsPoint(it) }
        return MathSet(newReal, newRat, newInt, newPts).normalized()
    }

    fun containsPoint(p: BigRational): Boolean {
        if (realIntervals.any { it.contains(p) }) return true
        if (rationalIntervals.any { it.contains(p) }) return true
        if (p.isInteger && integerIntervals.any { it.contains(p) }) return true
        if (p in discretePoints) return true
        return false
    }

    fun dominantDomain(): NumberDomain = when {
        realIntervals.isNotEmpty() -> NumberDomain.REAL
        rationalIntervals.isNotEmpty() -> NumberDomain.RATIONAL
        integerIntervals.isNotEmpty() -> {
            val minLow = integerIntervals.mapNotNull { it.lower }.minOrNull()
            val allPositive = integerIntervals.all { it.lower != null && it.lower >= BigRational.ONE }
            if (allPositive && minLow != null) NumberDomain.NATURAL else NumberDomain.INTEGER
        }
        else -> NumberDomain.REAL
    }

    fun formatNotation(varName: String = "x"): String {
        val norm = normalized()
        if (norm.isEmpty) return "∅"

        val parts = mutableListOf<String>()

        if (norm.realIntervals.isNotEmpty()) {
            if (norm.realIntervals.size == 1 && norm.realIntervals[0].isAllReals) {
                parts.add("ℝ")
            } else {
                parts.add(norm.realIntervals.joinToString(" ∪ ") { it.formatNotation() })
            }
        }

        if (norm.rationalIntervals.isNotEmpty()) {
            if (norm.rationalIntervals.size == 1 && norm.rationalIntervals[0].isAllReals) {
                parts.add("ℚ")
            } else {
                val intervalStr = norm.rationalIntervals.joinToString(" ∪ ") { it.formatNotation() }
                parts.add("{$varName ∈ ℚ | $varName ∈ $intervalStr}")
            }
        }

        val discreteFormatted = formatDiscreteElements(norm.integerIntervals, norm.discretePoints)
        if (discreteFormatted != null) {
            parts.add(discreteFormatted)
        }

        return parts.joinToString(" ∪ ")
    }

    private fun formatDiscreteElements(
        intIntervals: List<RealInterval>,
        extraPoints: Set<BigRational>,
    ): String? {
        if (intIntervals.isEmpty() && extraPoints.isEmpty()) return null

        val unboundedLeft = intIntervals.firstOrNull()?.lower == null
        val unboundedRight = intIntervals.lastOrNull()?.upper == null

        if (!unboundedLeft && !unboundedRight) {
            val allPts = sortedSetOf<BigRational>()
            allPts.addAll(extraPoints)
            var count = 0L
            for (iv in intIntervals) {
                val lo = iv.lower!!.num.toLong()
                val hi = iv.upper!!.num.toLong()
                if (hi - lo > 40) {
                    return "{$lo, ${lo + 1}, ..., $hi}"
                }
                for (k in lo..hi) {
                    allPts.add(BigRational.of(k))
                    count++
                }
            }
            if (allPts.isEmpty()) return null
            return "{${allPts.joinToString(", ") { it.toExactString() }}}"
        }

        // Unbounded integer rays e.g. {..., -2, -1, 0} or {1, 2, 3, ...}
        val items = mutableListOf<String>()
        if (unboundedLeft && unboundedRight && intIntervals.size == 1) {
            return "ℤ"
        }
        for (iv in intIntervals) {
            when {
                iv.lower == null && iv.upper != null -> {
                    val hi = iv.upper.num.toLong()
                    items.add("...")
                    for (k in (hi - 3)..hi) items.add(k.toString())
                }
                iv.lower != null && iv.upper == null -> {
                    val lo = iv.lower.num.toLong()
                    for (k in lo..(lo + 3)) items.add(k.toString())
                    items.add("...")
                }
                iv.lower != null && iv.upper != null -> {
                    val lo = iv.lower.num.toLong()
                    val hi = iv.upper.num.toLong()
                    if (hi - lo <= 8) {
                        for (k in lo..hi) items.add(k.toString())
                    } else {
                        items.add("$lo, ${lo + 1}, ..., $hi")
                    }
                }
            }
        }
        for (pt in extraPoints) {
            items.add(pt.toExactString())
        }
        return "{${items.joinToString(", ")}}"
    }

    companion object {
        val EMPTY = MathSet()

        fun fromDomainAndIntervals(
            domain: NumberDomain,
            intervals: List<RealInterval>,
        ): MathSet = when (domain) {
            NumberDomain.REAL -> MathSet(realIntervals = intervals).normalized()
            NumberDomain.RATIONAL -> MathSet(rationalIntervals = intervals).normalized()
            NumberDomain.INTEGER -> MathSet(integerIntervals = normalizeIntegerIntervals(intervals)).normalized()
            NumberDomain.NATURAL -> {
                val natBound = listOf(RealInterval(BigRational.ONE, true, null, false))
                val clipped = RealInterval.intersectLists(intervals, natBound)
                MathSet(integerIntervals = normalizeIntegerIntervals(clipped)).normalized()
            }
        }

        fun normalizeIntegerIntervals(intervals: List<RealInterval>): List<RealInterval> {
            val out = mutableListOf<RealInterval>()
            for (iv in intervals) {
                val lowInt = iv.lower?.let { low ->
                    val floorVal = floorDiv(low.num, low.den)
                    if (low.isInteger) {
                        if (iv.lowerInclusive) low else BigRational.of(low.num + BigInteger.ONE)
                    } else {
                        BigRational.of(floorVal + BigInteger.ONE)
                    }
                }
                val highInt = iv.upper?.let { high ->
                    val floorVal = floorDiv(high.num, high.den)
                    if (high.isInteger) {
                        if (iv.upperInclusive) high else BigRational.of(high.num - BigInteger.ONE)
                    } else {
                        BigRational.of(floorVal)
                    }
                }
                if (lowInt != null && highInt != null && lowInt > highInt) continue
                out.add(RealInterval(lowInt, lowInt != null, highInt, highInt != null))
            }
            // Merge adjacent integer intervals like [1, 2] and [3, 4] -> [1, 4]
            val sorted = RealInterval.mergeAndNormalize(out)
            if (sorted.size <= 1) return sorted
            val merged = mutableListOf(sorted.first())
            for (i in 1 until sorted.size) {
                val prev = merged.last()
                val cur = sorted[i]
                if (prev.upper != null && cur.lower != null &&
                    prev.upper.num + BigInteger.ONE == cur.lower.num
                ) {
                    merged[merged.lastIndex] = RealInterval(prev.lower, prev.lowerInclusive, cur.upper, cur.upperInclusive)
                } else {
                    merged.add(cur)
                }
            }
            return merged
        }

        private fun floorDiv(a: BigInteger, b: BigInteger): BigInteger {
            val (q, r) = a.divideAndRemainder(b)
            return if (r != BigInteger.ZERO && (a.signum() != b.signum())) q - BigInteger.ONE else q
        }
    }
}

data class SetVisualizerResult(
    val setName: String?,
    val displayResult: String,
    val resultSet: MathSet,
    val domain: NumberDomain,
    val relationTruth: Boolean? = null,
)

object SetVisualizerEngine {

    fun evaluate(rawInput: String): SetVisualizerResult {
        val norm = ExpressionNormalizer.normalize(rawInput).trim()
        if (norm.isEmpty()) throw MathEvalException.EmptyInput()

        val lines = norm.split('\n', ';').map { it.trim() }.filter { it.isNotEmpty() }
        val env = mutableMapOf<String, MathSet>()
        var lastName: String? = null
        var lastSet: MathSet = MathSet.EMPTY
        var lastDomain: NumberDomain = NumberDomain.REAL
        var lastVarName = "x"

        for (line in lines) {
            // Check subset/membership relation query (e.g. A ⊂ B or 3 ∈ A)
            val relationRes = tryEvaluateRelationQuery(line, env)
            if (relationRes != null) {
                return relationRes
            }

            // Check named assignment: `A = <expr>` (making sure '=' is NOT inside `{...}`!)
            val assignSplit = splitTopLevelAssignment(line)
            if (assignSplit != null) {
                val (name, rhs) = assignSplit
                val parsed = evalSetOrInequality(rhs, env)
                env[name] = parsed.first
                lastName = name
                lastSet = parsed.first
                lastDomain = parsed.second
                lastVarName = parsed.third
            } else {
                val parsed = evalSetOrInequality(line, env)
                lastName = null
                lastSet = parsed.first
                lastDomain = parsed.second
                lastVarName = parsed.third
            }
        }

        val formattedSet = lastSet.formatNotation(lastVarName)
        val displayResult = if (lastName != null) "$lastName = $formattedSet" else formattedSet
        return SetVisualizerResult(
            setName = lastName,
            displayResult = displayResult,
            resultSet = lastSet,
            domain = lastDomain,
        )
    }

    private fun tryEvaluateRelationQuery(
        line: String,
        env: Map<String, MathSet>,
    ): SetVisualizerResult? {
        // Only at top level outside `{}`
        var braceDepth = 0
        var parenDepth = 0
        for (i in line.indices) {
            val ch = line[i]
            when (ch) {
                '{' -> braceDepth++
                '}' -> braceDepth--
                '(', '[' -> parenDepth++
                ')', ']' -> parenDepth--
                '⊂', '⊆' -> if (braceDepth == 0 && parenDepth == 0) {
                    val lhs = line.substring(0, i).trim()
                    val rhs = line.substring(i + 1).trim()
                    val leftSet = evalSetOrInequality(lhs, env).first
                    val rightSet = evalSetOrInequality(rhs, env).first
                    val isProper = ch == '⊂'
                    val isSubset = leftSet.difference(rightSet).isEmpty
                    val truth = if (isProper) isSubset && !rightSet.difference(leftSet).isEmpty else isSubset
                    return SetVisualizerResult(
                        setName = null,
                        displayResult = if (truth) "درست (برقرار است)" else "نادرست (برقرار نیست)",
                        resultSet = leftSet,
                        domain = leftSet.dominantDomain(),
                        relationTruth = truth,
                    )
                }
                '∈', '∉' -> if (braceDepth == 0 && parenDepth == 0) {
                    val lhs = line.substring(0, i).trim()
                    val rhs = line.substring(i + 1).trim()
                    val elemVal = AlgebraExprParser.parseExpression(lhs).evaluateAt(emptyMap())
                    val targetSet = evalSetOrInequality(rhs, env).first
                    val member = targetSet.containsPoint(elemVal)
                    val truth = if (ch == '∈') member else !member
                    return SetVisualizerResult(
                        setName = null,
                        displayResult = if (truth) "درست (برقرار است)" else "نادرست (برقرار نیست)",
                        resultSet = targetSet,
                        domain = targetSet.dominantDomain(),
                        relationTruth = truth,
                    )
                }
            }
        }
        return null
    }

    private fun splitTopLevelAssignment(line: String): Pair<String, String>? {
        var braceDepth = 0
        var parenDepth = 0
        for (i in line.indices) {
            val ch = line[i]
            when (ch) {
                '{' -> braceDepth++
                '}' -> braceDepth--
                '(', '[' -> parenDepth++
                ')', ']' -> parenDepth--
                '=' -> if (braceDepth == 0 && parenDepth == 0) {
                    // Make sure it's not <=, >=, !=
                    val prev = line.getOrNull(i - 1)
                    if (prev == '<' || prev == '>' || prev == '!') return null
                    val lhs = line.substring(0, i).trim()
                    val rhs = line.substring(i + 1).trim()
                    if (lhs.matches(Regex("[A-Za-z][A-Za-z0-9_]*"))) {
                        if (rhs.isEmpty()) throw MathEvalException.SyntaxError()
                        return lhs to rhs
                    }
                    return null
                }
            }
        }
        return null
    }

    private fun evalSetOrInequality(
        expr: String,
        env: Map<String, MathSet>,
    ): Triple<MathSet, NumberDomain, String> {
        val trimmed = expr.trim()
        if (trimmed.isEmpty()) throw MathEvalException.SyntaxError()

        // Try parsing as a set expression (∪, ∩, -, \, {..}, (a, b), A, ℝ, ℚ, ℤ, ℕ, ∅)
        // If it contains top-level comparison (<, >, <=, >=, =, !=) outside `{...}`, parse as direct inequality over ℝ
        if (hasTopLevelComparisonOutsideBraces(trimmed)) {
            val comparisons = AlgebraExprParser.parseComparisonChain(trimmed)
            val vars = mutableSetOf<String>()
            comparisons.forEach { (l, _, r) ->
                l.collectVariables(vars)
                r.collectVariables(vars)
            }
            if (vars.size != 1) {
                throw MathEvalException.UnsupportedError("نامعادله باید دقیقاً یک متغیر داشته باشد.")
            }
            val varName = vars.first()
            val intervals = AlgebraSolverEngine.solvePiecewiseIntervals(varName, comparisons)
            val set = MathSet.fromDomainAndIntervals(NumberDomain.REAL, intervals)
            return Triple(set, NumberDomain.REAL, varName)
        }

        val parser = SetExprParser(trimmed, env)
        val set = parser.parseUnionDiff()
        if (!parser.isAtEnd()) throw MathEvalException.SyntaxError()
        return Triple(set, set.dominantDomain(), parser.lastVarName)
    }

    private fun hasTopLevelComparisonOutsideBraces(s: String): Boolean {
        var braceDepth = 0
        var parenDepth = 0
        for (i in s.indices) {
            when (s[i]) {
                '{' -> braceDepth++
                '}' -> braceDepth--
                '(', '[' -> parenDepth++
                ')', ']' -> parenDepth--
                '<', '>', '=' -> if (braceDepth == 0 && parenDepth == 0) return true
            }
        }
        return false
    }

    private class SetExprParser(
        private val input: String,
        private val env: Map<String, MathSet>,
    ) {
        private var pos = 0
        var lastVarName = "x"
            private set

        fun isAtEnd(): Boolean {
            skipWhitespace()
            return pos >= input.length
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun peekChar(): Char? {
            skipWhitespace()
            return input.getOrNull(pos)
        }

        fun parseUnionDiff(): MathSet {
            var left = parseIntersect()
            while (true) {
                val ch = peekChar()
                when (ch) {
                    '∪' -> {
                        pos++
                        val right = parseIntersect()
                        left = left.union(right)
                    }
                    '-', '\\' -> {
                        pos++
                        val right = parseIntersect()
                        left = left.difference(right)
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseIntersect(): MathSet {
            var left = parsePrimary()
            while (peekChar() == '∩') {
                pos++
                val right = parsePrimary()
                left = left.intersect(right)
            }
            return left
        }

        private fun parsePrimary(): MathSet {
            skipWhitespace()
            val ch = input.getOrNull(pos) ?: throw MathEvalException.SyntaxError()
            return when (ch) {
                '{' -> parseBraceSet()
                '(', '[' -> parseParenOrInterval()
                '∅' -> {
                    pos++
                    MathSet.EMPTY
                }
                'ℝ' -> { pos++; MathSet(realIntervals = listOf(RealInterval.ALL_REALS)) }
                'ℚ' -> { pos++; MathSet(rationalIntervals = listOf(RealInterval.ALL_REALS)) }
                'ℤ' -> { pos++; MathSet(integerIntervals = listOf(RealInterval.ALL_REALS)) }
                'ℕ' -> {
                    pos++
                    MathSet(integerIntervals = listOf(RealInterval(BigRational.ONE, true, null, false)))
                }
                else -> {
                    if (ch.isLetter()) {
                        val start = pos
                        while (pos < input.length && (input[pos].isLetterOrDigit() || input[pos] == '_')) {
                            pos++
                        }
                        val name = input.substring(start, pos)
                        when (name) {
                            "R" -> MathSet(realIntervals = listOf(RealInterval.ALL_REALS))
                            "Q" -> MathSet(rationalIntervals = listOf(RealInterval.ALL_REALS))
                            "Z" -> MathSet(integerIntervals = listOf(RealInterval.ALL_REALS))
                            "N" -> MathSet(integerIntervals = listOf(RealInterval(BigRational.ONE, true, null, false)))
                            else -> env[name]
                                ?: throw MathEvalException.UnsupportedError("مجموعه '$name' تعریف نشده است.")
                        }
                    } else {
                        throw MathEvalException.SyntaxError("کاراکتر غیرمنتظره '$ch'")
                    }
                }
            }
        }

        private fun parseBraceSet(): MathSet {
            // pos is at '{'
            val start = pos
            pos++ // skip '{'
            var depth = 1
            val contentStart = pos
            while (pos < input.length && depth > 0) {
                if (input[pos] == '{') depth++
                else if (input[pos] == '}') depth--
                if (depth > 0) pos++
            }
            if (depth != 0) throw MathEvalException.SyntaxError("آکولاد بسته نشده است.")
            val content = input.substring(contentStart, pos).trim()
            pos++ // skip '}'

            if (content.isEmpty()) return MathSet.EMPTY

            // Distinguish set-builder `|` from absolute-value `|...|`
            val setBuilderParsed = tryParseSetBuilder(content)
            if (setBuilderParsed != null) {
                return setBuilderParsed
            }

            // Otherwise parse as explicit finite roster set e.g. {-2, -1, 0, 1, 2}
            val items = content.split(',').map { it.trim() }
            if (items.any { it.isEmpty() }) throw MathEvalException.SyntaxError()
            val intIntervals = mutableListOf<RealInterval>()
            val ratPoints = sortedSetOf<BigRational>()
            for (item in items) {
                val valRat = AlgebraExprParser.parseExpression(item).evaluateAt(emptyMap())
                if (valRat.isInteger) {
                    intIntervals.add(RealInterval.point(valRat))
                } else {
                    ratPoints.add(valRat)
                }
            }
            return MathSet(integerIntervals = intIntervals, discretePoints = ratPoints).normalized()
        }

        /**
         * Parses `<var> ∈ <domain> | <condition>` or `<var> | <condition>`.
         * CRITICAL: Only the FIRST `|` (or `:`) separating the header from the condition is treated as
         * the set-builder separator; all `|` inside `<condition>` are parsed as absolute-value bars.
         */
        private fun tryParseSetBuilder(content: String): MathSet? {
            // Find the first '|' or ':' at parenDepth == 0
            var parenDepth = 0
            var sepIdx = -1
            for (i in content.indices) {
                when (content[i]) {
                    '(', '[' -> parenDepth++
                    ')', ']' -> parenDepth--
                    '|', ':' -> if (parenDepth == 0) {
                        sepIdx = i
                        break
                    }
                }
            }
            if (sepIdx == -1) return null

            val header = content.substring(0, sepIdx).trim()
            val condition = content.substring(sepIdx + 1).trim()
            if (condition.isEmpty()) throw MathEvalException.SyntaxError("شرط مجموعه وارد نشده است.")

            // Parse header: either `<var> ∈ <domain>` or `<var>`
            val memberMatch = Regex("^([A-Za-z][A-Za-z0-9_]*)\\s*∈\\s*([ℝℚℤℕRQZN])$").matchEntire(header)
            val varOnlyMatch = Regex("^([A-Za-z][A-Za-z0-9_]*)$").matchEntire(header)

            val (varName, domain) = when {
                memberMatch != null -> {
                    val v = memberMatch.groupValues[1]
                    val d = NumberDomain.fromSymbol(memberMatch.groupValues[2])
                        ?: throw MathEvalException.SyntaxError()
                    v to d
                }
                varOnlyMatch != null -> varOnlyMatch.groupValues[1] to NumberDomain.REAL
                else -> return null
            }

            lastVarName = varName
            val intervals = evaluateCondition(varName, condition)
            return MathSet.fromDomainAndIntervals(domain, intervals)
        }

        private fun evaluateCondition(varName: String, condition: String): List<RealInterval> {
            // Support OR clauses ('∨' or 'یا') and AND clauses (',', '∧', 'و')
            val orParts = splitOutsideParens(condition, setOf("∨", "یا"))
            val result = mutableListOf<RealInterval>()
            for (orPart in orParts) {
                val andParts = splitOutsideParens(orPart, setOf(",", "∧", "و"))
                var cur = listOf(RealInterval.ALL_REALS)
                for (clause in andParts) {
                    val c = clause.trim()
                    if (c.isEmpty()) throw MathEvalException.SyntaxError()
                    val clauseIntervals = evaluateSingleClause(varName, c)
                    cur = RealInterval.intersectLists(cur, clauseIntervals)
                }
                result.addAll(cur)
            }
            return RealInterval.mergeAndNormalize(result)
        }

        private fun evaluateSingleClause(varName: String, clause: String): List<RealInterval> {
            // Support `x ∈ A` or `x ∉ A` inside condition
            val memIdx = clause.indexOfFirst { it == '∈' || it == '∉' }
            if (memIdx != -1) {
                val lhs = clause.substring(0, memIdx).trim()
                val rhs = clause.substring(memIdx + 1).trim()
                if (lhs == varName) {
                    val target = evalSetOrInequality(rhs, env).first
                    val rawIntervals = target.realIntervals + target.rationalIntervals + target.integerIntervals +
                        target.discretePoints.map { RealInterval.point(it) }
                    return if (clause[memIdx] == '∈') {
                        RealInterval.mergeAndNormalize(rawIntervals)
                    } else {
                        RealInterval.complement(rawIntervals)
                    }
                }
            }

            val comparisons = AlgebraExprParser.parseComparisonChain(clause)
            val vars = mutableSetOf<String>()
            comparisons.forEach { (l, _, r) ->
                l.collectVariables(vars)
                r.collectVariables(vars)
            }
            if (vars.isEmpty()) {
                val ok = comparisons.all { (l, op, r) ->
                    op.eval(l.evaluateAt(emptyMap()) - r.evaluateAt(emptyMap()))
                }
                return if (ok) listOf(RealInterval.ALL_REALS) else emptyList()
            }
            if (vars.size > 1 || vars.first() != varName) {
                throw MathEvalException.UnsupportedError("شرط مجموعه باید فقط بر حسب متغیر $varName باشد.")
            }
            return AlgebraSolverEngine.solvePiecewiseIntervals(varName, comparisons)
        }

        private fun splitOutsideParens(text: String, delimiters: Set<String>): List<String> {
            val out = mutableListOf<String>()
            var parenDepth = 0
            var braceDepth = 0
            var lastStart = 0
            var i = 0
            while (i < text.length) {
                val ch = text[i]
                when (ch) {
                    '(', '[' -> { parenDepth++; i++ }
                    ')', ']' -> { parenDepth--; i++ }
                    '{' -> { braceDepth++; i++ }
                    '}' -> { braceDepth--; i++ }
                    else -> {
                        if (parenDepth == 0 && braceDepth == 0) {
                            val matched = delimiters.firstOrNull { delim ->
                                text.startsWith(delim, i) && (delim.length == 1 ||
                                    ((i == 0 || !text[i - 1].isLetter()) &&
                                        (i + delim.length >= text.length || !text[i + delim.length].isLetter())))
                            }
                            if (matched != null) {
                                out.add(text.substring(lastStart, i))
                                i += matched.length
                                lastStart = i
                                continue
                            }
                        }
                        i++
                    }
                }
            }
            out.add(text.substring(lastStart))
            return out
        }

        private fun parseParenOrInterval(): MathSet {
            val openChar = input[pos]
            // Look ahead to see if there is a top-level comma before the matching ) or ]
            // If yes -> interval literal [a, b), (a, b], etc.
            // If no (and openChar == '(') -> grouped set expression (A ∪ B)!
            val closeIdx = findMatchingBracket(pos)
            val inside = input.substring(pos + 1, closeIdx)
            val commaIdx = findTopLevelComma(inside)

            return if (commaIdx != -1) {
                val closeChar = input[closeIdx]
                val leftStr = inside.substring(0, commaIdx).trim()
                val rightStr = inside.substring(commaIdx + 1).trim()
                pos = closeIdx + 1

                val lowInclusive = openChar == '['
                val highInclusive = closeChar == ']'
                val lower: BigRational? = parseIntervalBound(leftStr, isLower = true)
                val upper: BigRational? = parseIntervalBound(rightStr, isLower = false)
                if (lower == null && lowInclusive) throw MathEvalException.SyntaxError("بازه شامل -∞ باید باز باشد.")
                if (upper == null && highInclusive) throw MathEvalException.SyntaxError("بازه شامل +∞ باید باز باشد.")
                val iv = RealInterval(lower, lowInclusive, upper, highInclusive)
                val valid = RealInterval.mergeAndNormalize(listOf(iv))
                MathSet(realIntervals = valid)
            } else {
                if (openChar != '(') {
                    throw MathEvalException.SyntaxError("بازه نامعتبر است.")
                }
                pos++ // skip '('
                val inner = parseUnionDiff()
                if (peekChar() != ')') throw MathEvalException.SyntaxError("پرانتز بسته نشده است.")
                pos++ // skip ')'
                inner
            }
        }

        private fun findMatchingBracket(startPos: Int): Int {
            var parenDepth = 0
            var braceDepth = 0
            var i = startPos
            while (i < input.length) {
                when (input[i]) {
                    '(', '[' -> parenDepth++
                    ')', ']' -> {
                        parenDepth--
                        if (parenDepth == 0 && braceDepth == 0) return i
                    }
                    '{' -> braceDepth++
                    '}' -> braceDepth--
                }
                i++
            }
            throw MathEvalException.SyntaxError("بازه یا پرانتز بسته نشده است.")
        }

        private fun findTopLevelComma(s: String): Int {
            var parenDepth = 0
            var braceDepth = 0
            for (i in s.indices) {
                when (s[i]) {
                    '(', '[' -> parenDepth++
                    ')', ']' -> parenDepth--
                    '{' -> braceDepth++
                    '}' -> braceDepth--
                    ',' -> if (parenDepth == 0 && braceDepth == 0) return i
                }
            }
            return -1
        }

        private fun parseIntervalBound(raw: String, isLower: Boolean): BigRational? {
            val s = raw.replace(" ", "")
            if (s == "-∞" || s == "-infinity" || (isLower && (s == "∞" || s == "+∞"))) {
                if (isLower && (s == "∞" || s == "+∞")) {
                    throw MathEvalException.SyntaxError("کران پایین نمی‌تواند +∞ باشد.")
                }
                return null
            }
            if (s == "+∞" || s == "∞" || s == "infinity") {
                if (!isLower) return null
                throw MathEvalException.SyntaxError("کران پایین نمی‌تواند +∞ باشد.")
            }
            val expr = AlgebraExprParser.parseExpression(raw)
            val vars = mutableSetOf<String>()
            expr.collectVariables(vars)
            if (vars.isNotEmpty()) throw MathEvalException.SyntaxError("کران بازه باید عدد باشد.")
            return expr.evaluateAt(emptyMap())
        }
    }
}
