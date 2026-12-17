package com.example.kalorie

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class NutritionGoals(
    val calories: Int = 2200,
    val protein: Double = 140.0,
    val fat: Double = 75.0,
    val carbs: Double = 250.0
)

class KaloriePreferences(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences(
        "kalorie_settings", Context.MODE_PRIVATE
    )

    private fun readMass(key: String, fallback: Int): Double =
        sp.getString("${key}_grams", null)?.toDoubleOrNull() ?: sp.getInt(key, fallback).toDouble()

    private val _goals = MutableStateFlow(
        NutritionGoals(
            calories = sp.getInt("calories", 2200),
            protein = readMass("protein", 140),
            fat = readMass("fat", 75),
            carbs = readMass("carbs", 250)
        )
    )
    val goals: StateFlow<NutritionGoals> = _goals

    private val _darkTheme = MutableStateFlow(sp.getBoolean("dark", false))
    val darkTheme: StateFlow<Boolean> = _darkTheme

    private val _useOunces = MutableStateFlow(sp.getBoolean("ounces", false))
    val useOunces: StateFlow<Boolean> = _useOunces

    fun updateGoal(key: String, value: Double) {
        if (value !in 0.01..100000.0 || (key == "calories" && value % 1.0 != 0.0)) return
        val old = _goals.value
        _goals.value = when (key) {
            "calories" -> old.copy(calories = value.toInt())
            "protein" -> old.copy(protein = value)
            "fat" -> old.copy(fat = value)
            "carbs" -> old.copy(carbs = value)
            else -> return
        }
        if (key == "calories") sp.edit().putInt(key, value.toInt()).apply()
        else sp.edit().putString("${key}_grams", value.toString()).apply()
    }

    fun setDarkTheme(value: Boolean) {
        _darkTheme.value = value
        sp.edit().putBoolean("dark", value).apply()
    }

    fun setUseOunces(value: Boolean) {
        _useOunces.value = value
        sp.edit().putBoolean("ounces", value).apply()
    }
}
