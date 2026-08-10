package com.omerta.rootforge.data.model

// Mirrors backend/app/models.py — one Kotlin data class per Pydantic model, kept in sync
// field-for-field so the app and backend never silently drift apart.

enum class DeviceMode { adb, fastboot, edl, mtk_brom, mtk_preloader, unknown }

data class DeviceInfo(
    val serial: String,
    val mode: DeviceMode,
    val manufacturer: String? = null,
    val model: String? = null,
    val device_codename: String? = null,
    val android_version: String? = null,
    val api_level: Int? = null,
    val build_number: String? = null,
    val bootloader: String? = null,
    val bootloader_unlocked: Boolean? = null,
    val kernel_version: String? = null,
    val cpu_architecture: String? = null,
    val battery_level: Int? = null,
    val raw: String? = null,
)

data class DeviceListResponse(
    val devices: List<DeviceInfo>,
    val adb_available: Boolean,
    val fastboot_available: Boolean,
    val mtkclient_available: Boolean,
    val edl_available: Boolean,
    val heimdall_available: Boolean,
)

data class RootCheckResult(
    val serial: String,
    val is_rooted: Boolean,
    val root_method: String? = null,
    val magisk_version: String? = null,
    val magisk_modules: Int = 0,
    val selinux_status: String? = null,
    val dm_verity_disabled: Boolean? = null,
    val has_twrp: Boolean? = null,
    val has_xposed: Boolean? = null,
    val custom_rom_name: String? = null,
    val play_integrity_hint: String? = null,
    val raw_checks: Map<String, String> = emptyMap(),
)

enum class FlashToolType {
    odin, heimdall, fastboot, twrp, adb, sp_flash_tool, qfil, msm_download, mtkclient, edl
}

data class FlashJobRequest(
    val serial: String,
    val tool: FlashToolType,
    val slot: String,
    val firmware_id: String? = null,
    val file_path: String? = null,
    val extra_args: List<String> = emptyList(),
)

enum class JobStatus { queued, running, success, failed, cancelled }

data class FlashJob(
    val id: String,
    val request: FlashJobRequest,
    val status: JobStatus,
    val created_at: String,
    val updated_at: String,
    val exit_code: Int? = null,
    val log_tail: List<String> = emptyList(),
)

data class FlashJobSummary(
    val id: String,
    val status: String,
    val created_at: String,
    val updated_at: String,
    val exit_code: Int?,
)

data class FirmwareFile(
    val id: String,
    val file_name: String,
    val file_size: String,
    val md5_hash: String,
    val device_model: String? = null,
    val android_version: String? = null,
    val region: String? = null,
    val source_url: String? = null,
    val is_matched_to_device: Boolean = false,
    val stored_path: String,
)

data class FirmwareMatch(
    val firmware_id: String,
    val confidence: Float,
    val reason: String,
)

data class GuideStep(
    val order: Int,
    val instruction: String,
    val command: String? = null,
    val warning: String? = null,
)

data class GuideItem(
    val id: String,
    val title: String,
    val manufacturer: String,
    val category: String,
    val risk_level: String,
    val estimated_time: String,
    val description: String,
    val steps: List<GuideStep> = emptyList(),
)

data class ModItem(
    val id: String,
    val title: String,
    val category: String,
    val risk_level: String,
    val description: String,
    val requires_root: Boolean,
    val requires_bootloader_unlock: Boolean,
)

data class FlashTool(
    val id: String,
    val name: String,
    val description: String,
    val tool_type: FlashToolType,
    val icon: String,
    val supported_devices: String,
    val is_available: Boolean = false,
)

data class FlashSlot(
    val id: String,
    val label: String,
    val partition: String,
    val description: String,
    val required: Boolean = false,
)
