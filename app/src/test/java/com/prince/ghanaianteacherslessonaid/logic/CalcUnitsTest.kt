package com.prince.ghanaianteacherslessonaid.logic

import com.prince.ghanaianteacherslessonaid.domain.logic.Calc
import com.prince.ghanaianteacherslessonaid.domain.logic.Units
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CalcUnitsTest {
    private fun ev(e: String, deg: Boolean = true) = Calc.evaluate(e, deg)

    @Test fun precedenceAndBrackets() {
        assertEquals(14.0, ev("2+3*4"), 1e-9)
        assertEquals(20.0, ev("(2+3)*4"), 1e-9)
        assertEquals(2.5, ev("10/4"), 1e-9)
        assertEquals(512.0, ev("2^3^2"), 1e-9)
        assertEquals(-4.0, ev("-2^2"), 1e-9)
        assertEquals(14.0, ev("2×7÷1+0"), 1e-9)
    }

    @Test fun percentAndFactorial() {
        assertEquals(0.5, ev("50%"), 1e-9)
        assertEquals(20.0, ev("200*10%"), 1e-9)
        assertEquals(120.0, ev("5!"), 1e-9)
        assertEquals(1.0, ev("0!"), 1e-9)
    }

    @Test fun functionsAndConstants() {
        assertEquals(0.5, ev("sin(30)"), 1e-9)
        assertEquals(0.0, ev("sin(180)"), 0.0)
        assertEquals(1.0, ev("sin(pi/2)", deg = false), 1e-9)
        assertEquals(4.0, ev("sqrt(16)"), 1e-9)
        assertEquals(3.0, ev("log(1000)"), 1e-9)
        assertEquals(1.0, ev("ln(e)"), 1e-9)
        assertEquals(Math.PI * 2, ev("2π"), 1e-9)
        assertEquals(8.0, ev("2(3+1)"), 1e-9)
        assertEquals(30.0, ev("asin(0.5)"), 1e-9)
    }

    @Test fun badInputThrows() {
        for (bad in listOf("", "2+", "(2+3", "2+*3", "foo(3)", "3)", "(-1)!")) {
            try { ev(bad); fail("should fail: $bad") } catch (e: Calc.CalcException) { /* ok */ }
        }
    }

    @Test fun formatting() {
        assertEquals("0.3", Calc.format(0.1 + 0.2))
        assertEquals("14", Calc.format(14.0))
        assertEquals("Error", Calc.format(1.0 / 0.0))
        assertEquals("Error", Calc.format(ev("sqrt(-4)")))
        assertEquals("0.333333333333", Calc.format(1.0 / 3.0))
        assertEquals("-2.5", Calc.format(-2.5))
    }

    private fun conv(cat: String, v: Double, from: String, to: String): Double {
        val list = Units.categories.getValue(cat)
        return Units.convert(v, list.first { it.name.startsWith(from) }, list.first { it.name.startsWith(to) })
    }

    @Test fun unitConversions() {
        assertEquals(1000.0, conv("Length", 1.0, "kilometre", "metre"), 1e-9)
        assertEquals(2.54, conv("Length", 1.0, "inch", "centimetre"), 1e-9)
        assertEquals(212.0, conv("Temperature", 100.0, "Celsius", "Fahrenheit"), 1e-9)
        assertEquals(0.0, conv("Temperature", 273.15, "Kelvin", "Celsius"), 1e-9)
        assertEquals(-40.0, conv("Temperature", -40.0, "Celsius", "Fahrenheit"), 1e-9)
        assertEquals(2.2046, conv("Mass", 1.0, "kilogram", "pound"), 1e-3)
        assertEquals(100.0, conv("Speed", 360.0, "kilometre", "metre") * 1.0, 1e-9)
        assertEquals(10000.0, conv("Area", 1.0, "hectare", "square metre"), 1e-9)
        assertTrue(Units.categories.size >= 7)
    }
}
