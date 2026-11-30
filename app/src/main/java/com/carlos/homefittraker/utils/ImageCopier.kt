package com.carlos.homefittraker.utils

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID

object ImageCopier {
    fun copyImageToInternalStorage(context: Context, uri: Uri, userId: String): String? {
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            if (inputStream != null) {
                // Crear un archivo en el almacenamiento interno de la app (no requiere permisos)
                val imagesDir = File(context.filesDir, "profile_images")
                if (!imagesDir.exists()) {
                    imagesDir.mkdirs()
                }
                
                val fileName = "profile_${userId}_${UUID.randomUUID()}.jpg"
                val destFile = File(imagesDir, fileName)
                
                val outputStream = FileOutputStream(destFile)
                inputStream.copyTo(outputStream)
                
                inputStream.close()
                outputStream.close()
                
                // Retornar la ruta absoluta del nuevo archivo como un URI persistente
                Uri.fromFile(destFile).toString()
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}