package com.example.kalorie

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

@Composable
private fun rememberOnline(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(ConnectivityManager::class.java)!! }
    fun connected() = manager.getNetworkCapabilities(manager.activeNetwork)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

    var online by remember(manager) { mutableStateOf(connected()) }
    DisposableEffect(manager) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }

            override fun onLost(network: Network) {
                online = false
            }
        }
        manager.registerDefaultNetworkCallback(callback)
        online = connected()
        onDispose { manager.unregisterNetworkCallback(callback) }
    }
    return online
}

@Composable
fun ProductSearch(appViewModel: AppViewModel, onSelect: (FoodProduct) -> Unit) {
    val model: NutritionViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val userId by appViewModel.userId.collectAsState()
    val source = remember(userId) { appViewModel.savedProducts() }
    val saved by source.collectAsState(initial = null)
    val online = rememberOnline()
    val focus = LocalFocusManager.current
    var query by remember { mutableStateOf("") }

    DisposableEffect(model, query, online) {
        if (online && query.isNotBlank()) model.search(query)
        onDispose { model.clearSearch() }
    }

    val state = model.searchState
    val results = remember(saved, query, online, state.products) {
        productResults(saved.orEmpty(), query, online, state.products)
    }
    val savedCodes = remember(saved) { saved.orEmpty().map { it.code }.toSet() }

    OutlinedTextField(
        value = query,
        onValueChange = {
            if (query != it) model.clearSearch()
            query = it
        },
        label = { Text("Wyszukaj produkt") },
        placeholder = { Text("Np. ryż, mleko, jogurt") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() })
    )
    Text(
        if (!online) "Offline · tylko zapisane produkty"
        else if (query.isBlank()) "Ostatnio używane · wpisz nazwę, aby szukać także online"
        else "Zapisane i online",
        style = MaterialTheme.typography.bodyMedium
    )

    if (saved == null || (online && state.loading)) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
    if (results.isNotEmpty()) {
        key(query) {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                items(results, key = { it.code }) { item ->
                    TextButton(
                        onClick = {
                            focus.clearFocus()
                            onSelect(item)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(item.name)
                            val origin = if (item.code in savedCodes) "Zapisany" else "Online"
                            val unit = LocalMassUnit.current
                            val energy = item.nutritionPer100g.forGrams(unit.referenceGrams).calories
                            Text("%.1f kcal / %s · %s".format(energy, unit.referenceLabel, origin),
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    } else if (saved != null && (!online || !state.loading)) {
        Text(when {
            query.isBlank() -> "Po zapisaniu posiłku jego produkty pojawią się tutaj."
            !online || state.error != null -> "Brak pasujących zapisanych produktów."
            state.nextPage != null -> "Brak produktów z danymi odżywczymi na tej stronie."
            else -> "Nie znaleziono produktów."
        })
    }

    if (online && query.isNotBlank() && !state.loading) {
        if (state.error != null) {
            Text(state.error, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = { model.loadPage() }) { Text("Spróbuj ponownie") }
        } else if (state.nextPage != null && state.nextPage > 1) {
            OutlinedButton(onClick = { model.loadPage() }) { Text("Pokaż więcej") }
        }
    }
}
