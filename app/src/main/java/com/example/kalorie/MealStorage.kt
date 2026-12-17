package com.example.kalorie

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class MealStorage(context: Context) {

    private val file = File(context.filesDir, "meals.json")

    suspend fun save(meal: SavedMeal) =
        withContext(Dispatchers.IO) {
            val meals = readInternal().toMutableList()
            meals.add(meal)

            val array = JSONArray()
            meals.forEach { array.put(toJson(it)) }

            val temp = File(file.parentFile, "meals.tmp")
            temp.writeText(array.toString(2))

            if (!temp.renameTo(file)) {
                temp.delete()
                throw java.io.IOException(
                    "Nie udało się zapisać pliku JSON."
                )
            }
        }

    suspend fun load(): List<SavedMeal> =
        withContext(Dispatchers.IO) {
            readInternal()
        }

    private fun readInternal(): List<SavedMeal> {
        if (!file.exists()) return emptyList()

        val array = JSONArray(file.readText())
        val result = mutableListOf<SavedMeal>()

        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val ingredientsJson = obj.getJSONArray("ingredients")
            val ingredients = mutableListOf<MealIngredient>()

            for (j in 0 until ingredientsJson.length()) {
                val item = ingredientsJson.getJSONObject(j)
                val n = item.getJSONObject("nutritionPer100g")

                ingredients.add(
                    MealIngredient(
                        product = FoodProduct(
                            code = item.getString("code"),
                            name = item.getString("name"),
                            nutritionPer100g = Nutrition(
                                calories = n.getDouble("calories"),
                                protein = n.getDouble("protein"),
                                fat = n.getDouble("fat"),
                                carbs = n.getDouble("carbs"),
                                fiber = n.getDouble("fiber")
                            )
                        ),
                        grams = item.getDouble("grams")
                    )
                )
            }

            result.add(
                SavedMeal(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    createdAt = obj.getLong("createdAt"),
                    ingredients = ingredients
                )
            )
        }

        return result
    }

    private fun toJson(meal: SavedMeal): JSONObject {
        val ingredients = JSONArray()

        meal.ingredients.forEach { item ->
            val n = item.product.nutritionPer100g

            ingredients.put(
                JSONObject()
                    .put("code", item.product.code)
                    .put("name", item.product.name)
                    .put("grams", item.grams)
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

        return JSONObject()
            .put("id", meal.id)
            .put("name", meal.name)
            .put("createdAt", meal.createdAt)
            .put("ingredients", ingredients)
    }
}
