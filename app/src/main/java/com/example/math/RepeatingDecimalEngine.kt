package com.example.math

import java.math.BigInteger

data class RepeatingDecimalSpec(
    val isNegative: Boolean,
    val integerPart: String,
    val nonRepeatingPart: String,
    val repeatingPart: String,
) {
    fun toCanonicalNotation(): String {
        val sign = if (isNegative) "-" else ""
        return "$sign$integerPart.$nonRepeatingPart($repeatingPart)"
    }

    fun toOverlinePreview(): String {
        val sign = if (isNegative) "-" else ""
        val overlineRep = buildString {
            for (ch in repeatingPart) {
                append(ch)
                append('\u0304')
            }
        }
        return "$sign$integerPart.$nonRepeatingPart$overlineRep"
    }

    fun toExpandedDecimalPreview(): String {
        val sign = if (isNegative) "-" else ""
        val repeated = buildString {
            var count = 0
            while (length < 8 || count < 2) {
                append(repeatingPart)
                count++
            }
        }
        return "$sign$integerPart.$nonRepeatingPart$repeated..."
    }
}

data class RepeatingDecimalResult(
    val spec: RepeatingDecimalSpec,
    val canonicalInput: String,
    val overlinePreview: String,
    val expandedPreview: String,
    val unsimplifiedNumerator: BigInteger,
    val unsimplifiedDenominator: BigInteger,
    val unsimplifiedFractionText: String,
    val simplifiedFraction: BigRational,
    val simplifiedText: String,
    val gcdUsed: BigInteger,
    val steps: List<AlgebraSolutionStep> = emptyList(),
)

/**
 * Exact Repeating Decimal to Fraction converter using BigInteger and the 9s-and-0s method.
 * Zero floating-point arithmetic is used anywhere in the conversion.
 */
object RepeatingDecimalEngine {

    fun parseAndConvert(
        rawInput: String,
        includeSteps: Boolean = false,
    ): RepeatingDecimalResult {
        val spec = parseNotation(rawInput)
        return convert(
            isNegative = spec.isNegative,
            integerPart = spec.integerPart,
            nonRepeatingPart = spec.nonRepeatingPart,
            repeatingPart = spec.repeatingPart,
            includeSteps = includeSteps,
        )
    }

    fun convert(
        isNegative: Boolean,
        integerPart: String,
        nonRepeatingPart: String,
        repeatingPart: String,
        includeSteps: Boolean = false,
    ): RepeatingDecimalResult {
        val normIntRaw = ExpressionNormalizer.normalize(integerPart).trim()
        val normNonRep = ExpressionNormalizer.normalize(nonRepeatingPart).trim()
        val normRep = ExpressionNormalizer.normalize(repeatingPart).trim()

        if (normRep.isEmpty()) {
            throw MathEvalException.SyntaxError("بخش متناوب (تکرارشونده) نمی‌تواند خالی باشد.")
        }
        if (normIntRaw.isNotEmpty() && !normIntRaw.all { it.isDigit() }) {
            throw MathEvalException.SyntaxError("بخش صحیح باید فقط شامل رقم‌های 0 تا 9 باشد.")
        }
        if (!normNonRep.all { it.isDigit() }) {
            throw MathEvalException.SyntaxError("بخش اعشاری غیرتکراری باید فقط شامل رقم‌های 0 تا 9 باشد.")
        }
        if (!normRep.all { it.isDigit() }) {
            throw MathEvalException.SyntaxError("بخش متناوب باید فقط شامل رقم‌های 0 تا 9 باشد.")
        }

        val cleanInt = if (normIntRaw.isEmpty()) {
            "0"
        } else {
            normIntRaw.trimStart('0').ifEmpty { "0" }
        }

        val spec = RepeatingDecimalSpec(
            isNegative = isNegative,
            integerPart = cleanInt,
            nonRepeatingPart = normNonRep,
            repeatingPart = normRep,
        )

        val n = normNonRep.length
        val m = normRep.length

        // Exact 9s-and-0s denominator: m nines followed by n zeros = 10^n * (10^m - 1)
        val denStr = "9".repeat(m) + "0".repeat(n)
        val denBig = BigInteger(denStr)

        // Exact unsigned numerator: (I * 10^(n+m) + N*10^m + R) - (I * 10^n + N)
        val beforeRepeat = BigInteger(cleanInt + normNonRep)
        val withOnePeriod = BigInteger(cleanInt + normNonRep + normRep)
        val unsignedNum = withOnePeriod - beforeRepeat
        val isZeroResult = unsignedNum == BigInteger.ZERO
        val signedNum = if (isNegative && !isZeroResult) unsignedNum.negate() else unsignedNum

        val simplified = BigRational.of(signedNum, denBig)
        val gcd = unsignedNum.gcd(denBig)
        val unsimplifiedText = if (isZeroResult) "0" else "$signedNum/$denBig"

        val steps = if (includeSteps) {
            buildSteps(
                spec = spec,
                beforeRepeat = beforeRepeat,
                withOnePeriod = withOnePeriod,
                unsignedNum = unsignedNum,
                signedNum = signedNum,
                denBig = denBig,
                gcd = gcd,
                simplified = simplified,
            )
        } else {
            emptyList()
        }

        return RepeatingDecimalResult(
            spec = spec,
            canonicalInput = spec.toCanonicalNotation(),
            overlinePreview = spec.toOverlinePreview(),
            expandedPreview = spec.toExpandedDecimalPreview(),
            unsimplifiedNumerator = signedNum,
            unsimplifiedDenominator = denBig,
            unsimplifiedFractionText = unsimplifiedText,
            simplifiedFraction = simplified,
            simplifiedText = simplified.toExactString(),
            gcdUsed = gcd,
            steps = steps,
        )
    }

    fun parseNotation(rawInput: String): RepeatingDecimalSpec {
        var s = ExpressionNormalizer.normalize(rawInput).trim().replace(" ", "")
        if (s.isEmpty()) throw MathEvalException.EmptyInput()

        var isNegative = false
        when (s.first()) {
            '-' -> {
                isNegative = true
                s = s.substring(1)
            }
            '+' -> s = s.substring(1)
        }
        if (s.isEmpty()) throw MathEvalException.SyntaxError()

        val hasEllipsis = s.endsWith("...") || s.endsWith("…")
        val core = if (hasEllipsis) s.removeSuffix("...").removeSuffix("…") else s

        val dotIdx = core.indexOf('.')
        if (dotIdx == -1 || core.indexOf('.', dotIdx + 1) != -1) {
            throw MathEvalException.SyntaxError("عدد اعشاری متناوب باید دقیقاً یک ممیز (.) داشته باشد.")
        }

        val intRaw = core.substring(0, dotIdx)
        val fracRaw = core.substring(dotIdx + 1)
        if (intRaw.isNotEmpty() && !intRaw.all { it.isDigit() }) {
            throw MathEvalException.SyntaxError("بخش صحیح عدد نامعتبر است.")
        }
        val cleanInt = if (intRaw.isEmpty()) "0" else intRaw.trimStart('0').ifEmpty { "0" }
        if (fracRaw.isEmpty()) {
            throw MathEvalException.SyntaxError("بخش اعشاری و متناوب عدد وارد نشده است.")
        }

        // Case 1: Explicit parenthesis or bracket repeating block: 0.1(6) or 0.1[6]
        if (!hasEllipsis) {
            val openParen = fracRaw.indexOfFirst { it == '(' || it == '[' }
            if (openParen != -1) {
                val closeChar = if (fracRaw[openParen] == '(') ')' else ']'
                if (!fracRaw.endsWith(closeChar) || fracRaw.indexOf(closeChar) != fracRaw.lastIndex) {
                    throw MathEvalException.SyntaxError("پرانتز یا براکت بخش متناوب نامعتبر است.")
                }
                val nonRep = fracRaw.substring(0, openParen)
                val rep = fracRaw.substring(openParen + 1, fracRaw.lastIndex)
                if (!nonRep.all { it.isDigit() } || rep.isEmpty() || !rep.all { it.isDigit() }) {
                    throw MathEvalException.SyntaxError("ارقام بخش اعشاری و متناوب نامعتبر است.")
                }
                return RepeatingDecimalSpec(isNegative, cleanInt, nonRep, rep)
            }

            // Case 2: Unicode combining overline marks (\u0304 or \u0305)
            if (fracRaw.contains('\u0304') || fracRaw.contains('\u0305')) {
                val nonRep = StringBuilder()
                val rep = StringBuilder()
                var seenOverline = false
                var i = 0
                while (i < fracRaw.length) {
                    val ch = fracRaw[i]
                    if (!ch.isDigit()) throw MathEvalException.SyntaxError()
                    val hasBar = i + 1 < fracRaw.length && (fracRaw[i + 1] == '\u0304' || fracRaw[i + 1] == '\u0305')
                    if (hasBar) {
                        seenOverline = true
                        rep.append(ch)
                        i += 2
                    } else {
                        if (seenOverline) {
                            throw MathEvalException.SyntaxError("رقم غیرتکراری نمی‌تواند بعد از بخش متناوب قرار گیرد.")
                        }
                        nonRep.append(ch)
                        i++
                    }
                }
                if (rep.isEmpty()) throw MathEvalException.SyntaxError()
                return RepeatingDecimalSpec(isNegative, cleanInt, nonRep.toString(), rep.toString())
            }
        }

        // Case 3: Ellipsis `...` or `…` with strict unambiguous repeating pattern detection
        if (hasEllipsis) {
            if (!fracRaw.all { it.isDigit() }) {
                throw MathEvalException.SyntaxError("ارقام قبل از ... نامعتبر است.")
            }
            val detected = detectUnambiguousPeriod(fracRaw)
                ?: throw MathEvalException.SyntaxError(
                    "الگوی تکرار در انتهای عدد مبهم است؛ لطفاً از فرم 0.1(6) یا باکس‌های جداگانه استفاده کنید."
                )
            return RepeatingDecimalSpec(isNegative, cleanInt, detected.first, detected.second)
        }

        throw MathEvalException.SyntaxError(
            "بخش متناوب مشخص نشده است؛ برای مثال از فرم 0.(3) یا 0.1(6) استفاده کنید."
        )
    }

    /**
     * Detects the shortest unambiguous repeating block at the end of [digits]:
     * - Period length 1 requires at least 3 trailing copies (e.g. `333`).
     * - Period length >= 2 requires at least 2 full consecutive trailing copies (e.g. `2727` or `142857142857`).
     * Then strips all contiguous preceding full copies of that period from the suffix boundary.
     */
    private fun detectUnambiguousPeriod(digits: String): Pair<String, String>? {
        val len = digits.length
        for (p in 1..(len / 2)) {
            val block = digits.substring(len - p)
            val minCopies = if (p == 1) 3 else 2
            if (len < p * minCopies) continue
            var allMatch = true
            for (c in 1 until minCopies) {
                val start = len - (c + 1) * p
                if (digits.substring(start, start + p) != block) {
                    allMatch = false
                    break
                }
            }
            if (!allMatch) continue

            // Consume all trailing repetitions of `block`
            var cut = len - p * minCopies
            while (cut >= p && digits.substring(cut - p, cut) == block) {
                cut -= p
            }
            val nonRep = digits.substring(0, cut)
            return nonRep to block
        }
        return null
    }

    private fun buildSteps(
        spec: RepeatingDecimalSpec,
        beforeRepeat: BigInteger,
        withOnePeriod: BigInteger,
        unsignedNum: BigInteger,
        signedNum: BigInteger,
        denBig: BigInteger,
        gcd: BigInteger,
        simplified: BigRational,
    ): List<AlgebraSolutionStep> {
        val n = spec.nonRepeatingPart.length
        val m = spec.repeatingPart.length
        val signPrefix = if (spec.isNegative) "-" else ""
        val powN = BigInteger.TEN.pow(n)
        val powNM = BigInteger.TEN.pow(n + m)
        val expandedTail = "${spec.repeatingPart}${spec.repeatingPart}..."
        val steps = mutableListOf<AlgebraSolutionStep>()

        // Step 1: Original repeating decimal
        steps.add(
            AlgebraSolutionStep(
                description = "نوشتن عدد اعشاری متناوب ورودی و تشخیص بخش غیرتکراری (n = $n رقم) و بخش متناوب (m = $m رقم)",
                mathExpression = "${spec.toCanonicalNotation()} = ${spec.toExpandedDecimalPreview()}",
            )
        )

        // Step 2: Variable assignment
        val absExpanded = "${spec.integerPart}.${spec.nonRepeatingPart}$expandedTail"
        steps.add(
            AlgebraSolutionStep(
                description = "برابر قرار دادن مقدار مثبت عدد با متغیر x (در صورت منفی بودن، علامت در پایان اعمال می‌شود)",
                mathExpression = "x = $absExpanded",
            )
        )

        // Step 3: Multiplication by powers of 10
        val rhsBig = "$withOnePeriod.$expandedTail"
        val rhsSmall = "$beforeRepeat.$expandedTail"
        val multDesc = if (n == 0) {
            "ضرب دو طرف تساوی در 10^$m = $powNM برای انتقال یک دوره تناوب به سمت چپ ممیز"
        } else {
            "ضرب دو طرف در 10^${n + m} = $powNM و همچنین در 10^$n = $powN برای هم‌تراز کردن بخش متناوب"
        }
        val multMath = if (n == 0) {
            "${powNM}x = $rhsBig"
        } else {
            "${powNM}x = $rhsBig\n${powN}x = $rhsSmall"
        }
        steps.add(AlgebraSolutionStep(description = multDesc, mathExpression = multMath))

        // Step 4: Subtraction of equations
        val leftSmall = if (n == 0) "x" else "${powN}x"
        steps.add(
            AlgebraSolutionStep(
                description = "کم کردن دو معادله از یکدیگر تا بخش اعشاری متناوب کاملاً حذف شود",
                mathExpression = "${powNM}x - $leftSmall = $withOnePeriod - $beforeRepeat\n${denBig}x = $unsignedNum",
            )
        )

        // Step 5: Unsimplified fraction (9s-and-0s rule)
        steps.add(
            AlgebraSolutionStep(
                description = "به‌دست آوردن کسر اولیه بر اساس قاعده ۹ و ۰ (${m} رقم ۹ و ${n} رقم ۰ در مخرج)",
                mathExpression = "x = $signPrefix$unsignedNum / $denBig" +
                    if (spec.isNegative && unsignedNum != BigInteger.ZERO) "  ⇒  $signedNum/$denBig" else "",
            )
        )

        // Step 6: Simplified final answer
        val simpDesc = if (gcd > BigInteger.ONE) {
            "ساده‌سازی کسر با تقسیم صورت و مخرج بر ب.م.م ($gcd)"
        } else {
            "کسر به‌دست‌آمده ساده است و پاسخ نهایی به دست می‌آید"
        }
        steps.add(
            AlgebraSolutionStep(
                description = simpDesc,
                mathExpression = "${spec.toCanonicalNotation()} = ${simplified.toExactString()}",
            )
        )

        return steps
    }
}
