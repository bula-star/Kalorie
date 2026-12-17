package com.example.kalorie

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(prefs: KaloriePreferences) {
    val goals by prefs.goals.collectAsState()
    val dark by prefs.darkTheme.collectAsState()
    val unit = LocalMassUnit.current
    val ounces = unit == MassUnit.OUNCE
    var editing by remember { mutableStateOf<String?>(null) }
    var about by remember { mutableStateOf(false) }

    Text("Ustawienia", style = MaterialTheme.typography.headlineMedium)
    Text("Dostosuj aplikację do siebie", color = MaterialTheme.colorScheme.onSurfaceVariant)

    GoalSetting("Dzienny cel kalorii", "${goals.calories} kcal") { editing = "calories" }
    GoalSetting("Cel białka", "${unit.goalText(goals.protein)} ${unit.symbol}") { editing = "protein" }
    GoalSetting("Cel tłuszczów", "${unit.goalText(goals.fat)} ${unit.symbol}") { editing = "fat" }
    GoalSetting("Cel węglowodanów", "${unit.goalText(goals.carbs)} ${unit.symbol}") { editing = "carbs" }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Ciemny motyw")
                Text(if (dark) "Włączony" else "Wyłączony", fontSize = 13.sp)
            }
            Switch(checked = dark, onCheckedChange = prefs::setDarkTheme)
        }
    }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Jednostki masy")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(selected = !ounces, onClick = { prefs.setUseOunces(false) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Gramy (g)") }
                SegmentedButton(selected = ounces, onClick = { prefs.setUseOunces(true) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Uncje (oz)") }
            }
        }
    }

    GoalSetting("O aplikacji", "Kalorie — informacje") { about = true }
    Text("Język: polski. Powiadomienia nie są jeszcze dostępne.",
        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)

    if (editing != null) {
        val field = editing!!
        val current = when (field) {
            "calories" -> goals.calories.toDouble()
            "protein" -> goals.protein
            "fat" -> goals.fat
            else -> goals.carbs
        }
        val title = when (field) {
            "calories" -> "Dzienny cel kalorii"
            "protein" -> "Cel białka"
            "fat" -> "Cel tłuszczów"
            else -> "Cel węglowodanów"
        }
        val energy = field == "calories"
        var input by remember(field, unit) {
            mutableStateOf(if (energy) current.toInt().toString() else unit.goalText(current))
        }
        val number = if (energy) input.toIntOrNull()?.takeIf { it in 1..100000 }?.toDouble()
            else unit.parseGoal(input, current)
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(title) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(if (energy) "kcal" else unit.symbol) },
                    keyboardOptions = KeyboardOptions(keyboardType = if (energy) KeyboardType.Number else KeyboardType.Decimal),
                    singleLine = true,
                    isError = number == null
                )
            },
            confirmButton = {
                TextButton(
                    enabled = number != null,
                    onClick = {
                        number?.let { prefs.updateGoal(field, it) }
                        editing = null
                    }
                ) { Text("Zapisz") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Anuluj") } }
        )
    }

    if (about) {
        AlertDialog(
            onDismissRequest = { about = false },
            title = { Text("O aplikacji Kalorie") },
            text = { Text("Aplikacja do planowania posiłków i analizy wartości odżywczych. Dane posiłków są przechowywane lokalnie w Room.") },
            confirmButton = { TextButton(onClick = { about = false }) { Text("Zamknij") } }
        )
    }
}

@Composable
private fun GoalSetting(title: String, value: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title)
                Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Edytuj", color = MaterialTheme.colorScheme.primary)
        }
    }
}
