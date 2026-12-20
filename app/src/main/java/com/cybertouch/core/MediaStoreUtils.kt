package com.cybertouch.core

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Helpers for saving screenshots and recordings to the gallery (with legacy fallbacks). */
object MediaStoreUtils {

    private fun timestamp(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

    /**
     * Saves a PNG screenshot. Returns a user-facing location string, or null on failure.
     * On API <= 28 the caller must hold WRITE_EXTERNAL_STORAGE.
     */
    suspend fun saveScreenshot(context: Context, bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        val name = "CyberTouch_${timestamp()}.png"
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CyberTouch")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching null
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: return@runCatching null
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Pictures/CyberTouch/$name"
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "CyberTouch"
                ).apply { mkdirs() }
                val file = File(dir, name)
                file.outputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(file.absolutePath),
                    arrayOf("image/png"),
                    null
                )
                "Pictures/CyberTouch/$name"
            }
        }.getOrNull()
    }

    data class PendingVideo(
        val uri: Uri?,
        val file: File?,
        val descriptor: ParcelFileDescriptor?,
        val locationLabel: String
    )

    /** Creates the output destination for a screen recording and returns a writable descriptor. */
    fun prepareVideo(context: Context, name: String): PendingVideo? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, name)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/CyberTouch")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return null
                val pfd = resolver.openFileDescriptor(uri, "w") ?: run {
                    resolver.delete(uri, null, null)
                    return null
                }
                PendingVideo(uri, null, pfd, "Movies/CyberTouch/$name")
            } else {
                val base = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
                val dir = File(base, "CyberTouch").apply { mkdirs() }
                val file = File(dir, name)
                val pfd = ParcelFileDescriptor.open(
                    file,
                    ParcelFileDescriptor.MODE_WRITE_ONLY or
                        ParcelFileDescriptor.MODE_CREATE or
                        ParcelFileDescriptor.MODE_TRUNCATE
                )
                PendingVideo(null, file, pfd, file.absolutePath)
            }
        }.getOrNull()
    }

    fun finalizeVideo(context: Context, pending: PendingVideo) {
        runCatching { pending.descriptor?.close() }
        if (pending.uri != null) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                context.contentResolver.update(pending.uri, values, null, null)
            }
        } else if (pending.file != null) {
            runCatching {
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(pending.file.absolutePath),
                    arrayOf("video/mp4"),
                    null
                )
            }
        }
    }

    fun discardVideo(context: Context, pending: PendingVideo) {
        runCatching { pending.descriptor?.close() }
        if (pending.uri != null) {
            runCatching { context.contentResolver.delete(pending.uri, null, null) }
        } else {
            runCatching { pending.file?.delete() }
        }
    }
}
