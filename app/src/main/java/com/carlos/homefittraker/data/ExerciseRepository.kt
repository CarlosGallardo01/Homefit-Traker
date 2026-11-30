package com.carlos.homefittraker.data

import org.json.JSONArray
import java.net.URL
import java.time.LocalDate



data class DatasetExercise(
    val id: String,
    val name: String,
    val bodyPart: String,
    val equipment: String,
    val target: String,
    val gifUrl: String,
    val instructions: List<String> = emptyList()
)

object ExerciseRepository {

    private val homeEquipment = setOf(
        "dumbbell",
        "barbell",
        "kettlebells",
        "bands",
        "e-z curl bar",
        "medicine ball"
    )

    fun fetchHomeEquipmentExercises(): List<DatasetExercise> {
        val endpoint = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/dist/exercises.json"
        try {
            val jsonText = URL(endpoint).readText()
            val jsonArray = JSONArray(jsonText)
            val result = mutableListOf<DatasetExercise>()

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val equipment = obj.optString("equipment", "").lowercase()

                if (equipment !in homeEquipment) continue

                val imagesArray = obj.optJSONArray("images")
                val firstImage = if (imagesArray != null && imagesArray.length() > 0) {
                    imagesArray.optString(0, "")
                } else ""

                if (firstImage.isBlank()) continue

                val primaryMuscles = obj.optJSONArray("primaryMuscles")
                val targetMuscle = if (primaryMuscles != null && primaryMuscles.length() > 0) {
                    primaryMuscles.optString(0, "general")
                } else "general"

                val instructionsArray = obj.optJSONArray("instructions")
                val instructionsList = mutableListOf<String>()
                if (instructionsArray != null) {
                    for (j in 0 until instructionsArray.length()) {
                        val step = instructionsArray.optString(j, "").trim()
                        if (step.isNotEmpty()) instructionsList.add(step)
                    }
                }

                result.add(
                    DatasetExercise(
                        id = obj.optString("id", i.toString()),
                        name = obj.optString("name", "Ejercicio $i"),
                        bodyPart = mapMuscleToBodyPart(targetMuscle),
                        equipment = translateEquipment(equipment),
                        target = targetMuscle,
                        gifUrl = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/$firstImage",
                        instructions = instructionsList
                    )
                )

                if (result.size >= 150) break
            }

            if (result.isNotEmpty()) return result
        } catch (_: Exception) {
        }

        return fallbackHomeEquipmentExercises()
    }

    private fun translateEquipment(equipment: String): String = when (equipment) {
        "dumbbell" -> "Mancuernas"
        "barbell" -> "Barra"
        "kettlebells" -> "Pesa rusa"
        "bands" -> "Bandas elásticas"
        "e-z curl bar" -> "Barra Z"
        "medicine ball" -> "Balón medicinal"
        else -> equipment.replaceFirstChar { it.uppercase() }
    }

    private fun mapMuscleToBodyPart(muscle: String): String {
        return when (muscle.lowercase()) {
            "abdominals" -> "Abdomen"
            "chest" -> "Pecho"
            "biceps", "triceps", "forearms" -> "Brazos"
            "shoulders", "traps", "neck" -> "Hombros"
            "lats", "middle back", "lower back" -> "Espalda"
            "quadriceps", "hamstrings", "glutes", "calves", "abductors", "adductors" -> "Piernas"
            else -> "General"
        }
    }

    private fun fallbackHomeEquipmentExercises(): List<DatasetExercise> = listOf(
        DatasetExercise(
            id = "0001",
            name = "Dumbbell Bench Press",
            bodyPart = "Pecho",
            equipment = "Mancuernas",
            target = "chest",
            gifUrl = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/Dumbbell_Bench_Press/0.jpg",
            instructions = listOf(
                "Recuéstate boca arriba en un banco o superficie firme sosteniendo una mancuerna en cada mano a la altura del pecho.",
                "Empuja las mancuernas hacia arriba exhalando hasta extender casi por completo los brazos.",
                "Baja las mancuernas de forma controlada hasta volver a la posición inicial."
            )
        ),
        DatasetExercise(
            id = "0002",
            name = "Barbell Curl",
            bodyPart = "Brazos",
            equipment = "Barra",
            target = "biceps",
            gifUrl = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/Barbell_Curl/0.jpg",
            instructions = listOf(
                "Ponte de pie con la espalda recta y sujeta la barra con agarre supino al ancho de los hombros.",
                "Manteniendo los codos pegados al torso, flexiona los brazos para llevar la barra hacia los hombros.",
                "Desciende la barra lentamente hasta extender los brazos sin balancear la espalda."
            )
        ),
        DatasetExercise(
            id = "0003",
            name = "Dumbbell Lunges",
            bodyPart = "Piernas",
            equipment = "Mancuernas",
            target = "glutes",
            gifUrl = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/Dumbbell_Lunges/0.jpg",
            instructions = listOf(
                "Ponte de pie sosteniendo una mancuerna en cada mano a los costados del cuerpo.",
                "Da un paso largo hacia adelante y flexiona ambas rodillas hasta formar ángulos de 90 grados.",
                "Impúlsate con el talón de la pierna delantera para volver a la posición inicial y alterna de pierna."
            )
        ),
        DatasetExercise(
            id = "0004",
            name = "Dumbbell Shoulder Press",
            bodyPart = "Hombros",
            equipment = "Mancuernas",
            target = "shoulders",
            gifUrl = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/Dumbbell_Shoulder_Press/0.jpg",
            instructions = listOf(
                "Siéntate o ponte de pie con el abdomen firme y sostén las mancuernas a la altura de los hombros con las palmas hacia adelante.",
                "Empuja las mancuernas verticalmente sobre tu cabeza hasta extender los brazos.",
                "Baja lentamente hasta la altura de los hombros manteniendo el control."
            )
        ),
        DatasetExercise(
            id = "0005",
            name = "One-Arm Dumbbell Row",
            bodyPart = "Espalda",
            equipment = "Mancuernas",
            target = "middle back",
            gifUrl = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/One-Arm_Dumbbell_Row/0.jpg",
            instructions = listOf(
                "Apoya una rodilla y la mano del mismo lado sobre un banco firme, manteniendo la espalda plana.",
                "Con la otra mano, sujeta la mancuerna y llévala hacia la cadera pegando el codo al cuerpo.",
                "Baja la mancuerna de manera controlada y repite antes de cambiar de brazo."
            )
        ),
        DatasetExercise(
            id = "0006",
            name = "Barbell Squat",
            bodyPart = "Piernas",
            equipment = "Barra",
            target = "quadriceps",
            gifUrl = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/Barbell_Squat/0.jpg",
            instructions = listOf(
                "Coloca la barra sobre la parte superior de la espalda y separa los pies al ancho de los hombros.",
                "Flexiona caderas y rodillas descendiendo con la espalda recta hasta que los muslos queden paralelos al suelo.",
                "Empuja con los pies contra el suelo para volver a la posición erguida."
            )
        )
    )
}