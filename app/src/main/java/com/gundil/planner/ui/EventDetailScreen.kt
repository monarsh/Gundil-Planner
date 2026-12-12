package com.gundil.planner.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gundil.planner.PlannerViewModel
import com.gundil.planner.core.TimeText
import com.gundil.planner.core.model.PlannerEvent
import com.gundil.planner.core.weather.RangeWeather
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailScreen(vm: PlannerViewModel, event: PlannerEvent, onBack: () -> Unit, onEdit: () -> Unit) {
    val weatherMap by vm.eventWeather.collectAsStateWithLifecycle()
    val weather = weatherMap[event.id] ?: RangeWeather.Loading
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(event.title) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = { IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, "Edit") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(16.dp).widthIn(max = 720.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(TimeText.relativeDay(TimeText.date(event.startMillis)), style = MaterialTheme.typography.titleMedium)
            Text(TimeText.range(event.startMillis, event.endMillis), style = MaterialTheme.typography.bodyLarge)
            Text("📍 ${event.locationName ?: "No location set"}", style = MaterialTheme.typography.bodyLarge)
            if (event.notes.isNotBlank()) Text(event.notes, style = MaterialTheme.typography.bodyMedium)
            WeatherPanel(weather)
            val lat = event.latitude
            val lon = event.longitude
            if (lat != null && lon != null) {
                FilledTonalButton(onClick = {
                    val label = Uri.encode(event.locationName ?: event.title)
                    val uri = Uri.parse(String.format(Locale.US, "geo:%f,%f?q=%f,%f(%s)", lat, lon, lat, lon, label))
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                }) {
                    Icon(Icons.Filled.Directions, null)
                    Text("  Open in maps")
                }
            }
        }
    }
}
