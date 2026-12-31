package com.example.automation

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.database.AutomationLogEntity
import com.example.database.LauncherDatabase

/**
 * WorkManager worker for reliable, battery-friendly deferrable LT Smart Automation reminders.
 * Honest note: Android Doze / OEM battery optimizations can defer exact wall-clock timing.
 */
class AutomationWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val ruleName = inputData.getString("rule_name") ?: "LT Automation"
        val message = inputData.getString("message") ?: "Scheduled automation executed."
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (nm != null) {
            val ch = "lt_automation_channel"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(NotificationChannel(ch, "LT Smart Automation", NotificationManager.IMPORTANCE_DEFAULT))
            }
            val notif = NotificationCompat.Builder(applicationContext, ch)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(ruleName)
                .setContentText(message)
                .setAutoCancel(true)
                .build()
            runCatching { nm.notify((System.currentTimeMillis() % 10000).toInt(), notif) }
        }
        runCatching {
            LauncherDatabase.getInstance(applicationContext).automationDao().insertLog(
                AutomationLogEntity(ruleName = ruleName, status = "SUCCESS", detail = "WorkManager ran: $message")
            )
        }
        return Result.success()
    }
}
