package com.gundil.planner.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gundil.planner.PlannerViewModel
import com.gundil.planner.core.model.GeoResult
import com.gundil.planner.core.model.MalaysiaPlaces
import kotlinx.coroutines.delay

/**
 * Search Malaysian places: built-in places work offline, OpenStreetMap search finds malls, parks, streets and more.
 * With [isSelected], the dialog stays open so the user can pick many places.
 */
@Composable
fun PlaceSearchDialog(
    vm: PlannerViewModel,
    title: String,
    onDismiss: () -> Unit,
    isSelected: ((GeoResult) -> Boolean)? = null,
    onPick: (GeoResult) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<GeoResult>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val presets = MalaysiaPlaces.filter(query).map { it.toGeoResult() }

    LaunchedEffect(query) {
        error = null
        if (query.trim().length < 3) {
            results = emptyList()
            return@LaunchedEffect
        }
        delay(600)
        loading = true
        vm.searchPlaces(query)
            .onSuccess { results = it; if (it.isEmpty()) error = "No map results in Malaysia" }
            .onFailure { error = "Search offline. Use the Malaysian places below." }
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    label = { Text("Place in Malaysia") },
                    placeholder = { Text("e.g. Pavilion KL, Taman Tugu, Penang Hill") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    if (results.isNotEmpty()) {
                        item { Header("OpenStreetMap results") }
                        items(results) { r -> ResultRow(r, isSelected?.invoke(r) == true) { onPick(r) } }
                    }
                    if (presets.isNotEmpty()) {
                        item { Header("Popular in Malaysia") }
                        items(presets) { r -> ResultRow(r, isSelected?.invoke(r) == true) { onPick(r) } }
                    }
                }
                Text("Map data © OpenStreetMap contributors", style = MaterialTheme.typography.labelSmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(if (isSelected != null) "Done" else "Cancel") } },
    )
}

@Composable
private fun Header(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp))
}

@Composable
private fun ResultRow(r: GeoResult, selected: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(r.name) },
        supportingContent = { if (r.detail.isNotBlank()) Text(r.detail) },
        leadingContent = {
            Icon(
                if (selected) Icons.Filled.CheckCircle else Icons.Outlined.Place, null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
