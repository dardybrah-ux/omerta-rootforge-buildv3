package com.omerta.rootforge.core

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.UUID

data class VaultItem(
    val id: String,
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val sha256: String,
    val importedAt: Long,
) {
    val type: String get() = name.substringAfterLast('.', "file").lowercase()
}

class FirmwareVaultManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("firmware_vault", Context.MODE_PRIVATE)
    private val dir = File(context.filesDir, "firmware-vault").apply { mkdirs() }

    fun list(): List<VaultItem> {
        val raw = prefs.getString("items", "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.getJSONObject(i)
                    val item = VaultItem(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        path = o.getString("path"),
                        sizeBytes = o.getLong("sizeBytes"),
                        sha256 = o.getString("sha256"),
                        importedAt = o.getLong("importedAt"),
                    )
                    if (File(item.path).exists()) add(item)
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun importFile(uri: Uri): Result<VaultItem> = withContext(Dispatchers.IO) {
        runCatching {
            val name = queryName(uri) ?: "firmware-${System.currentTimeMillis()}.bin"
            val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val id = UUID.randomUUID().toString()
            val output = File(dir, "$id-$safeName")
            val digest = MessageDigest.getInstance("SHA-256")
            context.contentResolver.openInputStream(uri)?.use { input ->
                output.outputStream().use { out ->
                    val buf = ByteArray(1024 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        digest.update(buf, 0, n)
                        out.write(buf, 0, n)
                    }
                }
            } ?: error("Could not open selected file")
            val item = VaultItem(
                id = id,
                name = name,
                path = output.absolutePath,
                sizeBytes = output.length(),
                sha256 = digest.digest().joinToString("") { "%02x".format(it) },
                importedAt = System.currentTimeMillis(),
            )
            save(list() + item)
            item
        }
    }

    fun delete(item: VaultItem) {
        runCatching { File(item.path).delete() }
        save(list().filterNot { it.id == item.id })
    }

    private fun queryName(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }

    private fun save(items: List<VaultItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().apply {
                put("id", item.id)
                put("name", item.name)
                put("path", item.path)
                put("sizeBytes", item.sizeBytes)
                put("sha256", item.sha256)
                put("importedAt", item.importedAt)
            })
        }
        prefs.edit().putString("items", array.toString()).apply()
    }
}
