package com.example.kalorie

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MealDao {

    @Query(
        "SELECT * FROM meals WHERE userId = :userId " +
                "ORDER BY createdAt DESC"
    )
    fun observeMeals(userId: String): Flow<List<MealEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(meal: MealEntity)

    @Query("SELECT * FROM saved_products WHERE userId = :userId ORDER BY lastUsed DESC, name")
    fun observeProducts(userId: String): Flow<List<SavedProduct>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<SavedProduct>)

    @Transaction
    suspend fun saveWithProducts(meal: MealEntity, ingredients: List<MealIngredient>) {
        insertMeal(meal)
        insertProducts(ingredients.map { it.product.savedFor(meal) })
    }

    @Query("DELETE FROM meals WHERE id = :id AND userId = :userId")
    suspend fun deleteMeal(id: String, userId: String)
}
