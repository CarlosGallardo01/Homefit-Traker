package com.carlos.homefittraker.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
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
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    /**
     * Programar recordatorios diarios para los días seleccionados (1 = Lunes, ..., 7 = Domingo) y hora/minuto.
     */
    fun scheduleDailyReminders(context: Context, daysOfWeek: Set<Int>, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        cancelDailyReminders(context)

        if (daysOfWeek.isEmpty()) return

        val now = LocalDateTime.now()
        val targetTime = LocalTime.of(hour, minute)

        for (dayInt in daysOfWeek) {
            val dayOfWeek = DayOfWeek.of(dayInt)
            var targetDate = LocalDate.now()
            
            while (targetDate.dayOfWeek != dayOfWeek) {
                targetDate = targetDate.plusDays(1)
            }

            var targetDateTime = targetDate.atTime(targetTime)
            if (targetDateTime.isBefore(now) || targetDateTime.isEqual(now)) {
                targetDateTime = targetDateTime.plusWeeks(1)
            }

            val triggerAtMillis = targetDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra("EXTRA_TITLE", "Recordatorio diario de entrenamiento")
                putExtra("EXTRA_IS_DAILY", true)
            }

            val requestCode = 1000 + dayInt
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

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
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }
    }

    /**
     * Cancelar todos los recordatorios diarios.
     */
    fun cancelDailyReminders(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        for (dayInt in 1..7) {
            val requestCode = 1000 + dayInt
            val intent = Intent(context, ReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }
}
