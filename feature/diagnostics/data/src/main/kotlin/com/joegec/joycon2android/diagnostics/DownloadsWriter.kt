package com.joegec.joycon2android.diagnostics

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import java.io.File

/** Below Android 10 this writes the public folder directly, which needs WRITE_EXTERNAL_STORAGE. */
internal class DownloadsWriter(private val context: Context) {

    val needsStoragePermission: Boolean get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

    fun write(fileName: String, mimeType: String, content: String): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            writeThroughMediaStore(fileName, mimeType, content)
        } else {
            writeToPublicFolder(fileName, mimeType, content)
        }
    }.getOrDefault(false)

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun writeThroughMediaStore(fileName: String, mimeType: String, content: String): Boolean {
        val resolver = context.contentResolver
        val pending = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, pending) ?: return false
        val written = runCatching {
            resolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) } != null
        }.getOrDefault(false)
        if (!written) {
            resolver.delete(uri, null, null)
            return false
        }
        resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
        return true
    }

    @Suppress("DEPRECATION")
    private fun writeToPublicFolder(fileName: String, mimeType: String, content: String): Boolean {
        val directory = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).apply { mkdirs() }
        val file = File(directory, fileName).apply { writeText(content) }
        // Without a scan, file managers and the Downloads app don't list it until the next reboot.
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mimeType), null)
        return true
    }
}
