package com.gundil.planner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gundil.planner.PlannerViewModel
import com.gundil.planner.core.TimeText
import com.gundil.planner.core.model.PlannerEvent
import com.gundil.planner.core.weather.EventWeather
import com.gundil.planner.core.weather.WeatherSummary
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CalendarScreen(
    vm: PlannerViewModel,
    twoPane: Boolean,
    modifier: Modifier = Modifier,
    onOpenEvent: (PlannerEvent) -> Unit,
) {
    val month by vm.visibleMonth.collectAsStateWithLifecycle()
    val selected by vm.selectedDate.collectAsStateWithLifecycle()
    val events by vm.monthEvents.collectAsStateWithLifecycle()
    val daily by vm.dailyWeather.collectAsStateWithLifecycle()
    val weather by vm.eventWeather.collectAsStateWithLifecycle()
    val dayEvents = vm.eventsOn(selected, events)

    if (twoPane) {
        Row(modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
                MonthHeader(month, vm)
                MonthGrid(month, selected, events, daily, vm)
            }
            Column(Modifier.weight(1f).padding(16.dp)) {
                DayAgenda(selected, dayEvents, weather, daily[selected], onOpenEvent)
            }
        }
    } else {
        Column(modifier.fillMaxSize().padding(horizontal = 12.dp)) {
            MonthHeader(month, vm)
            MonthGrid(month, selected, events, daily, vm)
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            DayAgenda(selected, dayEvents, weather, daily[selected], onOpenEvent)
        }
    }
}

@Composable
private fun MonthHeader(month: YearMonth, vm: PlannerViewModel) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { vm.showMonth(month.minusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month")
        }
        IconButton(onClick = { vm.selectDate(LocalDate.now()) }) { Icon(Icons.Filled.Today, "Today") }
        IconButton(onClick = { vm.showMonth(month.plusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month")
        }
        IconButton(onClick = { vm.refreshWeather() }) { Icon(Icons.Filled.Refresh, "Refresh weather") }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    selected: LocalDate,
    events: List<PlannerEvent>,
    daily: Map<LocalDate, WeatherSummary>,
    vm: PlannerViewModel,
) {
    val first = month.atDay(1)
    val lead = (first.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val start = first.minusDays(lead.toLong())
    val today = LocalDate.now()
    Row(Modifier.fillMaxWidth()) {
        DayOfWeek.entries.forEach {
            Text(
                it.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
    for (week in 0 until 6) {
        val weekStart = start.plusDays(week * 7L)
        if (week == 5 && weekStart.month != month.month) break
        Row(Modifier.fillMaxWidth()) {
            for (d in 0 until 7) {
                val date = weekStart.plusDays(d.toLong())
                DayCell(
                    date = date,
                    inMonth = date.month == month.month,
                    isToday = date == today,
                    isSelected = date == selected,
                    eventCount = vm.eventsOn(date, events).size,
                    weather = daily[date],
                    modifier = Modifier.weight(1f),
                    onClick = { vm.selectDate(date) },
                )
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    eventCount: Int,
    weather: WeatherSummary?,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .aspectRatio(0.85f)
            .padding(2.dp)
            .clip(MaterialTheme.shapes.small)
            .background(if (isSelected) colors.primaryContainer else colors.surface)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(26.dp).clip(CircleShape)
                .background(if (isToday) colors.primary else colors.surface.copy(alpha = 0f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "${date.dayOfMonth}",
                fontSize = 13.sp,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isToday -> colors.onPrimary
                    inMonth -> colors.onSurface
                    else -> colors.onSurface.copy(alpha = 0.35f)
                },
            )
        }
        if (weather != null) {
            Text("${weather.worstCondition.emoji}${weather.maxTemp.roundToInt()}°", fontSize = 10.sp, maxLines = 1)
        } else {
            Spacer(Modifier.height(14.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(minOf(eventCount, 3)) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(colors.primary))
            }
        }
    }
}

@Composable
private fun DayAgenda(
    date: LocalDate,
    events: List<PlannerEvent>,
    weather: Map<Long, EventWeather>,
    dayWeather: WeatherSummary?,
    onOpenEvent: (PlannerEvent) -> Unit,
) {
    Text(TimeText.relativeDay(date), style = MaterialTheme.typography.titleMedium)
    if (dayWeather != null) {
        Text(
            "Default place, daytime: ${dayWeather.shortText}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Spacer(Modifier.height(8.dp))
    if (events.isEmpty()) {
        Text("No events. Tap + to plan one.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(events, key = { it.id }) { e -> EventCard(e, weather[e.id] ?: EventWeather.loading(e.places)) { onOpenEvent(e) } }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
fun EventCard(event: PlannerEvent, weather: EventWeather, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.width(4.dp).height(48.dp).clip(MaterialTheme.shapes.small)
                    .background(EventColors[event.colorIndex % EventColors.size])
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(event.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    TimeText.range(event.startMillis, event.endMillis) + (event.placesText?.let { " · 📍$it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(if (event.hasPlaces) weather.shortText else "Add places to see weather", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            if (weather.advisories.isNotEmpty()) {
                Text("⚠️", fontSize = 18.sp)
            }
        }
    }
}
