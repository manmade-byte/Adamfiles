package com.example.util

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

object ImageUtils {
    /**
     * Copies an image from a content Uri (or String Uri) into the app's internal private storage directory
     * so that the file persists permanently even across app restarts or permission expirations.
     * Returns the absolute file path of the saved file.
     */
    fun saveImageToInternalStorage(context: Context, uri: Uri): String? {
        return try {
            val contentResolver = context.contentResolver
            val inputStream: InputStream? = contentResolver.openInputStream(uri)
            if (inputStream == null) {
                Log.e("ImageUtils", "Failed to open input stream for Uri: $uri")
                return null
            }

            val imagesDir = File(context.filesDir, "inventory_images").apply {
                if (!exists()) mkdirs()
            }

            val fileName = "img_${System.currentTimeMillis()}_${(1000..9999).random()}.jpg"
            val destFile = File(imagesDir, fileName)

            FileOutputStream(destFile).use { outputStream ->
                inputStream.copyTo(outputStream)
            }
            inputStream.close()

            destFile.absolutePath
        } catch (e: Exception) {
            Log.e("ImageUtils", "Error saving image to internal storage: ${e.message}", e)
            null
        }
    }

    /**
     * Accepts a string which might be a content:// Uri, file path, file:// Uri, or drawable name.
     * If it's a content:// Uri, copies it to internal storage and returns the persistent local file path.
     * Otherwise returns the original input string.
     */
    fun getPersistentImagePath(context: Context, imagePathOrUri: String?): String {
        if (imagePathOrUri.isNullOrBlank()) return ""
        if (imagePathOrUri.startsWith("content://")) {
            try {
                val uri = Uri.parse(imagePathOrUri)
                val savedPath = saveImageToInternalStorage(context, uri)
                if (savedPath != null) return savedPath
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return imagePathOrUri
    }
}
