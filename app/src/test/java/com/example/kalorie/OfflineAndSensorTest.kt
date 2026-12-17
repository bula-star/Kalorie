package com.example.kalorie

import org.junit.Assert.*
import org.junit.Test

class OfflineAndSensorTest {
    @Test fun counterUsesDeltasAndHandlesReset() {
        val counter = StepCounter()
        assertEquals(listOf(0, 3, 0, 0, 2), listOf(400, 403, 403, 1, 3).map(counter::delta))
    }

    @Test fun manualValuesScaleToPortion() {
        val label = requireNotNull(parseLabel(listOf("120", "2,5", "4", "10", "")))
        val ingredient = MealIngredient(FoodProduct("local", "Test", label), 150.0)
        assertEquals(Nutrition(180.0, 3.75, 6.0, 15.0, 0.0), ingredient.nutrition)
    }

    @Test fun invalidLabelIsRejected() {
        for (value in listOf("", "NaN", "Infinity", "-1", "abc", "1001")) {
            assertNull(parseLabel(listOf(value, "", "", "", "")))
        }
        assertNull(parseLabel(listOf("100", "101", "", "", "")))
    }
}
