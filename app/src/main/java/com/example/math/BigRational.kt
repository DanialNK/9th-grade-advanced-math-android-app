package com.example.math

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

internal fun BigInteger.toIntOrNull(): Int? =
    if (this >= BigInteger.valueOf(Int.MIN_VALUE.toLong()) &&
        this <= BigInteger.valueOf(Int.MAX_VALUE.toLong())
    ) {
        this.toInt()
    } else {
        null
    }

/**
 * Exact arbitrary-precision rational number with canonical positive denominator.
 */
data class BigRational private constructor(
    val num: BigInteger,
    val den: BigInteger,
) : Comparable<BigRational> {

    val signum: Int get() = num.signum()
    val isZero: Boolean get() = num == BigInteger.ZERO
    val isOne: Boolean get() = num == BigInteger.ONE && den == BigInteger.ONE
    val isInteger: Boolean get() = den == BigInteger.ONE

    operator fun unaryMinus(): BigRational = BigRational(num.negate(), den)

    operator fun plus(other: BigRational): BigRational =
        of(num * other.den + other.num * den, den * other.den)

    operator fun minus(other: BigRational): BigRational =
        of(num * other.den - other.num * den, den * other.den)

    operator fun times(other: BigRational): BigRational =
        of(num * other.num, den * other.den)

    operator fun div(other: BigRational): BigRational {
        if (other.isZero) throw MathEvalException.DivisionByZero()
        return of(num * other.den, den * other.num)
    }

    fun abs(): BigRational = if (num < BigInteger.ZERO) -this else this

    fun pow(exponent: Int): BigRational {
        if (exponent == 0) return ONE
        if (exponent < 0) {
            if (isZero) throw MathEvalException.DivisionByZero()
            val posExp = -exponent
            return of(den.pow(posExp), num.pow(posExp))
        }
        return of(num.pow(exponent), den.pow(exponent))
    }

    override fun compareTo(other: BigRational): Int =
        (num * other.den).compareTo(other.num * den)

    fun toDouble(): Double = toBigDecimal(18).toDouble()

    fun toBigDecimal(scale: Int = 16): BigDecimal {
        if (isZero) return BigDecimal.ZERO
        // Check if exact terminating decimal (den has only prime factors 2 and 5)
        var d = den
        var pow2 = 0
        var pow5 = 0
        val two = BigInteger.valueOf(2)
        val five = BigInteger.valueOf(5)
        while (d.mod(two) == BigInteger.ZERO) {
            d /= two
            pow2++
        }
        while (d.mod(five) == BigInteger.ZERO) {
            d /= five
            pow5++
        }
        return if (d == BigInteger.ONE) {
            val exactScale = maxOf(pow2, pow5)
            BigDecimal(num).divide(BigDecimal(den), exactScale, RoundingMode.UNNECESSARY)
        } else {
            BigDecimal(num).divide(BigDecimal(den), scale, RoundingMode.HALF_UP)
        }
    }

    fun toExactString(): String = if (isInteger) num.toString() else "$num/$den"

    fun toDecimalString(maxDecimals: Int = 10): String {
        if (isZero) return "0"
        val bd = toBigDecimal(maxDecimals)
        val stripped = bd.stripTrailingZeros()
        return if (stripped.scale() <= 0) {
            stripped.toPlainString()
        } else {
            stripped.toPlainString()
        }
    }

    fun toScientificString(sigFigs: Int = 10): String {
        if (isZero) return "0"
        val mc = MathContext(maxOf(sigFigs + 6, 16), RoundingMode.HALF_UP)
        val bd = BigDecimal(num).divide(BigDecimal(den), mc)
        return formatBigDecimalScientific(bd, sigFigs)
    }

    override fun toString(): String = toExactString()

    companion object {
        val ZERO = BigRational(BigInteger.ZERO, BigInteger.ONE)
        val ONE = BigRational(BigInteger.ONE, BigInteger.ONE)
        val MINUS_ONE = BigRational(BigInteger.valueOf(-1), BigInteger.ONE)

        fun of(num: Long, den: Long = 1L): BigRational =
            of(BigInteger.valueOf(num), BigInteger.valueOf(den))

        fun of(num: BigInteger, den: BigInteger = BigInteger.ONE): BigRational {
            if (den == BigInteger.ZERO) throw MathEvalException.DivisionByZero()
            if (num == BigInteger.ZERO) return ZERO
            val sign = if (den < BigInteger.ZERO) -1 else 1
            val absNum = if (sign < 0) num.negate() else num
            val absDen = den.abs()
            val g = absNum.abs().gcd(absDen)
            return BigRational(absNum / g, absDen / g)
        }

        fun parseDecimal(raw: String): BigRational {
            val s = raw.trim()
            if (s.isEmpty()) throw MathEvalException.SyntaxError()
            return try {
                val bd = BigDecimal(s)
                fromBigDecimal(bd)
            } catch (_: NumberFormatException) {
                throw MathEvalException.SyntaxError()
            }
        }

        fun fromBigDecimal(bd: BigDecimal): BigRational {
            val normalized = bd.stripTrailingZeros()
            val scale = normalized.scale()
            return if (scale <= 0) {
                of(normalized.toBigIntegerExact(), BigInteger.ONE)
            } else {
                val den = BigInteger.TEN.pow(scale)
                of(normalized.unscaledValue(), den)
            }
        }

        fun formatBigDecimalClean(bd: BigDecimal, maxDecimals: Int = 10): String {
            if (bd.compareTo(BigDecimal.ZERO) == 0) return "0"
            val rounded = bd.setScale(maxDecimals, RoundingMode.HALF_UP).stripTrailingZeros()
            return if (rounded.compareTo(BigDecimal.ZERO) == 0) "0" else rounded.toPlainString()
        }

        fun formatBigDecimalScientific(bd: BigDecimal, sigFigs: Int = 10): String {
            if (bd.compareTo(BigDecimal.ZERO) == 0) return "0"
            val negative = bd.signum() < 0
            val absVal = bd.abs().round(MathContext(sigFigs, RoundingMode.HALF_UP)).stripTrailingZeros()
            val str = absVal.unscaledValue().toString()
            val exponent = (str.length - 1) - absVal.scale()
            val mantissaStr = if (str.length == 1) {
                str
            } else {
                val trimmedFrac = str.substring(1).trimEnd('0')
                if (trimmedFrac.isEmpty()) str.substring(0, 1) else "${str[0]}.$trimmedFrac"
            }
            val signPrefix = if (negative) "-" else ""
            return "$signPrefix$mantissaStr × 10^$exponent"
        }

        /**
         * Returns integer n-th root if exact, else null.
         */
        fun exactIntRoot(value: BigInteger, n: Int): BigInteger? {
            if (n <= 0) return null
            if (value == BigInteger.ZERO) return BigInteger.ZERO
            if (value == BigInteger.ONE) return BigInteger.ONE
            if (value < BigInteger.ZERO) {
                if (n % 2 == 0) return null
                val pos = exactIntRoot(value.negate(), n) ?: return null
                return pos.negate()
            }
            // Binary search for integer root
            var low = BigInteger.ONE
            var high = value
            while (low <= high) {
                val mid = (low + high).shiftRight(1)
                val p = powBigInt(mid, n, value)
                when {
                    p == 0 -> return mid
                    p < 0 -> low = mid + BigInteger.ONE
                    else -> high = mid - BigInteger.ONE
                }
            }
            return null
        }

        private fun powBigInt(base: BigInteger, exp: Int, limit: BigInteger): Int {
            var res = BigInteger.ONE
            for (i in 0 until exp) {
                res *= base
                if (res > limit) return 1
            }
            return res.compareTo(limit)
        }

        /**
         * Simplifies sqrt(a/b) into (coeffNum / coeffDen) * sqrt(radicand),
         * where radicand is square-free positive BigInteger.
         */
        fun simplifySqrt(value: BigRational): Pair<BigRational, BigInteger>? {
            if (value.signum < 0) return null
            if (value.isZero) return BigRational.ZERO to BigInteger.ONE
            // sqrt(num / den) = sqrt(num * den) / den
            val product = value.num * value.den
            val (outFactor, squareFree) = factorOutSquares(product)
            return of(outFactor, value.den) to squareFree
        }

        private fun factorOutSquares(n: BigInteger): Pair<BigInteger, BigInteger> {
            if (n == BigInteger.ONE) return BigInteger.ONE to BigInteger.ONE
            // Limit trial division for very huge numbers to keep UI instant
            if (n.bitLength() > 62) {
                val root = exactIntRoot(n, 2)
                return if (root != null) root to BigInteger.ONE else BigInteger.ONE to n
            }
            var rem = n.toLong()
            var out = 1L
            var squareFree = 1L
            var factor = 2L
            while (factor * factor <= rem) {
                var count = 0
                while (rem % factor == 0L) {
                    rem /= factor
                    count++
                }
                repeat(count / 2) { out *= factor }
                if (count % 2 == 1) {
                    squareFree *= factor
                }
                factor += if (factor == 2L) 1L else 2L
            }
            if (rem > 1L) {
                squareFree *= rem
            }
            return BigInteger.valueOf(out) to BigInteger.valueOf(squareFree)
        }
    }
}
