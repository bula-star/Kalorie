package com.example.kalorie

import java.time.*
import org.junit.Assert.*
import org.junit.Test

class HistoryCalendarTest {
    @Test fun leapMonthAndMondayStart() {
        val weeks = calendarWeeks(YearMonth.of(2024, 2))
        assertEquals(3, weeks.first().indexOf(LocalDate.of(2024, 2, 1)))
        assertEquals(29, weeks.flatten().filterNotNull().size)
        assertEquals(4, calendarWeeks(YearMonth.of(2021, 2)).size)
    }

    @Test fun sixWeekMonth() {
        val weeks = calendarWeeks(YearMonth.of(2026, 3))
        assertEquals(6, weeks.size)
        assertTrue(weeks.all { it.size == 7 })
        assertEquals(31, weeks.last()[1]?.dayOfMonth)
        assertNull(weeks.last()[2])
    }

    @Test fun localMidnightAndDaylightSaving() {
        fun meal(id: String, time: String) = MealEntity(id, "local", id,
            Instant.parse(time).toEpochMilli(), 100.0, 0.0, 0.0, 0.0, 0.0, "[]")
        val before = meal("1", "2026-03-28T22:59:59Z")
        val start = meal("2", "2026-03-28T23:00:00Z")
        val end = meal("3", "2026-03-29T21:59:59Z")
        val next = meal("4", "2026-03-29T22:00:00Z")
        val days = mealsByDay(listOf(next, end, start, before, start.copy(userId = "other")),
            "local", ZoneId.of("Europe/Warsaw"))
        val date = LocalDate.of(2026, 3, 29)
        assertEquals(listOf(before), days[date.minusDays(1)])
        assertEquals(listOf(end, start), days[date])
        assertEquals(listOf(next), days[date.plusDays(1)])
        assertNull(days[date.plusDays(2)])
    }
}
