
package com.example.kalorie

import org.json.JSONArray
import org.json.JSONObject

fun ingredientsToJson(
    ingredients: List<MealIngredient>
): String {
    val array = JSONArray()

    ingredients.forEach { ingredient ->
        val n = ingredient.product.nutritionPer100g

        array.put(
            JSONObject()
                .put("code", ingredient.product.code)
                .put("name", ingredient.product.name)
                .put("grams", ingredient.grams)
                .put(
                    "nutritionPer100g",
                    JSONObject()
                        .put("calories", n.calories)
                        .put("protein", n.protein)
                        .put("fat", n.fat)
                        .put("carbs", n.carbs)
                        .put("fiber", n.fiber)
                )
        )
    }

    return array.toString()
}
