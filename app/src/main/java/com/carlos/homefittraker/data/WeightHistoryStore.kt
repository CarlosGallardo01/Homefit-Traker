package com.carlos.homefittraker.data

import androidx.compose.runtime.mutableStateListOf
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ListenerRegistration
import java.time.LocalDate

@IgnoreExtraProperties
data class WeightRecord(
    val id: String = "",
    val dateStr: String = "", // YYYY-MM-DD
    val weight: Float = 0f,
    val unit: String = "kg",
    val timestamp: Long = System.currentTimeMillis()
) {
    @get:Exclude
    val date: LocalDate
        get() = if (dateStr.isNotEmpty()) {
            try { LocalDate.parse(dateStr) } catch (e: Exception) { LocalDate.now() }
        } else LocalDate.now()
}

object WeightHistoryStore {
    val history = mutableStateListOf<WeightRecord>()
    private var listenerRegistration: ListenerRegistration? = null

    fun listenToHistory(userId: String) {
        val db = FirebaseFirestore.getInstance()
        listenerRegistration?.remove()
        listenerRegistration = db.collection("users").document(userId)
            .collection("weightHistory")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    return@addSnapshotListener
                }
                val records = snapshot.toObjects(WeightRecord::class.java)
                val sorted = records.sortedWith(compareBy({ it.dateStr }, { it.timestamp }))
                history.clear()
                history.addAll(sorted)
            }
    }

    fun saveRecord(record: WeightRecord) {
        val uid = AuthManager.getCurrentUser()?.uid ?: return
        val db = FirebaseFirestore.getInstance()

        // Si ya existe un registro para esta misma fecha, actualizamos ese documento
        val existingRecordForDate = history.find { it.dateStr == record.dateStr }
        val finalRecord = if (existingRecordForDate != null && record.id != existingRecordForDate.id) {
            record.copy(id = existingRecordForDate.id, timestamp = System.currentTimeMillis())
        } else {
            record
        }

        db.collection("users").document(uid)
            .collection("weightHistory")
            .document(finalRecord.id)
            .set(finalRecord)

        val existingIndex = history.indexOfFirst { it.id == finalRecord.id }
        if (existingIndex >= 0) {
            history[existingIndex] = finalRecord
        } else {
            history.add(finalRecord)
        }
        val sorted = history.sortedWith(compareBy({ it.dateStr }, { it.timestamp }))
        history.clear()
        history.addAll(sorted)
    }

    fun clear() {
        listenerRegistration?.remove()
        listenerRegistration = null
        history.clear()
    }
}
