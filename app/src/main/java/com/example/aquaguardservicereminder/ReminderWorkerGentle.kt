package com.example.aquaguardservicereminder

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.*
import java.util.concurrent.TimeUnit

/**
 * 🔔 Gentle reminder worker
 * Sends subtle notifications every few hours until the user marks the task as done.
 */
class ReminderWorkerGentle(
    private val context: Context,
    private val params: WorkerParameters
) : Worker(context, params) {

    override fun doWork(): Result {
        val sessionName = params.inputData.getString("sessionName") ?: return Result.failure()
        showNotification("🐀 Gentle Reminder", "Don’t forget to give medicine for $sessionName.")
        return Result.success()
    }

    private fun showNotification(title: String, message: String) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(context, "reminder_channel")
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    companion object {
        /**
         * ✅ Schedule a repeating gentle reminder every 2 hours
         * (starts immediately when triggered by ReminderWorker10Day)
         */
        fun schedule(context: Context, sessionName: String) {
            val work = PeriodicWorkRequestBuilder<ReminderWorkerGentle>(2, TimeUnit.HOURS)
                .setInputData(workDataOf("sessionName" to sessionName))
                .addTag("ReminderWorkerGentle_$sessionName")
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "GentleReminders_$sessionName",
                ExistingPeriodicWorkPolicy.REPLACE,
                work
            )
        }

        /**
         * ✅ Cancel gentle reminders for a specific session
         * (called when user marks done or stops the session)
         */
        fun cancel(context: Context, sessionName: String) {
            WorkManager.getInstance(context)
                .cancelAllWorkByTag("ReminderWorkerGentle_$sessionName")
        }

        /**
         * 🧪 Test gentle reminders (every 15 seconds for debugging)
         */
        fun testSchedule(context: Context, sessionName: String) {
            val work = PeriodicWorkRequestBuilder<ReminderWorkerGentle>(15, TimeUnit.SECONDS)
                .setInputData(workDataOf("sessionName" to sessionName))
                .addTag("ReminderWorkerGentle_$sessionName")
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "TestGentleReminders_$sessionName",
                ExistingPeriodicWorkPolicy.REPLACE,
                work
            )
        }
    }
}