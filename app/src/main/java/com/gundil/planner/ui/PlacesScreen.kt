package com.gundil.planner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gundil.planner.PlannerViewModel
import com.gundil.planner.core.model.GeoResult
import com.gundil.planner.core.weather.RangeWeather

@Composable
fun PlacesScreen(vm: PlannerViewModel, modifier: Modifier = Modifier) {
    val places by vm.places.collectAsStateWithLifecycle()
    val weather by vm.placeWeather.collectAsStateWithLifecycle()
    var searching by remember { mutableStateOf(false) }
    var naming by remember { mutableStateOf<GeoResult?>(null) }
    val scope = rememberCoroutineScope()

    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Saved places", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Button(onClick = { searching = true }) {
                Icon(Icons.Filled.Add, null)
                Text(" Add place")
            }
        }
        MalaysiaMap(
            pins = places.map { MapPin(it.name, it.address, it.latitude, it.longitude) },
            hint = "Long-press the map to save a place",
            modifier = Modifier.fillMaxWidth().height(240.dp),
            onLongPress = { lat, lon -> scope.launch { naming = vm.describePoint(lat, lon) } },
        )
        Text(
            "The ★ default place shows daily weather on the calendar. Saved places are quick picks for events.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (places.isEmpty()) {
            Text("No places yet. Add Home, Work, or a city like Kuala Lumpur or Kota Kinabalu.")
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 300.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(places, key = { it.id }) { p ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.titleMedium)
                            if (p.address.isNotBlank()) Text(p.address, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Next 3 h: " + (weather[p.id] ?: RangeWeather.Loading).shortText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = { vm.setDefaultPlace(p) }) {
                            Icon(if (p.isDefault) Icons.Filled.Star else Icons.Filled.StarBorder, "Set default")
                        }
                        IconButton(onClick = { vm.deletePlace(p) }) { Icon(Icons.Filled.Delete, "Delete") }
                    }
                }
            }
        }
    }

    if (searching) {
        PlaceSearchDialog(vm, "Add place", onDismiss = { searching = false }) {
            searching = false
            naming = it
        }
    }
    naming?.let { result ->
        var name by remember(result) { mutableStateOf(result.name) }
        AlertDialog(
            onDismissRequest = { naming = null },
            title = { Text("Name this place") },
            text = {
                Column {
                    Text(result.detail, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Name, e.g. Home") })
                }
            },
            confirmButton = { TextButton(onClick = { vm.addPlace(result, name.trim()); naming = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { naming = null }) { Text("Cancel") } },
        )
    }
}
