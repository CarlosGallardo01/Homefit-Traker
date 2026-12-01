package com.carlos.homefittraker.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.carlos.homefittraker.utils.ReminderManager
import java.util.Locale

object AppSettingsStore {
    private const val PREFS_NAME = "homefit_app_settings"

    // Training Settings
    var gender by mutableStateOf("Masculino")
    var musicEnabled by mutableStateOf(true)
    var workoutMode by mutableStateOf("Por repeticiones") // "Por repeticiones" or "Por tiempo"
    var restTimerSeconds by mutableIntStateOf(30) // 10, 15, 20, 30
    var prepTimerSeconds by mutableIntStateOf(10) // 10, 15, 20
    var guideVoiceVolume by mutableFloatStateOf(0.8f) // 0.0 to 1.0
    var generalSoundVolume by mutableFloatStateOf(1.0f) // 0.0 to 1.0

    // Voice / TTS Settings
    var ttsEngineType by mutableStateOf("NATURAL") // "NATURAL" or "DEVICE_TTS"
    var selectedTtsEngine by mutableStateOf("Motor predeterminado del sistema")
    var ttsLanguage by mutableStateOf("Sistema predeterminado")

    // Language Settings
    var appLanguage by mutableStateOf("default") // "default", "es", "en"

    // General Settings
    var dailyRemindersEnabled by mutableStateOf(false)
    var reminderDays by mutableStateOf(setOf(1, 2, 3, 4, 5, 6, 7)) // 1 = Lun, 7 = Dom
    var reminderHour by mutableIntStateOf(9)
    var reminderMinute by mutableIntStateOf(0)
    var weightUnit by mutableStateOf("kg") // "kg" or "lb"
    var keepScreenOn by mutableStateOf(true)

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs?.let { p ->
            gender = p.getString("gender", "Masculino") ?: "Masculino"
            musicEnabled = p.getBoolean("musicEnabled", true)
            workoutMode = p.getString("workoutMode", "Por repeticiones") ?: "Por repeticiones"
            restTimerSeconds = p.getInt("restTimerSeconds", 30)
            prepTimerSeconds = p.getInt("prepTimerSeconds", 10)
            guideVoiceVolume = p.getFloat("guideVoiceVolume", 0.8f)
            generalSoundVolume = p.getFloat("generalSoundVolume", 1.0f)

            ttsEngineType = p.getString("ttsEngineType", "NATURAL") ?: "NATURAL"
            selectedTtsEngine = p.getString("selectedTtsEngine", "Motor predeterminado del sistema") ?: "Motor predeterminado del sistema"
            ttsLanguage = p.getString("ttsLanguage", "Sistema predeterminado") ?: "Sistema predeterminado"

            appLanguage = p.getString("appLanguage", "default") ?: "default"

            dailyRemindersEnabled = p.getBoolean("dailyRemindersEnabled", false)
            val daysStrings = p.getStringSet("reminderDays", setOf("1", "2", "3", "4", "5", "6", "7"))
                ?: setOf("1", "2", "3", "4", "5", "6", "7")
            reminderDays = daysStrings.mapNotNull { it.toIntOrNull() }.toSet()
            reminderHour = p.getInt("reminderHour", 9)
            reminderMinute = p.getInt("reminderMinute", 0)
            weightUnit = p.getString("weightUnit", "kg") ?: "kg"
            keepScreenOn = p.getBoolean("keepScreenOn", true)
        }
        applyAppLocale(context, appLanguage)
    }

    fun saveGender(context: Context, newGender: String) {
        gender = newGender
        getPrefs(context).edit().putString("gender", newGender).apply()
    }

    fun saveMusicEnabled(context: Context, enabled: Boolean) {
        musicEnabled = enabled
        getPrefs(context).edit().putBoolean("musicEnabled", enabled).apply()
    }

    fun saveWorkoutMode(context: Context, mode: String) {
        workoutMode = mode
        getPrefs(context).edit().putString("workoutMode", mode).apply()
    }

    fun saveRestTimer(context: Context, seconds: Int) {
        restTimerSeconds = seconds
        getPrefs(context).edit().putInt("restTimerSeconds", seconds).apply()
    }

    fun savePrepTimer(context: Context, seconds: Int) {
        prepTimerSeconds = seconds
        getPrefs(context).edit().putInt("prepTimerSeconds", seconds).apply()
    }

    fun saveSoundVolumes(context: Context, guideVol: Float, generalVol: Float) {
        guideVoiceVolume = guideVol
        generalSoundVolume = generalVol
        getPrefs(context).edit()
            .putFloat("guideVoiceVolume", guideVol)
            .putFloat("generalSoundVolume", generalVol)
            .apply()
    }

    fun saveTtsEngineType(context: Context, type: String) {
        ttsEngineType = type
        getPrefs(context).edit().putString("ttsEngineType", type).apply()
    }

    fun saveSelectedTtsEngine(context: Context, engine: String) {
        selectedTtsEngine = engine
        getPrefs(context).edit().putString("selectedTtsEngine", engine).apply()
    }

    fun saveTtsLanguage(context: Context, lang: String) {
        ttsLanguage = lang
        getPrefs(context).edit().putString("ttsLanguage", lang).apply()
    }

    fun saveAppLanguage(context: Context, lang: String) {
        appLanguage = lang
        getPrefs(context).edit().putString("appLanguage", lang).apply()
        applyAppLocale(context, lang)
    }

    fun saveDailyRemindersEnabled(context: Context, enabled: Boolean) {
        dailyRemindersEnabled = enabled
        getPrefs(context).edit().putBoolean("dailyRemindersEnabled", enabled).apply()
        if (enabled) {
            ReminderManager.scheduleDailyReminders(context, reminderDays, reminderHour, reminderMinute)
        } else {
            ReminderManager.cancelDailyReminders(context)
        }
    }

    fun saveReminderDays(context: Context, days: Set<Int>) {
        reminderDays = days
        getPrefs(context).edit().putStringSet("reminderDays", days.map { it.toString() }.toSet()).apply()
        if (dailyRemindersEnabled) {
            ReminderManager.scheduleDailyReminders(context, days, reminderHour, reminderMinute)
        }
    }

    fun saveReminderTime(context: Context, hour: Int, minute: Int) {
        reminderHour = hour
        reminderMinute = minute
        getPrefs(context).edit()
            .putInt("reminderHour", hour)
            .putInt("reminderMinute", minute)
            .apply()
        if (dailyRemindersEnabled) {
            ReminderManager.scheduleDailyReminders(context, reminderDays, hour, minute)
        }
    }

    fun saveWeightUnit(context: Context, unit: String) {
        weightUnit = unit
        getPrefs(context).edit().putString("weightUnit", unit).apply()
    }

    fun saveKeepScreenOn(context: Context, enabled: Boolean) {
        keepScreenOn = enabled
        getPrefs(context).edit().putBoolean("keepScreenOn", enabled).apply()
    }

    fun applyAppLocale(context: Context, languageCode: String) {
        val locale = when (languageCode) {
            "en" -> Locale.ENGLISH
            "es" -> Locale("es")
            else -> Locale.getDefault()
        }
        Locale.setDefault(locale)
        val resources = context.resources
        val config = resources.configuration
        config.setLocale(locale)
        resources.updateConfiguration(config, resources.displayMetrics)
    }

    private fun getPrefs(context: Context): SharedPreferences {
        if (prefs == null) {
            prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        return prefs!!
    }
}
