package com.gundil.planner.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gundil.planner.BuildConfig
import com.gundil.planner.PlannerViewModel
import com.gundil.planner.R
import com.gundil.planner.UpdateState
import com.gundil.planner.core.data.TemperatureUnit
import java.time.LocalDate

@Composable
fun SettingsScreen(vm: PlannerViewModel, modifier: Modifier = Modifier) {
    val unit by vm.unit.collectAsStateWithLifecycle()
    val autoCheck by vm.autoUpdateCheck.collectAsStateWithLifecycle()
    val prerelease by vm.includePrereleases.collectAsStateWithLifecycle()
    val update by vm.updateState.collectAsStateWithLifecycle()
    var includeEvents by remember { mutableStateOf(true) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { vm.exportTo(it, includeEvents) }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.importFrom(it) }
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).widthIn(max = 720.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            androidx.compose.foundation.Image(painterResource(R.drawable.logo_mark), null, Modifier.size(48.dp))
            Column {
                Text("Gundil Planner", style = MaterialTheme.typography.titleLarge)
                Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall)
            }
        }

        Section("Weather")
        Text("Temperature unit", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TemperatureUnit.entries.forEach { u ->
                FilterChip(selected = u == unit, onClick = { vm.setUnit(u) }, label = { Text(u.symbol) })
            }
        }

        Section("App update")
        SwitchRow("Check for updates when the app opens", autoCheck) { vm.setAutoUpdateCheck(it) }
        SwitchRow("Include pre-release versions", prerelease) { vm.setIncludePrereleases(it) }
        when (val u = update) {
            UpdateState.Checking -> Text("Checking…")
            UpdateState.UpToDate -> Text("You have the latest version.")
            is UpdateState.Failed -> Text(u.message, color = MaterialTheme.colorScheme.error)
            is UpdateState.Available -> Text("Version ${u.update.version} is available.")
            is UpdateState.Downloading -> Text("Downloading ${u.update.version}: ${(u.progress * 100).toInt()}%")
            is UpdateState.ReadyToInstall -> Text("Version ${u.update.version} is ready to install.")
            UpdateState.Idle -> Unit
        }
        OutlinedButton(onClick = { vm.checkForUpdate() }, enabled = update !is UpdateState.Downloading) {
            Text("Check for updates")
        }

        Section("Export and import")
        Text(
            "Export saves your settings and saved places to a JSON file. Import merges a file into this device.",
            style = MaterialTheme.typography.bodySmall,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = includeEvents, onCheckedChange = { includeEvents = it })
            Text("Include calendar events")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { exportLauncher.launch("gundil-planner-backup-${LocalDate.now()}.json") }) { Text("Export") }
            OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }) { Text("Import") }
        }

        Section("Android Auto and Android Automotive")
        Text(
            "Connect to a car to see your next 7 days of events with weather for every place. Tap an event to navigate.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "Android head unit: install this phone app on the head unit. " +
                "The automotive app is only for cars with Android Automotive OS.",
            style = MaterialTheme.typography.bodySmall,
        )

        Section("Data")
        Text("Weather: Open-Meteo.com (CC BY 4.0)", style = MaterialTheme.typography.bodySmall)
        Text("Maps and places: © OpenStreetMap contributors (ODbL)", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Section(title: String) {
    HorizontalDivider(Modifier.padding(top = 8.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
