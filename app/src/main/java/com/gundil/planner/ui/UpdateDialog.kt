package com.gundil.planner.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gundil.planner.BuildConfig
import com.gundil.planner.PlannerViewModel
import com.gundil.planner.UpdateState
import com.gundil.planner.update.ApkInstaller

/** Shows the self-update flow: new version → download → install. */
@Composable
fun UpdateDialog(vm: PlannerViewModel) {
    val state by vm.updateState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    when (val s = state) {
        is UpdateState.Available -> AlertDialog(
            onDismissRequest = { vm.dismissUpdate() },
            title = { Text("Update available") },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    Text("${BuildConfig.VERSION_NAME} → ${s.update.version}" + if (s.update.prerelease) " (pre-release)" else "")
                    if (s.update.notes.isNotBlank()) {
                        Text(s.update.notes, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { vm.downloadUpdate(s.update) }) { Text("Download") } },
            dismissButton = { TextButton(onClick = { vm.dismissUpdate() }) { Text("Later") } },
        )
        is UpdateState.Downloading -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Downloading ${s.update.version}") },
            text = { LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {},
        )
        is UpdateState.ReadyToInstall -> AlertDialog(
            onDismissRequest = { vm.dismissUpdate() },
            title = { Text("Ready to install") },
            text = {
                Text(
                    if (ApkInstaller.canInstall(context)) "Install version ${s.update.version} now."
                    else "Allow Gundil Planner to install updates, then tap Install again."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (ApkInstaller.canInstall(context)) ApkInstaller.install(context, s.file)
                    else ApkInstaller.openInstallPermission(context)
                }) { Text("Install") }
            },
            dismissButton = { TextButton(onClick = { vm.dismissUpdate() }) { Text("Later") } },
        )
        else -> Unit
    }
}
