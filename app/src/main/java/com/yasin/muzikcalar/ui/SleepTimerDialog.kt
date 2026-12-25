package com.yasin.muzikcalar.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

private val presetMinutes = listOf(15, 30, 45, 60, 90)

/** Müzik çaların kaç dakika sonra kapanacağını seçme. */
@Composable
fun SleepTimerDialog(
    isRunning: Boolean,
    onStart: (Int) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    var minutesText by remember { mutableStateOf("30") }
    val minutes = minutesText.toIntOrNull() ?: 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Zamanlayıcı") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Süre dolunca müzik çalar kapanır.")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (preset in presetMinutes) {
                        FilterChip(
                            selected = minutes == preset,
                            onClick = { minutesText = preset.toString() },
                            label = { Text("$preset dk") }
                        )
                    }
                }
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { text -> minutesText = text.filter { it.isDigit() }.take(3) },
                    label = { Text("Dakika") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onStart(minutes) }, enabled = minutes > 0) {
                Text("Başlat")
            }
        },
        dismissButton = {
            if (isRunning) {
                TextButton(onClick = onCancelTimer) {
                    Text("Zamanlayıcıyı kapat")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Vazgeç")
                }
            }
        }
    )
}
