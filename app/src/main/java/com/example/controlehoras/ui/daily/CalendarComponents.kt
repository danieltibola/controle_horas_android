package com.example.controlehoras.ui.daily

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.*

@Composable
fun MonthlyCalendar(
    selectedDate: LocalDate,
    datesWithRecords: Set<LocalDate>,
    viewModel: DailyViewModel,
    onDateSelected: (LocalDate) -> Unit
) {
    val yearMonth = remember(selectedDate) { YearMonth.from(selectedDate) }
    
    MonthView(
        yearMonth = yearMonth,
        selectedDate = selectedDate,
        datesWithRecords = datesWithRecords,
        onDateSelected = onDateSelected
    )
}

@Composable
private fun MonthView(
    yearMonth: YearMonth,
    selectedDate: LocalDate?,
    datesWithRecords: Set<LocalDate>,
    onDateSelected: (LocalDate) -> Unit
) {
    val daysInMonth = yearMonth.lengthOfMonth()
    val firstOfMonth = yearMonth.atDay(1)
    val dayOfWeekOfFirst = firstOfMonth.dayOfWeek.value % 7

    val days = (1..daysInMonth).map { yearMonth.atDay(it) }
    val emptyDaysBefore = (0 until dayOfWeekOfFirst).map { null }
    val allCells = emptyDaysBefore + days

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = yearMonth.month.getDisplayName(TextStyle.FULL, Locale("pt", "BR"))
                .replaceFirstChar { it.uppercase() } + " " + yearMonth.year,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY).forEach { day ->
                Text(
                    text = day.getDisplayName(TextStyle.SHORT, Locale("pt", "BR")),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.heightIn(max = 280.dp),
            userScrollEnabled = false
        ) {
            items(allCells) { date ->
                CalendarDay(
                    date = date,
                    isSelected = date != null && date == selectedDate,
                    hasRecords = date != null && datesWithRecords.contains(date),
                    onDateSelected = { it?.let(onDateSelected) }
                )
            }
        }
    }
}

@Composable
fun WeeklyCalendar(
    selectedDate: LocalDate,
    datesWithRecords: Set<LocalDate>,
    viewModel: DailyViewModel,
    onDateSelected: (LocalDate) -> Unit
) {
    val firstOfWeek = selectedDate.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    val days = (0..6).map { firstOfWeek.plusDays(it.toLong()) }

    WeekView(
        days = days,
        selectedDate = selectedDate,
        datesWithRecords = datesWithRecords,
        onDateSelected = onDateSelected
    )
}

@Composable
private fun WeekView(
    days: List<LocalDate>,
    selectedDate: LocalDate,
    datesWithRecords: Set<LocalDate>,
    onDateSelected: (LocalDate) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY).forEach { day ->
                Text(
                    text = day.getDisplayName(TextStyle.SHORT, Locale("pt", "BR")),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { date ->
                CalendarDay(
                    date = date,
                    isSelected = date == selectedDate,
                    hasRecords = datesWithRecords.contains(date),
                    onDateSelected = { it?.let(onDateSelected) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun CalendarDay(
    date: LocalDate?,
    isSelected: Boolean,
    hasRecords: Boolean,
    onDateSelected: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(CircleShape)
            .background(
                when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    else -> Color.Transparent
                }
            )
            .clickable { onDateSelected(date) },
        contentAlignment = Alignment.Center
    ) {
        if (date != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = date.dayOfMonth.toString(),
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
                if (hasRecords) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.onPrimary 
                                else MaterialTheme.colorScheme.primary
                            )
                    )
                }
            }
        }
    }
}
