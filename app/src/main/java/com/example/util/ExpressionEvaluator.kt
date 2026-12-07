package com.example.util

import kotlin.math.*

class ExpressionEvaluator(private val isRadians: Boolean = true) {

    fun evaluate(expression: String): Double {
        val sanitized = sanitize(expression)
        if (sanitized.isBlank()) return 0.0
        return Parser(sanitized, isRadians).parse()
    }

    private fun sanitize(expr: String): String {
        return expr
            .replace("×", "*")
            .replace("÷", "/")
            .replace("π", "pi")
            .replace("√", "sqrt")
    }

    private class Parser(private val input: String, private val isRadians: Boolean) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < input.length) input[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < input.length) throw IllegalArgumentException("Unexpected character: " + ch.toChar())
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                if (eat('+'.code)) {
                    x += parseTerm()
                } else if (eat('-'.code)) {
                    x -= parseTerm()
                } else {
                    return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                if (eat('*'.code)) {
                    x *= parseFactor()
                } else if (eat('/'.code)) {
                    val divisor = parseFactor()
                    if (divisor == 0.0) throw ArithmeticException("Division by zero")
                    x /= divisor
                } else if (eat('%'.code)) {
                    x %= parseFactor()
                } else {
                    return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing closing parenthesis")
            } else if (ch >= '0'.code && ch <= '9'.code || ch == '.'.code) {
                while (ch >= '0'.code && ch <= '9'.code || ch == '.'.code) nextChar()
                val numStr = input.substring(startPos, pos)
                x = numStr.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number: $numStr")
            } else if (ch >= 'a'.code && ch <= 'z'.code) {
                while (ch >= 'a'.code && ch <= 'z'.code) nextChar()
                val name = input.substring(startPos, pos)
                if (name == "pi") {
                    x = PI
                } else if (name == "e") {
                    x = E
                } else {
                    val arg = parseFactor()
                    x = when (name) {
                        "sin" -> {
                            val radians = if (isRadians) arg else Math.toRadians(arg)
                            sin(radians)
                        }
                        "cos" -> {
                            val radians = if (isRadians) arg else Math.toRadians(arg)
                            cos(radians)
                        }
                        "tan" -> {
                            val radians = if (isRadians) arg else Math.toRadians(arg)
                            tan(radians)
                        }
                        "asin" -> {
                            if (arg < -1.0 || arg > 1.0) throw ArithmeticException("asin domain error")
                            val rad = asin(arg)
                            if (isRadians) rad else Math.toDegrees(rad)
                        }
                        "acos" -> {
                            if (arg < -1.0 || arg > 1.0) throw ArithmeticException("acos domain error")
                            val rad = acos(arg)
                            if (isRadians) rad else Math.toDegrees(rad)
                        }
                        "atan" -> {
                            val rad = atan(arg)
                            if (isRadians) rad else Math.toDegrees(rad)
                        }
                        "log" -> {
                            if (arg <= 0.0) throw ArithmeticException("log of non-positive number")
                            log10(arg)
                        }
                        "ln" -> {
                            if (arg <= 0.0) throw ArithmeticException("ln of non-positive number")
                            ln(arg)
                        }
                        "sqrt" -> {
                            if (arg < 0.0) throw ArithmeticException("Square root of negative number")
                            sqrt(arg)
                        }
                        "cbrt" -> {
                            cbrt(arg)
                        }
                        else -> throw IllegalArgumentException("Unknown function: $name")
                    }
                }
            } else {
                throw IllegalArgumentException("Unexpected token: " + ch.toChar())
            }

            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }

            return x
        }
    }
}
