package com.example.kalorie

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class NutritionViewModel : ViewModel() {
    private val repository = NutritionRepository()
    private var searchJob: Job? = null
    private var query = ""
    var searchState by mutableStateOf(SearchState())
        private set

    fun clearSearch() {
        searchJob?.cancel()
        query = ""
        searchState = SearchState()
    }

    fun search(text: String) {
        clearSearch()
        query = text.trim()
        if (query.isNotEmpty()) loadPage(debounce = true)
    }

    fun loadPage(debounce: Boolean = false) {
        val current = searchState
        val page = current.nextPage ?: return
        val phrase = query
        if (phrase.isBlank() || current.loading) return
        searchState = current.copy(loading = true, error = null)
        searchJob = viewModelScope.launch {
            if (debounce) delay(800)
            try {
                val result = repository.searchProducts(phrase, page)
                ensureActive()
                searchState = current.append(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                val message = when (e) {
                    is UnknownHostException -> "Brak połączenia z internetem."
                    is SocketTimeoutException -> "Serwer nie odpowiada."
                    is ApiException -> when (e.statusCode) {
                        429 -> "Zbyt wiele zapytań. Poczekaj chwilę."
                        in 500..599 -> "Serwer jest chwilowo niedostępny."
                        else -> "Błąd serwera: ${e.statusCode}"
                    }
                    is IOException -> "Błąd połączenia sieciowego."
                    else -> "Nie udało się odczytać danych produktu."
                }
                searchState = current.copy(loading = false, error = message)
            }
        }
    }
}
