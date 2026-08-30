package com.hendri.callblocker.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hendri.callblocker.ui.AppViewModelProvider
import com.hendri.callblocker.ui.CallScreeningRole

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onRequestRole: () -> Unit,
    roleHeld: Boolean,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Storage Access Framework launchers for export / import.
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportJson { json ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                }.onSuccess {
                    Toast.makeText(context, "Block list exported", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val json = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (json.isNullOrBlank()) {
                Toast.makeText(context, "Could not read file", Toast.LENGTH_LONG).show()
            } else {
                viewModel.importJson(json) { result ->
                    result
                        .onSuccess { Toast.makeText(context, "Imported $it rules", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(context, "Import failed: ${it.message}", Toast.LENGTH_LONG).show() }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoleCard(roleHeld = roleHeld, onRequestRole = onRequestRole)

        SectionCard("Blocking") {
            ToggleRow(
                title = "Enable blocking",
                subtitle = "Master switch for all rules",
                checked = settings.blockingEnabled,
                onCheckedChange = viewModel::setBlockingEnabled,
            )
            ToggleRow(
                title = "Block unknown numbers",
                subtitle = "Reject calls with no caller ID",
                checked = settings.blockUnknown,
                onCheckedChange = viewModel::setBlockUnknown,
            )
            ToggleRow(
                title = "Show notifications",
                subtitle = "Notify me when a call is blocked",
                checked = settings.showNotifications,
                onCheckedChange = viewModel::setShowNotifications,
            )
        }

        SectionCard("Shortcuts") {
            OutlinedButton(
                onClick = {
                    viewModel.blockLastNumber { number ->
                        val msg = if (number == null) "No recent call to block"
                        else "Blocked $number"
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Block last blocked number permanently") }
        }

        SectionCard("Backup") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = { exportLauncher.launch("callblocker-export.json") },
                    modifier = Modifier.weight(1f),
                ) { Text("Export") }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json")) },
                    modifier = Modifier.weight(1f),
                ) { Text("Import") }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "Offline only — no internet, no crowdsourced database. Your block list never leaves the device.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun RoleCard(roleHeld: Boolean, onRequestRole: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Call screening", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            val status = when {
                !CallScreeningRole.isSupported() -> "Active (Android 7–9 binds automatically)"
                roleHeld -> "Active — this app is your call screener"
                else -> "Not active — grant the role so calls can be blocked before they ring"
            }
            Text(status, style = MaterialTheme.typography.bodyMedium)
            if (CallScreeningRole.isSupported() && !roleHeld) {
                Spacer(Modifier.height(8.dp))
                Button(onClick = onRequestRole) { Text("Set as call screening app") }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
