package com.example.kalorie

import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

internal val LocalMassUnit = staticCompositionLocalOf { MassUnit.GRAM }

internal enum class MassUnit(val symbol: String, val gramsPerUnit: Double, val reference: Int) {
    GRAM("g", 1.0, 100),
    OUNCE("oz", 28.349523125, 1);

    val referenceLabel get() = "$reference $symbol"
    val referenceGrams get() = toGrams(reference.toDouble())
    fun toGrams(value: Double) = value * gramsPerUnit
    fun fromGrams(grams: Double) = grams / gramsPerUnit

    fun number(grams: Double): String {
        val pattern = if (this == OUNCE) "%.2f" else "%.1f"
        return pattern.format(Locale.forLanguageTag("pl-PL"), fromGrams(grams))
    }

    fun format(grams: Double) = "${number(grams)} $symbol"

    fun goalText(grams: Double) = if (this == GRAM && grams % 1.0 == 0.0)
        grams.toLong().toString() else "%.2f".format(Locale.forLanguageTag("pl-PL"), fromGrams(grams))

    fun progressText(grams: Double, goal: Double) = "${number(grams)} / ${goalText(goal)} $symbol"

    fun parseGoal(input: String, current: Double): Double? {
        val text = input.trim().replace(',', '.')
        if (!text.matches(Regex("""[0-9]+(\.[0-9]{1,2})?"""))) return null
        val amount = text.toDoubleOrNull() ?: return null
        // Ponowny zapis wyświetlonej wartości nie powinien zaokrąglać celu.
        if (amount == goalText(current).replace(',', '.').toDouble()) return current
        return toGrams(amount).takeIf { it in 0.01..100000.0 && goalText(it) != "0,00" }
    }
}
