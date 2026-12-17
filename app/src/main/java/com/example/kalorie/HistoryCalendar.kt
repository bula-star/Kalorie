package com.example.kalorie

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val polish = Locale.forLanguageTag("pl-PL")
private val monthFormat = DateTimeFormatter.ofPattern("LLLL yyyy", polish)
private val dayFormat = DateTimeFormatter.ofPattern("d MMMM yyyy", polish)

internal fun mealsByDay(meals: List<MealEntity>, userId: String, zone: ZoneId) =
    meals.filter { it.userId == userId }.groupBy {
        Instant.ofEpochMilli(it.createdAt).atZone(zone).toLocalDate()
    }

internal fun calendarWeeks(month: YearMonth): List<List<LocalDate?>> {
    val offset = month.atDay(1).dayOfWeek.value - 1
    val length = month.lengthOfMonth()
    return List((offset + length + 6) / 7 * 7) { index ->
        val day = index - offset + 1
        if (day in 1..length) month.atDay(day) else null
    }.chunked(7)
}

@Composable
internal fun HistoryCalendar(
    selected: LocalDate,
    days: Map<LocalDate, List<MealEntity>>,
    onSelect: (LocalDate) -> Unit
) {
    val today = LocalDate.now()
    val month = YearMonth.from(selected)
    val colors = MaterialTheme.colorScheme
    val meals = days[selected].orEmpty()
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow)) {
        Column(Modifier.padding(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onSelect(selected.minusMonths(1)) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Poprzedni miesiąc")
                }
                Text(month.format(monthFormat).replaceFirstChar { it.titlecase(polish) },
                    Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { onSelect(selected.plusMonths(1)) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Następny miesiąc")
                }
            }
            Row {
                listOf("Pn", "Wt", "Śr", "Cz", "Pt", "So", "Nd").forEach {
                    Text(it, Modifier.weight(1f).padding(vertical = 6.dp), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                }
            }
            remember(month) { calendarWeeks(month) }.forEach { week ->
                Row {
                    week.forEach { date ->
                        val cell = Modifier.weight(1f).heightIn(min = 46.dp)
                        if (date == null) {
                            Spacer(cell)
                        } else {
                            val chosen = date == selected
                            val marked = date in days
                            val ink = if (chosen) colors.onPrimaryContainer else colors.onSurface
                            Column(
                                cell.padding(1.dp).clip(CircleShape)
                                    .background(if (chosen) colors.primaryContainer else colors.surfaceContainerLow)
                                    .then(if (date == today) Modifier.border(1.dp, colors.primary, CircleShape) else Modifier)
                                    .selectable(chosen, role = Role.Button, onClick = { onSelect(date) })
                                    .semantics {
                                        contentDescription = date.format(dayFormat) +
                                            (if (date == today) ", dzisiaj" else "") +
                                            (if (marked) ", zapisane posiłki" else "")
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(date.dayOfMonth.toString(), color = ink, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.size(5.dp).background(
                                    if (marked) ink else androidx.compose.ui.graphics.Color.Transparent, CircleShape))
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("•  Dni z posiłkami", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { onSelect(today) }) { Text("Dzisiaj") }
            }
        }
    }
    Text(selected.format(dayFormat), style = MaterialTheme.typography.titleLarge)
    if (meals.isEmpty()) {
        Text("Brak zapisanych posiłków w tym dniu.", color = colors.onSurfaceVariant)
    } else {
        Text("Posiłki: ${meals.size}  ·  %.0f kcal".format(meals.sumOf { it.calories }),
            style = MaterialTheme.typography.titleMedium)
        val unit = LocalMassUnit.current
        Text("Białko ${unit.format(meals.sumOf { it.protein })}  ·  " +
            "Tłuszcze ${unit.format(meals.sumOf { it.fat })}  ·  " +
            "Węglowodany ${unit.format(meals.sumOf { it.carbs })}",
            style = MaterialTheme.typography.bodyMedium)
    }
}
