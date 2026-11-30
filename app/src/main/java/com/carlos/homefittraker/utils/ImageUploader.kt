package com.carlos.homefittraker.utils

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.UUID

object ImageUploader {
    // Usando el bucket específico configurado en el google-services.json
    private val storage = FirebaseStorage.getInstance("gs://homefit-tracker-18cb8.firebasestorage.app")
    private val storageRef = storage.reference

    suspend fun uploadProfileImage(userId: String, imageUri: Uri): String {
        val imageRef = storageRef.child("profile_images/${userId}_${UUID.randomUUID()}.jpg")
        
        // Upload the file
        imageRef.putFile(imageUri).await()
        
        // Get the download URL
        return imageRef.downloadUrl.await().toString()
    }
}