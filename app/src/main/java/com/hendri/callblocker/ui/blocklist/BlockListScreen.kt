package com.hendri.callblocker.ui.blocklist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hendri.callblocker.data.model.BlockType
import com.hendri.callblocker.data.model.BlockedNumber
import com.hendri.callblocker.ui.AppViewModelProvider

@Composable
fun BlockListScreen(
    modifier: Modifier = Modifier,
    viewModel: BlockListViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add rule")
            }
        },
    ) { inner ->
        if (rules.isEmpty()) {
            EmptyState(Modifier.padding(inner))
        } else {
            LazyColumn(
                modifier = Modifier.padding(inner).fillMaxSize().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp),
            ) {
                items(rules, key = { it.id }) { rule ->
                    RuleRow(
                        rule = rule,
                        onToggle = { viewModel.setEnabled(rule, it) },
                        onDelete = { viewModel.delete(rule) },
                    )
                }
            }
        }
    }

    if (showDialog) {
        AddRuleDialog(
            onDismiss = { showDialog = false },
            onConfirm = { number, type, label ->
                viewModel.addRule(number, type, label)
                showDialog = false
            },
        )
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Default.Block, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("No blocking rules yet.\nTap + to add your first one.")
    }
}

@Composable
private fun RuleRow(
    rule: BlockedNumber,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val title = when (rule.type) {
                    BlockType.UNKNOWN -> "Unknown / private numbers"
                    else -> rule.number
                }
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (rule.label.isNotBlank()) {
                    Text(rule.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(4.dp))
                AssistChip(onClick = {}, label = { Text(typeLabel(rule.type)) })
            }
            Switch(checked = rule.enabled, onCheckedChange = onToggle)
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete")
            }
        }
    }
}

private fun typeLabel(type: BlockType): String = when (type) {
    BlockType.EXACT -> "Exact"
    BlockType.PREFIX -> "Prefix"
    BlockType.UNKNOWN -> "Unknown"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddRuleDialog(
    onDismiss: () -> Unit,
    onConfirm: (number: String, type: BlockType, label: String) -> Unit,
) {
    var type by remember { mutableStateOf(BlockType.EXACT) }
    var number by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }

    val needsNumber = type != BlockType.UNKNOWN
    val canConfirm = !needsNumber || number.filter { it.isDigit() }.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add blocking rule") },
        text = {
            Column {
                BlockType.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = type == option, onClick = { type = option })
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = type == option, onClick = { type = option })
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(typeLabel(option))
                            Text(typeHint(option))
                        }
                    }
                }

                if (needsNumber) {
                    Spacer(Modifier.width(8.dp))
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it },
                        label = { Text(if (type == BlockType.PREFIX) "Prefix (e.g. 0812)" else "Phone number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canConfirm,
                onClick = { onConfirm(number, type, label) },
            ) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun typeHint(type: BlockType): String = when (type) {
    BlockType.EXACT -> "Block one specific number"
    BlockType.PREFIX -> "Block every number starting with these digits"
    BlockType.UNKNOWN -> "Block calls with no caller ID"
}
