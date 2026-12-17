package com.example.kalorie

data class Nutrition(
    val calories: Double = 0.0,
    val protein: Double = 0.0,
    val fat: Double = 0.0,
    val carbs: Double = 0.0,
    val fiber: Double = 0.0
) {
    fun forGrams(grams: Double): Nutrition {
        val factor = grams / 100.0
        return Nutrition(
            calories * factor,
            protein * factor,
            fat * factor,
            carbs * factor,
            fiber * factor
        )
    }

    operator fun plus(other: Nutrition) = Nutrition(
        calories + other.calories,
        protein + other.protein,
        fat + other.fat,
        carbs + other.carbs,
        fiber + other.fiber
    )
}

data class FoodProduct(
    val code: String,
    val name: String,
    val nutritionPer100g: Nutrition
)

data class MealIngredient(
    val product: FoodProduct,
    val grams: Double
) {
    val nutrition: Nutrition
        get() = product.nutritionPer100g.forGrams(grams)
}

data class SavedMeal(
    val id: String,
    val name: String,
    val createdAt: Long,
    val ingredients: List<MealIngredient>
) {
    val totalNutrition: Nutrition
        get() = ingredients.fold(Nutrition()) { total, item ->
            total + item.nutrition
        }
}

internal const val PAGE_SIZE = 10

data class ProductPage(val products: List<FoodProduct>, val hasMore: Boolean)

internal fun hasNextPage(page: Int, received: Int, count: Long): Boolean =
    received >= PAGE_SIZE && (count < 0 || page.toLong() * PAGE_SIZE < count)

data class SearchState(
    val products: List<FoodProduct> = emptyList(),
    val nextPage: Int? = 1,
    val loading: Boolean = false,
    val error: String? = null
) {
    fun append(page: ProductPage) = SearchState(
        products = (products + page.products).distinctBy { it.code },
        nextPage = if (page.hasMore) nextPage?.plus(1) else null
    )
}

internal fun productResults(saved: List<SavedProduct>, query: String, online: Boolean,
                            remote: List<FoodProduct>): List<FoodProduct> {
    val local = saved.matching(query).map { it.toProduct() }
    if (!online || query.isBlank()) return local
    return (local + remote).distinctBy { it.code }
}
