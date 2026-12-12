package com.gundil.planner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.InputChip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gundil.planner.PlannerViewModel
import com.gundil.planner.core.TimeText
import com.gundil.planner.core.model.PlannerEvent
import com.gundil.planner.core.model.EventPlace
import com.gundil.planner.core.weather.EventWeather
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private enum class PickerTarget { START_DATE, START_TIME, END_DATE, END_TIME }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EventEditorScreen(vm: PlannerViewModel, existing: PlannerEvent?, onClose: () -> Unit) {
    val selectedDate by vm.selectedDate.collectAsStateWithLifecycle()
    val places by vm.places.collectAsStateWithLifecycle()
    val zone = TimeText.zone()

    val initialStart = remember {
        existing?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it.startMillis), zone) }
            ?: selectedDate.atTime(LocalTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0))
    }
    val initialEnd = remember {
        existing?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it.endMillis), zone) } ?: initialStart.plusHours(1)
    }

    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var start by remember { mutableStateOf(initialStart) }
    var end by remember { mutableStateOf(initialEnd) }
    var colorIndex by remember { mutableStateOf(existing?.colorIndex ?: 0) }
    var selected by remember { mutableStateOf(existing?.places.orEmpty()) }
    var picker by remember { mutableStateOf<PickerTarget?>(null) }
    var searching by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf(EventWeather.NONE) }
    val scope = rememberCoroutineScope()

    fun toggle(place: EventPlace) {
        selected = if (selected.any { it.sameSpot(place.latitude, place.longitude) }) {
            selected.filterNot { it.sameSpot(place.latitude, place.longitude) }
        } else selected + place
    }

    val startMillis = start.atZone(zone).toInstant().toEpochMilli()
    val endMillis = end.atZone(zone).toInstant().toEpochMilli()
    val valid = title.isNotBlank() && endMillis > startMillis

    LaunchedEffect(selected, startMillis, endMillis) {
        if (selected.isEmpty()) {
            preview = EventWeather.NONE
            return@LaunchedEffect
        }
        if (endMillis <= startMillis) return@LaunchedEffect
        preview = EventWeather.loading(selected)
        delay(300)
        preview = vm.previewWeather(selected, startMillis, endMillis)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "New event" else "Edit event") },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close") } },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, "Delete") }
                    }
                    TextButton(enabled = valid, onClick = {
                        vm.saveEvent(
                            PlannerEvent(
                                id = existing?.id ?: 0,
                                title = title.trim(),
                                notes = notes.trim(),
                                startMillis = startMillis,
                                endMillis = endMillis,
                                places = selected,
                                colorIndex = colorIndex,
                            )
                        )
                        vm.selectDate(start.toLocalDate())
                        onClose()
                    }) { Text("Save") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(16.dp).widthIn(max = 720.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = title, onValueChange = { title = it }, label = { Text("Title") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            DateTimeRow("Starts", start, { picker = PickerTarget.START_DATE }, { picker = PickerTarget.START_TIME })
            DateTimeRow("Ends", end, { picker = PickerTarget.END_DATE }, { picker = PickerTarget.END_TIME })
            if (endMillis <= startMillis) {
                Text("End must be after start.", color = MaterialTheme.colorScheme.error)
            }

            Text("Places (${selected.size})", style = MaterialTheme.typography.titleSmall)
            if (selected.isEmpty()) {
                Text(
                    "Pick one or more places. Weather covers every place you pick.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                selected.forEachIndexed { i, p ->
                    InputChip(
                        selected = true,
                        onClick = { toggle(p) },
                        label = { Text("${i + 1}. ${p.name}") },
                        trailingIcon = { Icon(Icons.Filled.Close, "Remove ${p.name}", Modifier.size(18.dp)) },
                    )
                }
            }
            if (places.isNotEmpty()) {
                Text("Saved places", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    places.forEach { p ->
                        FilterChip(
                            selected = selected.any { it.sameSpot(p.latitude, p.longitude) },
                            onClick = { toggle(p.toEventPlace()) },
                            label = { Text(p.name) },
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = { searching = true },
                    label = { Text("Search Malaysia") },
                    leadingIcon = { Icon(Icons.Filled.Search, null, Modifier.size(18.dp)) },
                )
                if (selected.isNotEmpty()) AssistChip(onClick = { selected = emptyList() }, label = { Text("Clear all") })
            }
            MalaysiaMap(
                pins = selected.map { MapPin(it.name, it.detail, it.latitude, it.longitude) },
                showRoute = true,
                hint = "Long-press the map to add a place",
                modifier = Modifier.fillMaxWidth().height(240.dp),
                onLongPress = { lat, lon ->
                    scope.launch {
                        val r = vm.describePoint(lat, lon)
                        selected = selected + r.toEventPlace()
                    }
                },
            )

            EventWeatherPanels(preview)

            Text("Colour", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EventColors.forEachIndexed { i, c ->
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).background(c)
                            .border(if (i == colorIndex) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            .clickable { colorIndex = i }
                    )
                }
            }
            OutlinedTextField(
                value = notes, onValueChange = { notes = it }, label = { Text("Notes") },
                minLines = 3, modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    when (picker) {
        PickerTarget.START_DATE, PickerTarget.END_DATE -> {
            val isStart = picker == PickerTarget.START_DATE
            val current = if (isStart) start else end
            val state = rememberDatePickerState(
                initialSelectedDateMillis = current.toLocalDate().atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
            )
            DatePickerDialog(
                onDismissRequest = { picker = null },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { ms ->
                            val d = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                            if (isStart) {
                                val duration = java.time.Duration.between(start, end)
                                start = d.atTime(start.toLocalTime())
                                end = start.plus(duration)
                            } else {
                                end = d.atTime(end.toLocalTime())
                            }
                        }
                        picker = null
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { picker = null }) { Text("Cancel") } },
            ) { DatePicker(state) }
        }
        PickerTarget.START_TIME, PickerTarget.END_TIME -> {
            val isStart = picker == PickerTarget.START_TIME
            val current = if (isStart) start else end
            val state = rememberTimePickerState(current.hour, current.minute)
            AlertDialog(
                onDismissRequest = { picker = null },
                text = { TimePicker(state) },
                confirmButton = {
                    TextButton(onClick = {
                        if (isStart) {
                            val duration = java.time.Duration.between(start, end)
                            start = start.withHour(state.hour).withMinute(state.minute)
                            end = start.plus(duration)
                        } else {
                            end = end.withHour(state.hour).withMinute(state.minute)
                        }
                        picker = null
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { picker = null }) { Text("Cancel") } },
            )
        }
        null -> Unit
    }

    if (searching) {
        PlaceSearchDialog(
            vm, "Add places",
            onDismiss = { searching = false },
            isSelected = { r -> selected.any { it.sameSpot(r.latitude, r.longitude) } },
        ) { r -> toggle(r.toEventPlace()) }
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete event?") },
            text = { Text("\"${existing.title}\" will be removed.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteEvent(existing); confirmDelete = false; onClose() }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DateTimeRow(label: String, value: LocalDateTime, onDate: () -> Unit, onTime: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.widthIn(min = 56.dp), style = MaterialTheme.typography.titleSmall)
        OutlinedButton(onClick = onDate) { Text(TimeText.day(value.toLocalDate()) + " " + value.year) }
        OutlinedButton(onClick = onTime) { Text(value.format(DateTimeFormatter.ofPattern("HH:mm"))) }
    }
}
