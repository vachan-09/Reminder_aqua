package com.example.aquaguardservicereminder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.*
import java.util.concurrent.TimeUnit

/**
 * Handles the main reminder after the user-selected interval (X days),
 * and gentle reminders every 2 hours afterward until the user marks as done.
 */
class ReminderWorkerQuarterly(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val logbookName = inputData.getString("logbookName") ?: "Aquaguard Service"
        val notificationId = inputData.getInt("notificationId", (0..9999).random())

        showNotification(
            title = "Aquaguard Service Reminder",
            message = "🔔 $logbookName has a service scheduled.",
            notificationId = notificationId
        )

        // Schedule gentle reminders every 2 hours after the main one
        scheduleGentleReminders(applicationContext, logbookName, notificationId)

        return Result.success()
    }

    private fun showNotification(title: String, message: String, notificationId: Int) {
        val channelId = "reminder_channel"
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Service Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders for Aquaguard service cycles"
            }
            manager.createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(notificationId, notification)
    }

    // Schedule gentle reminders every 2 hours after main reminder
    private fun scheduleGentleReminders(context: Context, logbookName: String, baseNotificationId: Int) {
        val workManager = WorkManager.getInstance(context)

        val data = workDataOf(
            "logbookName" to logbookName,
            "notificationId" to (baseNotificationId + 1)
        )

        val gentleRequest = PeriodicWorkRequestBuilder<GentleReminderWorker>(2, TimeUnit.HOURS)
            .setInputData(data)
            .build()

        workManager.enqueueUniquePeriodicWork(
            "gentle_reminder_$logbookName",
            ExistingPeriodicWorkPolicy.UPDATE,
            gentleRequest
        )
    }

    companion object {
        /**
         * Schedule a reminder X days from now.
         */
        fun schedule(context: Context, logbookName: String, reminderIntervalDays: Int) {
            val workManager = WorkManager.getInstance(context)

            val delayMillis = reminderIntervalDays * 24L * 60L * 60L * 1000L

            val data = workDataOf(
                "logbookName" to logbookName,
                "notificationId" to (0..9999).random()
            )

            val request = OneTimeWorkRequestBuilder<ReminderWorkerQuarterly>()
                .setInputData(data)
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .build()

            workManager.enqueueUniqueWork(
                "main_reminder_$logbookName",
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        /**
         * Cancel all reminders for a given logbook.
         */
        fun cancel(context: Context, logbookName: String) {
            val workManager = WorkManager.getInstance(context)
            workManager.cancelUniqueWork("main_reminder_$logbookName")
            workManager.cancelUniqueWork("gentle_reminder_$logbookName")
        }
    }
}

/**
 * Worker that shows gentle reminders every 2 hours
 * until the user marks the service as done.
 */
class GentleReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val logbookName = inputData.getString("logbookName") ?: "Aquaguard Service"
        val notificationId = inputData.getInt("notificationId", (0..9999).random())

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "reminder_channel"

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle("Gentle Reminder 💧")
            .setContentText("Your service for $logbookName is still pending.")
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(notificationId, notification)
        return Result.success()
    }
}
