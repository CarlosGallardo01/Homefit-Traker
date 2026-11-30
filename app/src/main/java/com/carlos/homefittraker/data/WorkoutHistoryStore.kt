package com.carlos.homefittraker.data

import androidx.compose.runtime.mutableStateListOf
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ListenerRegistration
import java.time.LocalDate

enum class ExerciseMode { REPS, SECONDS }

data class ChallengeExerciseItem(
    val id: String,
    val name: String,
    val mode: ExerciseMode,
    val value: Int,
    val gifUrl: String = "",
    val target: String = "full body",
    val bodyPart: String = "full body",
    val instructions: List<String> = emptyList()
)

@IgnoreExtraProperties
data class CompletedWorkoutRecord(
    val id: String = "",
    val title: String = "",
    val dateStr: String = "", // Formato YYYY-MM-DD
    val time: String = "",
    val durationSeconds: Int = 0,
    val kcal: Int = 0,
    val gifUrl: String = "",
    val isChallenge: Boolean = false,
    val feeling: String? = null,
    val weightText: String? = null
) {
    @get:Exclude
    val date: LocalDate
        get() = if (dateStr.isNotEmpty()) {
            try { LocalDate.parse(dateStr) } catch (e: Exception) { LocalDate.now() }
        } else LocalDate.now()
}

object WorkoutHistoryStore {
    val history = mutableStateListOf<CompletedWorkoutRecord>()
    private var listenerRegistration: ListenerRegistration? = null

    fun listenToHistory(userId: String) {
        val db = FirebaseFirestore.getInstance()
        listenerRegistration?.remove()
        listenerRegistration = db.collection("users").document(userId)
            .collection("workoutHistory")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    return@addSnapshotListener
                }
                val records = snapshot.toObjects(CompletedWorkoutRecord::class.java)
                history.clear()
                // Ordenar del más reciente al más antiguo
                history.addAll(records.sortedByDescending { it.dateStr })
            }
    }

    fun saveRecord(record: CompletedWorkoutRecord) {
        val uid = AuthManager.getCurrentUser()?.uid ?: return
        val db = FirebaseFirestore.getInstance()
        db.collection("users").document(uid)
            .collection("workoutHistory")
            .document(record.id)
            .set(record)
            
        // Inserción optimista para que la UI se actualice sin esperar el Snapshot
        if (!history.any { it.id == record.id }) {
            history.add(0, record)
        }
    }

    fun getRecordsByDate(date: LocalDate): List<CompletedWorkoutRecord> {
        val targetDateStr = date.toString()
        return history.filter { it.dateStr == targetDateStr }
    }
    
    fun clear() {
        listenerRegistration?.remove()
        listenerRegistration = null
        history.clear()
    }
}