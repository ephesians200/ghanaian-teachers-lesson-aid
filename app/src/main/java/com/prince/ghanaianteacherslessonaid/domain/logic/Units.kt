package com.prince.ghanaianteacherslessonaid.domain.logic

class UnitDef(
    val name: String,
    val toBase: (Double) -> Double,
    val fromBase: (Double) -> Double
) {
    constructor(name: String, factor: Double) : this(name, { it * factor }, { it / factor })
}

/** Unit conversion for the classroom: every unit knows how to reach its category's base unit. */
object Units {
    val categories: LinkedHashMap<String, List<UnitDef>> = linkedMapOf(
        "Length" to listOf(
            UnitDef("millimetre (mm)", 0.001), UnitDef("centimetre (cm)", 0.01), UnitDef("metre (m)", 1.0),
            UnitDef("kilometre (km)", 1000.0), UnitDef("inch (in)", 0.0254), UnitDef("foot (ft)", 0.3048),
            UnitDef("yard (yd)", 0.9144), UnitDef("mile", 1609.344)
        ),
        "Mass" to listOf(
            UnitDef("milligram (mg)", 0.000001), UnitDef("gram (g)", 0.001), UnitDef("kilogram (kg)", 1.0),
            UnitDef("tonne (t)", 1000.0), UnitDef("ounce (oz)", 0.028349523125), UnitDef("pound (lb)", 0.45359237)
        ),
        "Volume" to listOf(
            UnitDef("millilitre (mL)", 0.001), UnitDef("litre (L)", 1.0), UnitDef("cubic metre (m3)", 1000.0),
            UnitDef("cubic centimetre (cm3)", 0.001), UnitDef("UK gallon", 4.54609), UnitDef("US gallon", 3.785411784)
        ),
        "Area" to listOf(
            UnitDef("square centimetre (cm2)", 0.0001), UnitDef("square metre (m2)", 1.0),
            UnitDef("hectare (ha)", 10000.0), UnitDef("square kilometre (km2)", 1_000_000.0),
            UnitDef("acre", 4046.8564224), UnitDef("square foot (ft2)", 0.09290304)
        ),
        "Temperature" to listOf(
            UnitDef("Celsius (C)", { it }, { it }),
            UnitDef("Fahrenheit (F)", { (it - 32.0) * 5.0 / 9.0 }, { it * 9.0 / 5.0 + 32.0 }),
            UnitDef("Kelvin (K)", { it - 273.15 }, { it + 273.15 })
        ),
        "Time" to listOf(
            UnitDef("second", 1.0), UnitDef("minute", 60.0), UnitDef("hour", 3600.0),
            UnitDef("day", 86400.0), UnitDef("week", 604800.0)
        ),
        "Speed" to listOf(
            UnitDef("metre/second (m/s)", 1.0), UnitDef("kilometre/hour (km/h)", 1.0 / 3.6),
            UnitDef("mile/hour (mph)", 0.44704), UnitDef("knot", 0.514444444)
        )
    )

    fun convert(value: Double, from: UnitDef, to: UnitDef): Double = to.fromBase(from.toBase(value))
}
