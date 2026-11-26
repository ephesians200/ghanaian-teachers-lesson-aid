package com.prince.ghanaianteacherslessonaid.domain.logic

import java.math.BigDecimal
import java.math.MathContext

/**
 * A small scientific-calculator expression evaluator.
 * Supports + - * / x (times) and (divide) signs, ^ ( ) % !, implicit multiplication ("2(3+4)", "2pi"),
 * functions sin cos tan asin acos atan sqrt cbrt log (base 10) ln exp abs,
 * constants pi and e. Trig works in degrees or radians.
 */
object Calc {
    class CalcException(message: String) : Exception(message)

    fun evaluate(expression: String, degrees: Boolean = true): Double =
        Parser(expression, degrees).parseAll()

    /** 12 significant digits, no floating-point noise (0.1+0.2 -> "0.3"). */
    fun format(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        if (value == 0.0) return "0"
        val bd = BigDecimal(value).round(MathContext(12)).stripTrailingZeros()
        val abs = Math.abs(value)
        return if (abs >= 1e15 || abs < 1e-9) {
            String.format(java.util.Locale.US, "%.8E", value).replace(Regex("\\.?0+E"), "E")
        } else {
            bd.toPlainString()
        }
    }

    private class Parser(input: String, private val degrees: Boolean) {
        private val s = input
            .replace('×', '*').replace('÷', '/').replace('π', 'p').replace(" ", "")
            .replace("pi", "p").replace('√', 'r')
            .lowercase()
        private var pos = 0

        fun parseAll(): Double {
            if (s.isEmpty()) throw CalcException("Empty")
            val v = expr()
            if (pos != s.length) throw CalcException("Unexpected '${s[pos]}'")
            return v
        }

        private fun peek(): Char? = s.getOrNull(pos)

        private fun expr(): Double {
            var v = term()
            while (true) {
                when (peek()) {
                    '+' -> { pos++; v += term() }
                    '-' -> { pos++; v -= term() }
                    else -> return v
                }
            }
        }

        private fun startsPrimary(c: Char?): Boolean =
            c != null && (c.isDigit() || c == '.' || c == '(' || c == 'p' || c == 'r' || c.isLetter())

        private fun term(): Double {
            var v = unary()
            while (true) {
                val c = peek()
                when {
                    c == '*' -> { pos++; v *= unary() }
                    c == '/' -> { pos++; v /= unary() }
                    startsPrimary(c) -> v *= unary()       // implicit multiplication: 2(3), 2pi, 3sin(30)
                    else -> return v
                }
            }
        }

        private fun unary(): Double = when (peek()) {
            '-' -> { pos++; -unary() }
            '+' -> { pos++; unary() }
            else -> power()
        }

        private fun power(): Double {
            val base = postfix()
            if (peek() == '^') {
                pos++
                return Math.pow(base, unary())   // right-associative: 2^3^2 = 2^(3^2)
            }
            return base
        }

        private fun postfix(): Double {
            var v = primary()
            while (true) {
                when (peek()) {
                    '%' -> { pos++; v /= 100.0 }
                    '!' -> { pos++; v = factorial(v) }
                    else -> return v
                }
            }
        }

        private fun factorial(v: Double): Double {
            if (v < 0 || v != Math.floor(v) || v > 170) throw CalcException("Factorial needs a whole number from 0 to 170")
            var r = 1.0
            for (i in 2..v.toInt()) r *= i
            return r
        }

        private fun primary(): Double {
            val c = peek() ?: throw CalcException("Incomplete expression")
            return when {
                c.isDigit() || c == '.' -> number()
                c == '(' -> {
                    pos++
                    val v = expr()
                    if (peek() != ')') throw CalcException("Missing )")
                    pos++
                    v
                }
                c == 'p' -> { pos++; Math.PI }
                c == 'r' -> { pos++; function("sqrt") }
                c.isLetter() -> {
                    val start = pos
                    while (peek()?.isLetter() == true) pos++
                    val name = s.substring(start, pos)
                    if (name == "e") Math.E else function(name)
                }
                else -> throw CalcException("Unexpected '$c'")
            }
        }

        private fun number(): Double {
            val start = pos
            while (peek()?.let { it.isDigit() || it == '.' } == true) pos++
            // scientific notation like 2e5 is not supported, because 'e' is the constant
            return s.substring(start, pos).toDoubleOrNull() ?: throw CalcException("Bad number")
        }

        private fun function(name: String): Double {
            if (peek() != '(') {
                // allow "sqrt16" style: argument is the next unary
                return apply(name, unary())
            }
            pos++
            val arg = expr()
            if (peek() != ')') throw CalcException("Missing )")
            pos++
            return apply(name, arg)
        }

        private fun rad(x: Double) = if (degrees) Math.toRadians(x) else x
        private fun deg(x: Double) = if (degrees) Math.toDegrees(x) else x

        private fun apply(name: String, x: Double): Double = when (name) {
            "sin" -> cleanTrig(Math.sin(rad(x)))
            "cos" -> cleanTrig(Math.cos(rad(x)))
            "tan" -> if (degrees && Math.abs(Math.cos(rad(x))) < 1e-12) Double.NaN else cleanTrig(Math.tan(rad(x)))
            "asin" -> deg(Math.asin(x))
            "acos" -> deg(Math.acos(x))
            "atan" -> deg(Math.atan(x))
            "sqrt" -> if (x < 0) Double.NaN else Math.sqrt(x)
            "cbrt" -> Math.cbrt(x)
            "log" -> Math.log10(x)
            "ln" -> Math.log(x)
            "exp" -> Math.exp(x)
            "abs" -> Math.abs(x)
            else -> throw CalcException("Unknown function $name")
        }

        /** sin(180) = 1.2e-16 in floating point; show 0. */
        private fun cleanTrig(v: Double) = if (Math.abs(v) < 1e-12) 0.0 else v
    }
}
