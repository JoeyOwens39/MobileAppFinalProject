package com.example.weatherapp.ui.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
fun GpsPromptDialog(
    onEnableGps: () -> Unit,
    onDeclineGps: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { },
        title = { Text("Use your location?") },
        text = {
            Text(
                "Enable GPS so we can show weather for your current location. " +
                    "If you choose not to, you can search for a city instead.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onEnableGps) {
                Text("Enable GPS")
            }
        },
        dismissButton = {
            TextButton(onClick = onDeclineGps) {
                Text("Not now")
            }
        },
    )
}
