package com.omerta.rootforge.data.network

import com.omerta.rootforge.data.model.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

/** Mirrors the Python router modules under backend/app/routers — one Kotlin interface per FastAPI router. */.py exactly — one Kotlin interface per FastAPI router. */
interface RootforgeApi {

    // devices.py
    @GET("api/devices")
    suspend fun listDevices(): DeviceListResponse

    @POST("api/devices/{serial}/root-check")
    suspend fun rootCheck(@Path("serial") serial: String): RootCheckResult

    @POST("api/devices/{serial}/reboot/{target}")
    suspend fun reboot(@Path("serial") serial: String, @Path("target") target: String): Response<Unit>

    // flash.py
    @POST("api/flash/jobs")
    suspend fun createFlashJob(@Body request: FlashJobRequest): FlashJob

    @GET("api/flash/jobs/{jobId}")
    suspend fun getFlashJob(@Path("jobId") jobId: String): FlashJob

    @GET("api/flash/jobs")
    suspend fun listFlashJobs(): List<FlashJobSummary>

    @GET("api/flash/tools")
    suspend fun listFlashTools(): List<FlashTool>

    @GET("api/flash/slots/{toolType}")
    suspend fun getFlashSlots(@Path("toolType") toolType: String): List<FlashSlot>

    // firmware.py
    @Multipart
    @POST("api/firmware/upload")
    suspend fun uploadFirmware(
        @Part file: MultipartBody.Part,
        @Part("device_model") deviceModel: RequestBody?,
        @Part("android_version") androidVersion: RequestBody?,
        @Part("region") region: RequestBody?,
    ): FirmwareFile

    @GET("api/firmware")
    suspend fun listFirmware(): List<FirmwareFile>

    @DELETE("api/firmware/{fwId}")
    suspend fun deleteFirmware(@Path("fwId") fwId: String): Response<Unit>

    @POST("api/firmware/{serial}/auto-match")
    suspend fun autoMatchFirmware(@Path("serial") serial: String): List<FirmwareMatch>

    // content.py
    @GET("api/guides")
    suspend fun listGuides(@Query("category") category: String? = null): List<GuideItem>

    @GET("api/guides/{guideId}")
    suspend fun getGuide(@Path("guideId") guideId: String): GuideItem

    @GET("api/mods")
    suspend fun listMods(@Query("category") category: String? = null): List<ModItem>

    // main.py
    @GET("health")
    suspend fun health(): Response<Unit>
}
