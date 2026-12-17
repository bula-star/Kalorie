
package com.example.kalorie

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(application: Application) :
    AndroidViewModel(application) {

    private val dao = KalorieDatabase
        .getDatabase(application)
        .mealDao()

    private val _userId = MutableStateFlow("local")
    val userId: StateFlow<String> = _userId

    @OptIn(ExperimentalCoroutinesApi::class)
    val meals = _userId.flatMapLatest { id ->
        dao.observeMeals(id)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList<MealEntity>()
    )

    fun setUser(id: String?) {
        _userId.value = id ?: "local"
    }

    fun savedProducts() = dao.observeProducts(_userId.value)

    suspend fun saveMeal(meal: MealEntity, ingredients: List<MealIngredient>): Result<Unit> {
        return try {
            check(meal.userId == _userId.value)
            dao.saveWithProducts(meal, ingredients)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteMeal(id: String) {
        viewModelScope.launch {
            dao.deleteMeal(id, _userId.value)
        }
    }
}
