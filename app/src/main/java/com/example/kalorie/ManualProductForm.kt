package com.example.kalorie

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.UUID

internal fun parseLabel(values: List<String>, unit: MassUnit = MassUnit.GRAM): Nutrition? {
    if (values.size != 5 || values.first().isBlank()) return null
    val numbers = values.mapIndexed { index, text ->
        val number = text.trim().ifEmpty { "0" }.replace(',', '.').toDoubleOrNull()
            ?: return null
        val max = if (index == 0) unit.referenceGrams * 10 else unit.reference.toDouble()
        if (number !in 0.0..max) return null
        if (index == 0) number * 100 / unit.referenceGrams else number * 100 / unit.reference
    }
    return Nutrition(numbers[0], numbers[1], numbers[2], numbers[3], numbers[4])
}

@Composable
fun ManualProductForm(onSelect: (FoodProduct) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
        Text(if (expanded) "Zamknij formularz" else "Wpisz produkt ręcznie (offline)")
    }
    if (!expanded) return

    val unit = LocalMassUnit.current
    val fields = listOf("Energia (kcal)", "Białko (${unit.symbol})", "Tłuszcze (${unit.symbol})", "Węglowodany (${unit.symbol})", "Błonnik (${unit.symbol})")
    val values = remember { mutableStateListOf("", "", "", "", "") }
    var name by remember { mutableStateOf("") }
    val nutrition = parseLabel(values, unit)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Wartości w ${unit.referenceLabel} produktu. Podaj nazwę i kalorie. Puste pola składników liczą się jako 0.")
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(),
            label = { Text("Nazwa produktu") }, singleLine = true)
        fields.forEachIndexed { index, label ->
            OutlinedTextField(values[index], { values[index] = it }, Modifier.fillMaxWidth(),
                label = { Text(label) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        if (nutrition == null && values.first().isNotBlank()) {
            Text("Podaj od 0 do ${"%.2f".format(unit.referenceGrams * 10)} kcal i od 0 do ${unit.referenceLabel} każdego składnika.",
                color = MaterialTheme.colorScheme.error)
        }
        Button(
            enabled = name.isNotBlank() && nutrition != null,
            onClick = {
                if (nutrition != null) {
                    onSelect(FoodProduct("local-${UUID.randomUUID()}", name.trim(), nutrition))
                    expanded = false
                }
            }
        ) { Text("Przejdź do ilości") }
    }
}
