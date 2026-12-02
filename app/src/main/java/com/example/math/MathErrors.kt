package com.example.math

sealed class MathEvalException(val persianMessage: String) : RuntimeException(persianMessage) {
    class EmptyInput : MathEvalException("لطفاً ابتدا عبارت را وارد کنید.")
    class SyntaxError(detail: String? = null) : MathEvalException(
        if (detail != null) "ساختار عبارت نامعتبر است: $detail" else "ساختار عبارت نامعتبر است."
    )
    class DivisionByZero : MathEvalException("تقسیم بر صفر مجاز نیست.")
    class DomainError(detail: String = "مقدار خارج از دامنه تعریف است.") : MathEvalException(detail)
    class UnsupportedError(detail: String = "این عبارت در این بخش پشتیبانی نمی‌شود.") : MathEvalException(detail)
}

object ExpressionNormalizer {
    fun normalize(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                '−', '–', '—' -> sb.append('-')
                '×', '⋅', '·' -> sb.append('*')
                '÷' -> sb.append('/')
                '٫' -> sb.append('.')
                '،' -> sb.append(',')
                '²' -> sb.append("^(2)")
                '³' -> sb.append("^(3)")
                '≤' -> sb.append("<=")
                '≥' -> sb.append(">=")
                '≠' -> sb.append("!=")
                '\u200C', '\u200F', '\u200E' -> { /* strip zero-width/bidi control marks */ }
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
