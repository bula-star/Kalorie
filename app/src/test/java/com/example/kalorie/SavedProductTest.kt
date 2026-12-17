package com.example.kalorie

import org.junit.Assert.*
import org.junit.Test

class SavedProductTest {
    private val meal = MealEntity("1", "local", "Obiad", 123L, 0.0, 0.0, 0.0, 0.0, 0.0, "[]")
    private val product = FoodProduct("123", "Ryż biały", Nutrition(350.0, 7.0, 1.0, 78.0, 2.0))

    @Test fun productRetainsLabelAndCanBeRescaled() {
        val saved = product.savedFor(meal)
        assertEquals(meal.userId, saved.userId)
        assertEquals(meal.createdAt, saved.lastUsed)
        assertEquals(product, saved.toProduct())
        assertEquals(175.0, MealIngredient(saved.toProduct(), 50.0).nutrition.calories, 0.001)
    }

    @Test fun localFilterMatchesPolishNamesAndPreservesOrder() {
        val rice = product.savedFor(meal)
        val milk = product.copy(code = "local-1", name = "Mleko").savedFor(meal)
        val products = listOf(milk, rice)
        assertEquals(listOf(rice), products.matching(" RYŻ "))
        assertEquals(products, products.matching(""))
        assertTrue(products.matching("jogurt").isEmpty())
    }
}
