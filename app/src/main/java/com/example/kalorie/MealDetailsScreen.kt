package com.example.kalorie

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MealDetailsScreen(meal: MealEntity, onBack: () -> Unit) {
    val unit = LocalMassUnit.current

    TextButton(onClick = onBack) { Text("← Wróć do historii") }
    Text(meal.name, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    Text(
        remember(meal.createdAt) {
            SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("pl-PL"))
                .format(Date(meal.createdAt))
        },
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Wartości odżywcze", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("%.0f kcal".format(meal.calories), fontSize = 34.sp,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            HorizontalDivider()
            NutritionRow("Białko", meal.protein)
            NutritionRow("Tłuszcze", meal.fat)
            NutritionRow("Węglowodany", meal.carbs)
            NutritionRow("Błonnik", meal.fiber)
        }
    }
    Text("Składniki posiłku", fontSize = 22.sp, fontWeight = FontWeight.Bold)
    val ingredients = remember(meal.ingredientsJson) {
        runCatching { JSONArray(meal.ingredientsJson) }.getOrNull()
    }
    if (ingredients == null) {
        Text("Nie udało się odczytać składników.", color = MaterialTheme.colorScheme.error)
    } else if (ingredients.length() == 0) {
        Text("Brak zapisanych składników.")
    } else {
        for (i in 0 until ingredients.length()) {
            val item = ingredients.optJSONObject(i) ?: continue
            val name = item.optString("name", "Produkt")
            val grams = item.optDouble("grams", 0.0)
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(name, modifier = Modifier.weight(1f))
                    Text(unit.format(grams))
                }
            }
        }
    }
}

@Composable
private fun NutritionRow(label: String, value: Double) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(LocalMassUnit.current.format(value), fontWeight = FontWeight.SemiBold)
    }
}
