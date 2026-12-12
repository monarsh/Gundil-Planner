package com.gundil.planner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gundil.planner.BuildConfig
import com.gundil.planner.PlannerViewModel
import com.gundil.planner.core.data.TemperatureUnit

@Composable
fun SettingsScreen(vm: PlannerViewModel, modifier: Modifier = Modifier) {
    val unit by vm.unit.collectAsStateWithLifecycle()
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Settings", style = MaterialTheme.typography.titleLarge)
        Text("Temperature unit", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TemperatureUnit.entries.forEach { u ->
                FilterChip(selected = u == unit, onClick = { vm.setUnit(u) }, label = { Text(u.symbol) })
            }
        }
        Text("Android Auto and Android Automotive", style = MaterialTheme.typography.titleSmall)
        Text(
            "Connect to a car to see your next 7 days of events with weather. Tap an event to navigate.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text("Weather data: Open-Meteo.com (CC BY 4.0)", style = MaterialTheme.typography.bodySmall)
        Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall)
    }
}
