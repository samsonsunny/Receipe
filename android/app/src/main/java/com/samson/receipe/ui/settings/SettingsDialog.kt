package com.samson.receipe.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.samson.receipe.ui.kitchen.SyncState

@Composable
fun SettingsDialog(
    initialBaseUrl: String,
    initialToken: String,
    syncState: SyncState,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var baseUrl by remember { mutableStateOf(initialBaseUrl) }
    var token by remember { mutableStateOf(initialToken) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sync settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Enter the Mac mini's LAN URL and the shared token.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Base URL") },
                    placeholder = { Text("http://192.168.1.2:8787") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = { Text("Token") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
                Text(syncLabel(syncState), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(baseUrl, token) },
                enabled = baseUrl.isNotBlank() && token.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

private fun syncLabel(state: SyncState): String = when (state) {
    SyncState.Idle -> "Not synced yet."
    SyncState.NotConfigured -> "Sync is off until you add a URL and token."
    SyncState.Syncing -> "Syncing…"
    SyncState.Synced -> "Last sync succeeded."
    SyncState.Failed -> "Last sync failed. Check the URL, token, and Wi-Fi."
}
