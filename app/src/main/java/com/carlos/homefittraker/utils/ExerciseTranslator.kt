package com.carlos.homefittraker.utils

import android.util.Log
import androidx.annotation.DrawableRes
import com.carlos.homefittraker.R
import com.carlos.homefittraker.data.AppSettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

object ExerciseTranslator {

    private fun isEnglish(): Boolean {
        val lang = AppSettingsStore.appLanguage
        return lang == "en" || (lang == "default" && Locale.getDefault().language.lowercase().startsWith("en"))
    }

    private val muscleMap = mapOf(
        "shoulders" to "Hombros",
        "chest" to "Pecho",
        "back" to "Espalda",
        "abs" to "Abdominales",
        "abdominals" to "Abdominales",
        "core" to "Core",
        "biceps" to "Bíceps",
        "triceps" to "Tríceps",
        "forearms" to "Antebrazos",
        "legs" to "Piernas",
        "quadriceps" to "Cuádriceps",
        "hamstrings" to "Isquiotibiales",
        "calves" to "Pantorrillas",
        "glutes" to "Glúteos",
        "cardio" to "Cardio",
        "full body" to "Cuerpo completo"
    )

    private val equipmentMap = mapOf(
        "dumbbell" to "Mancuernas",
        "barbell" to "Barra",
        "kettlebell" to "Pesa rusa",
        "body weight" to "Peso corporal",
        "cable" to "Polea",
        "band" to "Banda elástica",
        "medicine ball" to "Balón medicinal",
        "stability ball" to "Pelota de estabilidad"
    )

    private val exactExercises = mapOf(
        "dumbbell incline shoulder raise" to "Elevación inclinada de hombros con mancuernas",
        "push up" to "Flexiones de pecho",
        "squat" to "Sentadillas",
        "plank" to "Plancha abdominal",
        "jumping jacks" to "Saltos de tijera",
        "lunges" to "Zancadas",
        "burpees" to "Burpees"
    )

    private val keywordReplacements = listOf(
        "dumbbell" to "con mancuernas",
        "barbell" to "con barra",
        "kettlebell" to "con pesa rusa",
        "cable" to "en polea",
        "incline" to "inclinado",
        "decline" to "declinado",
        "seated" to "sentado",
        "standing" to "de pie",
        "shoulder raise" to "elevación de hombros",
        "lateral raise" to "elevación lateral",
        "front raise" to "elevación frontal",
        "shoulder press" to "press de hombros",
        "bench press" to "press de banca",
        "chest press" to "press de pecho",
        "bicep curl" to "curl de bíceps",
        "hammer curl" to "curl martillo",
        "tricep extension" to "extensión de tríceps",
        "row" to "remo",
        "crunch" to "abdominales",
        "leg raise" to "elevación de piernas",
        "pull up" to "dominadas",
        "push up" to "flexiones",
        "squat" to "sentadilla"
    )

    fun translateMuscle(muscle: String): String {
        if (isEnglish()) {
            return muscle.trim().replaceFirstChar { it.uppercase() }
        }
        return muscleMap[muscle.trim().lowercase()] ?: muscle.replaceFirstChar { it.uppercase() }
    }

    fun translateEquipment(equipment: String): String {
        if (isEnglish()) {
            return equipment.trim().replaceFirstChar { it.uppercase() }
        }
        return equipmentMap[equipment.trim().lowercase()] ?: equipment.replaceFirstChar { it.uppercase() }
    }

    fun translateExerciseName(name: String): String {
        if (isEnglish()) {
            return name.trim().replaceFirstChar { it.uppercase() }
        }
        val clean = name.trim().lowercase()
        exactExercises[clean]?.let { return it }

        var translated = clean
        keywordReplacements.forEach { (en, es) ->
            translated = translated.replace(en, es)
        }
        return translated.replaceFirstChar { it.uppercase() }
    }

    suspend fun translateInstructionsToSpanish(steps: List<String>): List<String> =
        withContext(Dispatchers.IO) {
            if (steps.isEmpty()) return@withContext emptyList()
            if (isEnglish()) return@withContext steps
            steps.map { step ->
                translateSingleText(step)
            }
        }

    private fun translateSingleText(text: String): String {
        try {
            val encoded = URLEncoder.encode(text, "UTF-8")
            val url = URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=es&dt=t&q=$encoded")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val outerArray = JSONArray(response).getJSONArray(0)
                val translated = StringBuilder()
                for (i in 0 until outerArray.length()) {
                    translated.append(outerArray.getJSONArray(i).getString(0))
                }
                val result = translated.toString().trim()
                if (result.isNotEmpty()) return result
            } else {
                Log.e("ExerciseTranslator", "HTTP error: ${connection.responseCode}")
            }
        } catch (e: Exception) {
            Log.e("ExerciseTranslator", "Error traduciendo: ${e.message}", e)
        }
        return text
    }
}

@DrawableRes
fun getMuscleDrawable(muscle: String): Int {
    return when (muscle.trim().lowercase()) {
        "shoulders", "hombros" -> R.drawable.muscle_shoulders
        "abs", "abdominals", "core", "abdominales" -> R.drawable.muscle_abs
        "chest", "pecho" -> R.drawable.muscle_chest
        "back", "espalda" -> R.drawable.muscle_back
        "biceps", "triceps", "arms", "brazos", "forearms" -> R.drawable.muscle_arms
        "legs", "quadriceps", "hamstrings", "calves", "piernas" -> R.drawable.muscle_legs
        "glutes", "glúteos" -> R.drawable.muscle_glutes
        else -> R.drawable.muscle_fullbody
    }
}