package com.gundil.planner.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gundil.planner.PlannerViewModel
import com.gundil.planner.core.model.PlannerEvent

enum class Destination(val label: String, val icon: ImageVector) {
    CALENDAR("Calendar", Icons.Filled.CalendarMonth),
    PLACES("Places", Icons.Filled.Place),
    SETTINGS("Settings", Icons.Filled.Settings),
}

/** Overlay screens shown above the main destinations. */
sealed interface Overlay {
    data class Detail(val eventId: Long) : Overlay
    data class Editor(val event: PlannerEvent?) : Overlay
}

@Composable
fun PlannerApp(windowSize: WindowSizeClass, vm: PlannerViewModel = viewModel()) {
    var destination by rememberSaveable { mutableStateOf(Destination.CALENDAR) }
    var overlay by remember { mutableStateOf<Overlay?>(null) }
    val wide = windowSize.widthSizeClass != WindowWidthSizeClass.Compact
    val monthEvents by vm.monthEvents.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.message.value = null
        }
    }
    UpdateDialog(vm)

    when (val o = overlay) {
        is Overlay.Editor -> {
            BackHandler { overlay = null }
            EventEditorScreen(vm, o.event, onClose = { overlay = null })
            return
        }
        is Overlay.Detail -> {
            val event = monthEvents.firstOrNull { it.id == o.eventId }
            if (event != null) {
                BackHandler { overlay = null }
                EventDetailScreen(
                    vm, event,
                    onBack = { overlay = null },
                    onEdit = { overlay = Overlay.Editor(event) },
                )
                return
            }
            overlay = null
        }
        null -> Unit
    }

    val content: @Composable (Modifier) -> Unit = { modifier ->
        when (destination) {
            Destination.CALENDAR -> CalendarScreen(
                vm, twoPane = wide, modifier = modifier,
                onOpenEvent = { overlay = Overlay.Detail(it.id) },
            )
            Destination.PLACES -> PlacesScreen(vm, modifier)
            Destination.SETTINGS -> SettingsScreen(vm, modifier)
        }
    }
    val fab: @Composable () -> Unit = {
        if (destination == Destination.CALENDAR) {
            if (wide) {
                ExtendedFloatingActionButton(
                    onClick = { overlay = Overlay.Editor(null) },
                    icon = { Icon(Icons.Filled.Add, null) },
                    text = { Text("New event") },
                )
            } else {
                FloatingActionButton(onClick = { overlay = Overlay.Editor(null) }) { Icon(Icons.Filled.Add, "New event") }
            }
        }
    }

    if (wide) {
        Row(Modifier.fillMaxSize()) {
            NavigationRail {
                Destination.entries.forEach { d ->
                    NavigationRailItem(
                        selected = d == destination, onClick = { destination = d },
                        icon = { Icon(d.icon, null) }, label = { Text(d.label) },
                    )
                }
            }
            Scaffold(floatingActionButton = fab, snackbarHost = { SnackbarHost(snackbar) }) { padding -> content(Modifier.padding(padding)) }
        }
    } else {
        Scaffold(
            floatingActionButton = fab,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                NavigationBar {
                    Destination.entries.forEach { d ->
                        NavigationBarItem(
                            selected = d == destination, onClick = { destination = d },
                            icon = { Icon(d.icon, null) }, label = { Text(d.label) },
                        )
                    }
                }
            },
        ) { padding -> content(Modifier.padding(padding)) }
    }
}
