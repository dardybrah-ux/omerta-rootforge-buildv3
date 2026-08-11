package com.omerta.rootforge.data.repository

import com.omerta.rootforge.data.model.FlashJob
import com.omerta.rootforge.data.model.FlashJobRequest
import com.omerta.rootforge.data.model.FlashJobSummary
import com.omerta.rootforge.data.model.FlashSlot
import com.omerta.rootforge.data.model.FlashTool
import com.omerta.rootforge.data.network.ApiClientProvider
import com.omerta.rootforge.data.network.FlashConsoleClient
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Replaces the original FlashRepository, which was a static hardcoded tool list with
 * zero device I/O, and FlashViewModel.startFlash, which just played a scripted
 * delay()-based fake console. Every flash here is a real job on the real backend,
 * driving real fastboot/heimdall/adb/mtkclient/edl subprocess calls.
 */
@Singleton
class FlashRepository @Inject constructor(
    private val apiClientProvider: ApiClientProvider,
    private val consoleClient: FlashConsoleClient,
) {
    suspend fun listTools(): Result<List<FlashTool>> = runCatching { apiClientProvider.get().listFlashTools() }

    suspend fun listSlots(toolType: String): Result<List<FlashSlot>> =
        runCatching { apiClientProvider.get().getFlashSlots(toolType) }

    suspend fun startFlash(request: FlashJobRequest): Result<FlashJob> =
        runCatching { apiClientProvider.get().createFlashJob(request) }

    suspend fun getJob(jobId: String): Result<FlashJob> = runCatching { apiClientProvider.get().getFlashJob(jobId) }

    suspend fun listJobs(): Result<List<FlashJobSummary>> = runCatching { apiClientProvider.get().listFlashJobs() }

    /** Real-time console lines streamed straight from the running subprocess on the backend. */
    suspend fun consoleStream(jobId: String): Flow<String> {
        val baseUrl = apiClientProvider.currentBaseUrl()
        val token = apiClientProvider.currentToken()
        return consoleClient.streamJob(jobId, baseUrl, token)
    }
}
