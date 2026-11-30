package com.carlos.homefittraker.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

object ReminderManager {
    fun scheduleReminder(context: Context, date: LocalDate, time: LocalTime, challengeTitle: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("EXTRA_TITLE", challengeTitle)
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            challengeTitle.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val localDateTime = date.atTime(time)
        val triggerAtMillis = localDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        
        // No scheduling in the past
        if (triggerAtMillis <= System.currentTimeMillis()) return
        
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            // Ignore if permission SCHEDULE_EXACT_ALARM is not granted on Android 12+
            // Fallback to inexact alarm
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }
}