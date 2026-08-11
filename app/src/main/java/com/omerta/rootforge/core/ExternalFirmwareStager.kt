package com.omerta.rootforge.core

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

data class StagedFirmware(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val sha256: String,
    val contentUri: Uri,
)

class ExternalFirmwareStager(private val context: Context) {
    suspend fun stage(source: Uri): Result<StagedFirmware> = withContext(Dispatchers.IO) {
        runCatching {
            require(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "Shared bridge staging requires Android 10 or newer."
            }

            val original = queryName(source) ?: "firmware-${System.currentTimeMillis()}.bin"
            val safeName = original.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val finalName = "${System.currentTimeMillis()}-$safeName"
            val relative = "${Environment.DIRECTORY_DOWNLOADS}/OMERTA-ROOTFORGE/staging"

            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, finalName)
                put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                put(MediaStore.Downloads.RELATIVE_PATH, relative)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val destination = resolver.insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                values,
            ) ?: error("Could not create shared staging file")

            try {
                val digest = MessageDigest.getInstance("SHA-256")
                var total = 0L

                resolver.openInputStream(source)?.use { input ->
                    resolver.openOutputStream(destination, "w")?.use { output ->
                        val buffer = ByteArray(1024 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count <= 0) break
                            digest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                            total += count
                        }
                        output.flush()
                    } ?: error("Could not open staging destination")
                } ?: error("Could not open selected firmware")

                resolver.update(
                    destination,
                    ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    },
                    null,
                    null,
                )

                val sharedRoot = Environment.getExternalStorageDirectory().absolutePath
                StagedFirmware(
                    name = finalName,
                    path = "$sharedRoot/Download/OMERTA-ROOTFORGE/staging/$finalName",
                    sizeBytes = total,
                    sha256 = digest.digest().joinToString("") { "%02x".format(it) },
                    contentUri = destination,
                )
            } catch (t: Throwable) {
                runCatching { resolver.delete(destination, null, null) }
                throw t
            }
        }
    }

    private fun queryName(uri: Uri): String? =
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
}
