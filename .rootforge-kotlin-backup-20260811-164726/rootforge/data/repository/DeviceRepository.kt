package com.omerta.rootforge.data.repository

import com.omerta.rootforge.data.model.DeviceListResponse
import com.omerta.rootforge.data.model.RootCheckResult
import com.omerta.rootforge.data.network.ApiClientProvider
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Replaces the original DeviceRepository (which had no backend integration at all).
 * Every call here hits the real OMERTA ROOTFORGE BACKEND, which itself shells out to
 * real adb/fastboot/lsusb — no simulated devices, no fabricated status.
 */
@Singleton
class DeviceRepository @Inject constructor(private val apiClientProvider: ApiClientProvider) {

    suspend fun listDevices(): Result<DeviceListResponse> = runCatching {
        apiClientProvider.get().listDevices()
    }

    suspend fun rootCheck(serial: String): Result<RootCheckResult> = runCatching {
        apiClientProvider.get().rootCheck(serial)
    }

    suspend fun reboot(serial: String, target: String): Result<Unit> = runCatching {
        apiClientProvider.get().reboot(serial, target)
        Unit
    }

    suspend fun isBackendReachable(): Boolean = runCatching {
        apiClientProvider.get().health().isSuccessful
    }.getOrDefault(false)
}
