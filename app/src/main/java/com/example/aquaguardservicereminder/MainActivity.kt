package com.example.aquaguardservicereminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.room.Room
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ✅ Request Notification Permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }

        // ✅ Create notification channel (needed for Android 8+)
        createNotificationChannel()

        // ✅ Initialize Room database
        val db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "aquaguard_service_db"
        )
            .fallbackToDestructiveMigration()
            .build()

        setContent {
            var currentSession by remember { mutableStateOf<Session?>(null) }
            val scope = rememberCoroutineScope()
            val sessionDao = db.sessionDao()
            val taskDao = db.taskDao()

            // 👇 State for reminder interval
            var reminderIntervalDays by remember { mutableStateOf(90) } // default 3 months (90 days)
            fun updateReminderInterval(newDays: Int) {
                reminderIntervalDays = newDays
            }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("💧 Aquaguard Service Reminder") },
                        actions = {
                            currentSession?.let { activeSession ->
                                TextButton(onClick = {
                                    scope.launch {
                                        val stoppedAlready = taskDao.getTasksForSession(activeSession.id)
                                            .any { it.type == "STOP" }

                                        if (stoppedAlready) {
                                            Toast.makeText(
                                                applicationContext,
                                                "This service cycle has already been stopped.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            return@launch
                                        }

                                        taskDao.insert(
                                            Task(
                                                sessionId = activeSession.id,
                                                timestampMillis = System.currentTimeMillis(),
                                                type = "STOP"
                                            )
                                        )

                                        ReminderWorkerQuarterly.cancel(applicationContext, activeSession.name)
                                        ReminderWorkerGentle.cancel(applicationContext, activeSession.name)

                                        currentSession = null
                                    }
                                }) {
                                    Text("Stop", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    )
                }
            ) { padding ->
                LogbookScreen(
                    sessionDao = sessionDao,
                    taskDao = taskDao,
                    padding = padding,
                    onStart = {
                        scope.launch {
                            val session = Session(
                                name = "Cycle ${System.currentTimeMillis()}",
                                startTime = System.currentTimeMillis()
                            )

                            val id = sessionDao.insert(session)
                            val created = session.copy(id = id)
                            taskDao.insert(
                                Task(
                                    sessionId = id,
                                    timestampMillis = System.currentTimeMillis(),
                                    type = "START"
                                )
                            )
                            currentSession = created

                            // ✅ Schedule reminder based on chosen interval
                            ReminderWorkerQuarterly.schedule(
                                applicationContext,
                                session.name,
                                reminderIntervalDays
                            )
                        }
                    },
                    onMarkDone = {
                        scope.launch {
                            currentSession?.let { session ->
                                val stoppedAlready = taskDao.getTasksForSession(session.id)
                                    .any { it.type == "STOP" }

                                if (stoppedAlready) {
                                    Toast.makeText(
                                        applicationContext,
                                        "This cycle is stopped and can’t be updated.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@launch
                                }

                                taskDao.insert(
                                    Task(
                                        sessionId = session.id,
                                        timestampMillis = System.currentTimeMillis(),
                                        type = "MARK_DONE"
                                    )
                                )

                                ReminderWorkerGentle.cancel(applicationContext, session.name)
                                ReminderWorkerQuarterly.schedule(
                                    applicationContext,
                                    session.name,
                                    reminderIntervalDays
                                )
                            }
                        }
                    },
                    onStop = { /* handled by top bar */ },
                    reminderIntervalDays = reminderIntervalDays,
                    onIntervalChange = { updateReminderInterval(it) }
                )
            }
        }
    }

    // ✅ Create notification channel
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "reminder_channel",
                "Service Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for Aquaguard service reminders"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    // ✅ Handle permission result gracefully
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Notification permission granted.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Notifications are disabled.", Toast.LENGTH_LONG).show()
            }
        }
    }
}
