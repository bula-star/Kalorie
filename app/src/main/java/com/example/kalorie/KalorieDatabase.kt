
package com.example.kalorie

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MealEntity::class, SavedProduct::class],
    version = 2,
    exportSchema = false
)
abstract class KalorieDatabase : RoomDatabase() {

    abstract fun mealDao(): MealDao

    companion object {
        @Volatile
        private var INSTANCE: KalorieDatabase? = null

        fun getDatabase(context: Context): KalorieDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KalorieDatabase::class.java,
                    "kalorie_database"
                ).addMigrations(migration1To2).build().also { INSTANCE = it }
            }
        }
    }
}
