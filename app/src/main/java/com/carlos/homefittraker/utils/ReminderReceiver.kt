package com.carlos.homefittraker.utils

import android.R
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.carlos.homefittraker.MainActivity
import com.carlos.homefittraker.data.AppSettingsStore

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("EXTRA_TITLE") ?: "Entrenamiento"
        val isDaily = intent.getBooleanExtra("EXTRA_IS_DAILY", false)
        
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "workout_reminder_channel"
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Recordatorios de entrenamiento",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones para recordarte tus entrenamientos programados."
            }
            notificationManager.createNotificationChannel(channel)
        }
        
        val mainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_popup_reminder)
            .setContentTitle("¡Es hora de entrenar!")
            .setContentText("Completa tu entrenamiento diario 🏋️ para mantener la racha 🔥")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
            
        notificationManager.notify(title.hashCode(), notification)

        if (isDaily) {
            AppSettingsStore.init(context)
            if (AppSettingsStore.dailyRemindersEnabled) {
                ReminderManager.scheduleDailyReminders(
                    context,
                    AppSettingsStore.reminderDays,
                    AppSettingsStore.reminderHour,
                    AppSettingsStore.reminderMinute
                )
            }
        }
    }
}
