package com.example.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object PhotoFileHelper {
    fun createPrivatePhotoUri(context: Context, prefix: String): Uri {
        val dir = File(context.filesDir, "parking_photos").apply { mkdirs() }
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    /**
     * Copies a picked visual media URI into app-private storage so the landmark photo
     * remains reliably accessible offline even after app restarts and can be auto-deleted
     * when the rider taps "I Found My Bike".
     */
    fun copyPickedUriToPrivateFile(context: Context, sourceUri: Uri, prefix: String): String? {
        return runCatching {
            val dir = File(context.filesDir, "parking_photos").apply { mkdirs() }
            val destFile = File.createTempFile("img_${prefix}_", ".jpg", dir)
            try {
                checkNotNull(context.contentResolver.openInputStream(sourceUri)).use { input ->
                    FileOutputStream(destFile).use { output -> check(input.copyTo(output) > 0) }
                }
                Uri.fromFile(destFile).toString()
            } catch (failure: Exception) {
                destFile.delete()
                throw failure
            }
        }.getOrNull()
    }
}
