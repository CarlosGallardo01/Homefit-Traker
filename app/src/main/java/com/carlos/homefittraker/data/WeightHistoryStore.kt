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
                
                // Agrupar por fecha y deduplicar manteniendo solo el más reciente por fecha
                val deduplicated = records
                    .groupBy { it.dateStr }
                    .map { (_, group) -> group.maxByOrNull { it.timestamp }!! }
                    .sortedWith(compareBy({ it.dateStr }, { it.timestamp }))

                history.clear()
                history.addAll(deduplicated)
            }
    }

    fun saveRecord(record: WeightRecord) {
        val uid = AuthManager.getCurrentUser()?.uid ?: return
        val db = FirebaseFirestore.getInstance()
        val userWeightCollection = db.collection("users").document(uid).collection("weightHistory")

        // Buscar todos los registros existentes para esta fecha
        val existingRecordsForDate = history.filter { it.dateStr == record.dateStr }
        
        // Usar el ID existente si ya había uno, o la fecha dateStr como ID del documento
        val mainDocId = existingRecordsForDate.firstOrNull()?.id?.ifEmpty { null } ?: record.dateStr.ifEmpty { record.id }
        val finalRecord = record.copy(id = mainDocId, timestamp = System.currentTimeMillis())

        // Guardar/sobrescribir el documento principal en Firestore
        userWeightCollection.document(mainDocId).set(finalRecord)

        // Eliminar duplicados antiguos de la misma fecha en Firestore si existían con otros IDs
        existingRecordsForDate.drop(1).forEach { extraRecord ->
            if (extraRecord.id.isNotEmpty() && extraRecord.id != mainDocId) {
                userWeightCollection.document(extraRecord.id).delete()
            }
        }

        // Actualizar en memoria: remover registros previos de esta fecha e insertar el nuevo
        history.removeAll { it.dateStr == finalRecord.dateStr }
        history.add(finalRecord)
        
        val sorted = history.sortedWith(compareBy({ it.dateStr }, { it.timestamp }))
        history.clear()
        history.addAll(sorted)
    }

    fun getLatestRecord(): WeightRecord? {
        return history.lastOrNull()
    }

    fun clear() {
        listenerRegistration?.remove()
        listenerRegistration = null
        history.clear()
    }
}
