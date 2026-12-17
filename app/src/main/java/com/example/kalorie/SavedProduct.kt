package com.example.kalorie

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import org.json.JSONArray
import org.json.JSONException

@Entity(tableName = "saved_products", primaryKeys = ["userId", "code"])
data class SavedProduct(
    val userId: String,
    val code: String,
    val name: String,
    @Embedded val nutrition: Nutrition,
    val lastUsed: Long
) {
    fun toProduct() = FoodProduct(code, name, nutrition)
}

fun FoodProduct.savedFor(meal: MealEntity) =
    SavedProduct(meal.userId, code, name, nutritionPer100g, meal.createdAt)

internal fun List<SavedProduct>.matching(query: String) =
    filter { it.name.contains(query.trim(), ignoreCase = true) }

internal val migration1To2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE saved_products (
                userId TEXT NOT NULL, code TEXT NOT NULL, name TEXT NOT NULL,
                calories REAL NOT NULL, protein REAL NOT NULL, fat REAL NOT NULL,
                carbs REAL NOT NULL, fiber REAL NOT NULL, lastUsed INTEGER NOT NULL,
                PRIMARY KEY(userId, code))"""
        )
        // Najświeższy wpis zastępuje wcześniejsze dane tego samego produktu.
        db.query("SELECT userId, createdAt, ingredientsJson FROM meals ORDER BY createdAt").use { rows ->
            while (rows.moveToNext()) {
                val items = try {
                    JSONArray(rows.getString(2))
                } catch (_: JSONException) {
                    continue
                }
                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    val n = item.optJSONObject("nutritionPer100g") ?: continue
                    val code = item.optString("code")
                    val name = item.optString("name")
                    if (code.isBlank() || name.isBlank() || !n.optDouble("calories").isFinite()) continue
                    db.execSQL(
                        """INSERT OR REPLACE INTO saved_products
                            (userId, code, name, calories, protein, fat, carbs, fiber, lastUsed)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                        arrayOf<Any>(
                            rows.getString(0), code, name, n.getDouble("calories"),
                            n.optDouble("protein", 0.0), n.optDouble("fat", 0.0),
                            n.optDouble("carbs", 0.0), n.optDouble("fiber", 0.0), rows.getLong(1)
                        )
                    )
                }
            }
        }
    }
}
