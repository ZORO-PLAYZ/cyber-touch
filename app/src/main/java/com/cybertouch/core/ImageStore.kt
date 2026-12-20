package com.cybertouch.core

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

/**
 * Copies a user-picked image/gif into app-private storage so the overlay keeps working
 * after the temporary picker URI permission expires.
 */
object ImageStore {

    private const val DIR = "avatars"

    fun importImage(context: Context, uri: Uri): String? {
        return runCatching {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri)?.lowercase()
            val displayName = queryDisplayName(context, uri)?.lowercase() ?: ""
            val ext = when {
                mime == "image/gif" || displayName.endsWith(".gif") -> "gif"
                mime == "image/png" || displayName.endsWith(".png") -> "png"
                mime == "image/webp" || displayName.endsWith(".webp") -> "webp"
                mime == "image/jpeg" || displayName.endsWith(".jpg") || displayName.endsWith(".jpeg") -> "jpg"
                else -> "img"
            }
            val dir = File(context.filesDir, DIR).apply { mkdirs() }
            val file = File(dir, "avatar_${System.currentTimeMillis()}.$ext")
            resolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            if (file.length() == 0L) {
                file.delete()
                return null
            }
            file.absolutePath
        }.getOrNull()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    fun delete(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    fun exists(path: String?): Boolean = !path.isNullOrBlank() && File(path).exists()

    fun isGif(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return path.endsWith(".gif", ignoreCase = true)
    }
}
