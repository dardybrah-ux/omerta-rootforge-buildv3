package com.omerta.rootforge.core

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class EmbeddedCompanionExporter(private val context: Context) {
    private val items = listOf(
        "rootforge/companions/termux.apk" to "ROOTFORGE-Termux-GitHub.apk",
        "rootforge/companions/termux-api.apk" to "ROOTFORGE-Termux-API-GitHub.apk",
    )

    suspend fun exportAll() = withContext(Dispatchers.IO) {
        for ((asset, name) in items) {
            runCatching { exportOne(asset, name) }
        }
    }

    private fun exportOne(assetPath: String, displayName: String) {
        if (Build.VERSION.SDK_INT >= 29) {
            val resolver = context.contentResolver
            val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
            val projection = arrayOf(MediaStore.Downloads._ID)
            val selection =
                "${MediaStore.Downloads.DISPLAY_NAME}=? AND " +
                "${MediaStore.Downloads.RELATIVE_PATH}=?"
            val relative = "Download/ROOTFORGE/Companions/"
            resolver.query(
                collection,
                projection,
                selection,
                arrayOf(displayName, relative),
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) return
            }

            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                put(
                    MediaStore.Downloads.MIME_TYPE,
                    "application/vnd.android.package-archive",
                )
                put(MediaStore.Downloads.RELATIVE_PATH, relative)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(collection, values) ?: return
            try {
                resolver.openOutputStream(uri, "w")?.use { out ->
                    context.assets.open(assetPath).use { input ->
                        input.copyTo(out, 256 * 1024)
                    }
                } ?: return
                val done = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(uri, done, null, null)
            } catch (t: Throwable) {
                resolver.delete(uri, null, null)
                throw t
            }
        } else {
            @Suppress("DEPRECATION")
            val root = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS
            )
            val dir = File(root, "ROOTFORGE/Companions").apply { mkdirs() }
            val out = File(dir, displayName)
            if (out.isFile && out.length() > 0L) return
            context.assets.open(assetPath).use { input ->
                out.outputStream().use { stream ->
                    input.copyTo(stream, 256 * 1024)
                }
            }
        }
    }
}
