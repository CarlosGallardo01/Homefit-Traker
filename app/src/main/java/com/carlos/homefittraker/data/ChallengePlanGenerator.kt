package com.carlos.homefittraker.data

import com.carlos.homefittraker.utils.ExerciseTranslator

object ChallengePlanGenerator {

    fun getExercisesForDay(
        allExercises: List<DatasetExercise>,
        challengeTitle: String,
        dayNumber: Int,
        count: Int = 12 // Aumentado para generar rutinas más completas
    ): List<DatasetExercise> {
        if (allExercises.isEmpty()) return emptyList()

        val title = challengeTitle.lowercase()

        val keywords = when {
            title.contains("kegel") -> listOf(
                "abs", "abdominals", "core", "waist", "glute", "hip", "lower back", "pelvic"
            )
            title.contains("perder peso") -> listOf(
                "cardio", "legs", "quad", "glute", "full body", "chest", "shoulders"
            )
            title.contains("abdominal") -> listOf("abs", "abdominals", "core", "waist")
            title.contains("antebrazo") -> listOf("forearm", "wrist", "arm")
            title.contains("brazo") -> listOf("bicep", "tricep", "arm", "forearm")
            title.contains("pecho") -> listOf("chest", "pectoral")
            title.contains("pierna") -> listOf("leg", "quad", "hamstring", "glute", "calf", "calves")
            title.contains("espalda") -> listOf("back", "lat", "trap")
            else -> when (dayNumber % 4) {
                1 -> listOf("chest", "bicep", "tricep", "arm")
                2 -> listOf("leg", "quad", "glute", "hamstring", "calf")
                3 -> listOf("back", "shoulder", "abs", "core")
                else -> emptyList()
            }
        }

        val filtered = if (keywords.isEmpty()) {
            allExercises
        } else {
            allExercises.filter { ex ->
                keywords.any { kw ->
                    ex.bodyPart.contains(kw, ignoreCase = true) ||
                            ex.target.contains(kw, ignoreCase = true) ||
                            ex.name.contains(kw, ignoreCase = true)
                }
            }.ifEmpty { allExercises }
        }

        val challengeSeed = when {
            title.contains("kegel") -> 7
            title.contains("perder peso") -> 13
            else -> 0
        }

        val startOffset = ((dayNumber - 1) * 3 + challengeSeed) % filtered.size
        val rotated = filtered.drop(startOffset) + filtered.take(startOffset)
        return rotated.take(count)
    }

    fun toChallengeItems(
        exercises: List<DatasetExercise>,
        dayNumber: Int,
        challengeTitle: String = "",
        customDurations: Map<String, Int> = emptyMap()
    ): List<ChallengeExerciseItem> {
        val title = challengeTitle.lowercase()
        val extraReps = (dayNumber / 3) * 2
        val extraSeconds = (dayNumber / 4) * 5

        return exercises.map { ex ->
            val nameEs = ExerciseTranslator.translateExerciseName(ex.name)
            val customSec = customDurations[ex.id]

            if (customSec != null) {
                ChallengeExerciseItem(
                    id = "${dayNumber}_${ex.id}",
                    name = nameEs,
                    mode = ExerciseMode.SECONDS,
                    value = customSec,
                    gifUrl = ex.gifUrl,
                    target = ex.target,
                    bodyPart = ex.bodyPart,
                    instructions = ex.instructions
                )
            } else {
                val isTimeBased = title.contains("perder peso") ||
                        ex.name.contains("plank", ignoreCase = true) ||
                        ex.name.contains("stretch", ignoreCase = true) ||
                        ex.name.contains("cardio", ignoreCase = true) ||
                        ex.bodyPart.contains("cardio", ignoreCase = true)

                val baseReps = when {
                    title.contains("kegel") -> 16
                    title.contains("avanzado") -> 20
                    title.contains("intermedio") -> 16
                    else -> 12
                }

                val baseSeconds = when {
                    title.contains("perder peso") -> 45
                    title.contains("kegel") -> 30
                    title.contains("avanzado") -> 60
                    title.contains("intermedio") -> 45
                    else -> 30
                }

                ChallengeExerciseItem(
                    id = "${dayNumber}_${ex.id}",
                    name = nameEs,
                    mode = if (isTimeBased) ExerciseMode.SECONDS else ExerciseMode.REPS,
                    value = if (isTimeBased) baseSeconds + extraSeconds else baseReps + extraReps,
                    gifUrl = ex.gifUrl,
                    target = ex.target,
                    bodyPart = ex.bodyPart,
                    instructions = ex.instructions
                )
            }
        }
    }

    fun toSingleChallengeItem(
        exercise: DatasetExercise,
        durationSeconds: Int
    ): ChallengeExerciseItem {
        return ChallengeExerciseItem(
            id = "single_${exercise.id}",
            name = ExerciseTranslator.translateExerciseName(exercise.name),
            mode = ExerciseMode.SECONDS,
            value = durationSeconds,
            gifUrl = exercise.gifUrl,
            target = exercise.target,
            bodyPart = exercise.bodyPart,
            instructions = exercise.instructions
        )
    }
}