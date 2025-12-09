package com.example.aquaguardservicereminder

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun LogbookScreen(
    sessionDao: SessionDao,
    taskDao: TaskDao,
    padding: PaddingValues,
    onStart: () -> Unit,
    onMarkDone: () -> Unit,
    onStop: () -> Unit,
    reminderIntervalDays: Int,
    onIntervalChange: (Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    val sessions by remember { mutableStateOf(listOf<Session>()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Aquaguard Service Logbook", style = MaterialTheme.typography.headlineSmall)

        // 🔽 Dropdown for choosing reminder interval
        var expanded by remember { mutableStateOf(false) }

        Box {
            OutlinedButton(onClick = { expanded = true }) {
                Text("Reminder after: $reminderIntervalDays days")
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                (1..365).forEach { day ->
                    DropdownMenuItem(
                        text = { Text("$day days") },
                        onClick = {
                            onIntervalChange(day)
                            expanded = false
                        }
                    )
                }
            }
        }

        Button(
            onClick = { onStart() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Start Service Cycle")
        }

        Button(
            onClick = { onMarkDone() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Mark as Serviced")
        }

        Button(
            onClick = { onStop() },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) {
            Text("Stop Cycle")
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("Service records will appear here as you log entries.")
    }
}
