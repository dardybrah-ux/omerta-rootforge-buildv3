package com.omerta.rootforge.data.repository

import android.content.Context
import android.net.Uri
import com.omerta.rootforge.data.model.FirmwareFile
import com.omerta.rootforge.data.model.FirmwareMatch
import com.omerta.rootforge.data.network.ApiClientProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Replaces the original FirmwareRepository/FirmwareViewModel.uploadFirmware, which
 * flipped UI state with zero actual file I/O (0 delay() calls — it never even faked
 * progress). This performs a real streamed multipart upload to the backend, which
 * computes a real MD5 and persists the file to real disk storage.
 */
@Singleton
class FirmwareRepository @Inject constructor(
    private val apiClientProvider: ApiClientProvider,
    @ApplicationContext private val appContext: Context,
) {
    suspend fun listFirmware(): Result<List<FirmwareFile>> = runCatching { apiClientProvider.get().listFirmware() }

    suspend fun deleteFirmware(id: String): Result<Unit> = runCatching {
        apiClientProvider.get().deleteFirmware(id); Unit
    }

    suspend fun autoMatch(serial: String): Result<List<FirmwareMatch>> =
        runCatching { apiClientProvider.get().autoMatchFirmware(serial) }

    /** Copies the content:// Uri to a temp file, then streams a real multipart upload. */
    suspend fun uploadFirmware(
        uri: Uri,
        fileName: String,
        deviceModel: String?,
        androidVersion: String?,
        region: String?,
    ): Result<FirmwareFile> = withContext(Dispatchers.IO) {
        runCatching {
            val tempFile = File(appContext.cacheDir, fileName)
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Could not open $uri")

            val body = tempFile.asRequestBody("application/octet-stream".toMediaTypeOrNull())
            val part = MultipartBody.Part.createFormData("file", fileName, body)
            val modelPart = deviceModel?.toRequestBody("text/plain".toMediaTypeOrNull())
            val versionPart = androidVersion?.toRequestBody("text/plain".toMediaTypeOrNull())
            val regionPart = region?.toRequestBody("text/plain".toMediaTypeOrNull())

            val result = apiClientProvider.get().uploadFirmware(part, modelPart, versionPart, regionPart)
            tempFile.delete()
            result
        }
    }
}
