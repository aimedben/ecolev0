package com.example.licensing

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

/**
 * Évaluateur arithmétique et scientifique pur Kotlin (sans `eval` ni dépendance externe).
 * Utilise `BigDecimal`/`BigInteger` pour garantir une précision entière exacte sur les
 * factorielles (jusqu'à 20!), puissances, parenthèses et opérations de base.
 */
object CalculatorEvaluator {
    const val MAX_FACTORIAL_OPERAND = 20
    private const val MAX_EXPONENT = 24
    private const val MAX_EXPRESSION_LENGTH = 128
    private const val MAX_RESULT_DIGITS = 64
    private val DIVISION_CONTEXT = MathContext(18, RoundingMode.HALF_UP)

    fun normalizeExpression(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_EXPRESSION_LENGTH) return null
        return buildString(trimmed.length) {
            for (ch in trimmed) {
                val mapped = when (ch) {
                    in '0'..'9', '.', '+', '-', '*', '/', '^', '!', '(', ')' -> ch
                    ' ', '\t', '\u00A0' -> continue
                    ',' -> '.'
                    '×', '·', 'x', 'X' -> '*'
                    '÷' -> '/'
                    '\u2212', '\u2013', '\u2014' -> '-'
                    in '\u0660'..'\u0669' -> ('0'.code + (ch.code - '\u0660'.code)).toChar()
                    in '\u06F0'..'\u06F9' -> ('0'.code + (ch.code - '\u06F0'.code)).toChar()
                    else -> return null
                }
                append(mapped)
            }
        }.takeIf { it.isNotEmpty() }
    }

    fun evaluate(raw: String): BigDecimal? {
        val normalized = normalizeExpression(raw) ?: return null
        return runCatching {
            val parser = Parser(normalized)
            val result = parser.parseExpression()
            if (!parser.isAtEnd()) return null
            if (result.precision() > MAX_RESULT_DIGITS && result.stripTrailingZeros().scale() <= 0) {
                return null
            }
            result.stripTrailingZeros().let {
                if (it.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else it
            }
        }.getOrNull()
    }

    fun evaluateToExactLongOrNull(raw: String): Long? {
        val value = evaluate(raw) ?: return null
        return runCatching { value.longValueExact() }.getOrNull()
    }

    fun formatResult(value: BigDecimal): String {
        val cleaned = if (value.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal.ZERO
        } else {
            value.stripTrailingZeros()
        }
        return cleaned.toPlainString()
    }

    fun factorial(n: Int): BigInteger? {
        if (n < 0 || n > MAX_FACTORIAL_OPERAND) return null
        var acc = BigInteger.ONE
        for (i in 2..n) {
            acc = acc.multiply(BigInteger.valueOf(i.toLong()))
        }
        return acc
    }

    private class Parser(private val src: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= src.length

        private fun peek(): Char? = if (pos < src.length) src[pos] else null

        private fun advance(): Char = src[pos++]

        private fun match(ch: Char): Boolean {
            if (peek() == ch) {
                pos++
                return true
            }
            return false
        }

        // expression := term (('+' | '-') term)*
        fun parseExpression(): BigDecimal {
            var left = parseTerm()
            while (true) {
                left = when {
                    match('+') -> left.add(parseTerm())
                    match('-') -> left.subtract(parseTerm())
                    else -> break
                }
            }
            return left
        }

        // term := unary (('*' | '/') unary | implicitMul)*
        private fun parseTerm(): BigDecimal {
            var left = parseUnary()
            while (true) {
                left = when {
                    match('*') -> left.multiply(parseUnary())
                    match('/') -> {
                        val right = parseUnary()
                        if (right.compareTo(BigDecimal.ZERO) == 0) {
                            throw ArithmeticException("Division by zero")
                        }
                        divideExactOrApprox(left, right)
                    }
                    peek() == '(' -> left.multiply(parseUnary())
                    else -> break
                }
            }
            return left
        }

        // unary := ('+' | '-') unary | power
        private fun parseUnary(): BigDecimal = when {
            match('+') -> parseUnary()
            match('-') -> parseUnary().negate()
            else -> parsePower()
        }

        // power := postfix ('^' unary)? (right-associative)
        private fun parsePower(): BigDecimal {
            val base = parsePostfix()
            if (match('^')) {
                val exponentValue = parseUnary()
                val exp = exponentValue.intValueExact()
                if (exp < 0 || exp > MAX_EXPONENT) {
                    throw ArithmeticException("Exponent out of supported range")
                }
                if (exp == 0) return BigDecimal.ONE
                val intBase = runCatching { base.toBigIntegerExact() }.getOrNull()
                if (intBase != null && intBase.abs().bitLength().toLong() * exp > 220L) {
                    throw ArithmeticException("Result too large")
                }
                return base.pow(exp)
            }
            return base
        }

        // postfix := primary ('!')*
        private fun parsePostfix(): BigDecimal {
            var value = parsePrimary()
            while (match('!')) {
                val n = value.intValueExact()
                val fact = factorial(n) ?: throw ArithmeticException("Factorial out of range")
                value = BigDecimal(fact)
            }
            return value
        }

        // primary := number | '(' expression ')'
        private fun parsePrimary(): BigDecimal {
            if (match('(')) {
                val inner = parseExpression()
                if (!match(')')) {
                    throw IllegalArgumentException("Missing closing parenthesis")
                }
                return inner
            }
            return parseNumber()
        }

        private fun parseNumber(): BigDecimal {
            val start = pos
            var seenDot = false
            while (true) {
                val c = peek() ?: break
                when {
                    c in '0'..'9' -> advance()
                    c == '.' && !seenDot -> {
                        seenDot = true
                        advance()
                    }
                    else -> break
                }
            }
            if (pos == start || (pos - start == 1 && src[start] == '.')) {
                throw IllegalArgumentException("Expected number at position $pos")
            }
            return BigDecimal(src.substring(start, pos))
        }

        private fun divideExactOrApprox(left: BigDecimal, right: BigDecimal): BigDecimal =
            runCatching { left.divide(right) }
                .getOrElse { left.divide(right, DIVISION_CONTEXT) }
    }
}
