package com.omerta.rootforge.core

import android.content.Context
import android.os.BatteryManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class LocalDeviceSnapshot(
    val manufacturer: String,
    val model: String,
    val device: String,
    val androidVersion: String,
    val apiLevel: Int,
    val fingerprint: String,
    val slotSuffix: String?,
    val verifiedBootState: String?,
    val flashLocked: String?,
    val bootloaderUnlocked: Boolean?,
    val batteryLevel: Int?,
    val rootManager: String?,
    val suPresent: Boolean,
)

class LocalDeviceManager(private val context: Context) {

    suspend fun snapshot(): LocalDeviceSnapshot = withContext(Dispatchers.IO) {
        val slot = shellBlocking("getprop ro.boot.slot_suffix").stdout.trim().ifBlank { null }
        val verified = shellBlocking("getprop ro.boot.verifiedbootstate").stdout.trim().ifBlank { null }
        val locked = shellBlocking("getprop ro.boot.flash.locked").stdout.trim().ifBlank { null }
        val unlocked = when {
            locked == "0" -> true
            locked == "1" -> false
            verified.equals("orange", true) || verified.equals("yellow", true) -> true
            verified.equals("green", true) -> false
            else -> null
        }
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val battery = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 }
        LocalDeviceSnapshot(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            device = Build.DEVICE.orEmpty(),
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            apiLevel = Build.VERSION.SDK_INT,
            fingerprint = Build.FINGERPRINT.orEmpty(),
            slotSuffix = slot,
            verifiedBootState = verified,
            flashLocked = locked,
            bootloaderUnlocked = unlocked,
            batteryLevel = battery,
            rootManager = detectRootManager(),
            suPresent = hasSuBinary(),
        )
    }

    suspend fun requestRoot(): CommandResult = withContext(Dispatchers.IO) {
        runBlockingCommand(listOf("su", "-c", "id"))
    }

    suspend fun rootCommand(command: String): CommandResult = withContext(Dispatchers.IO) {
        runBlockingCommand(listOf("su", "-c", command))
    }

    suspend fun shell(command: String): CommandResult = withContext(Dispatchers.IO) {
        shellBlocking(command)
    }

    private fun hasSuBinary(): Boolean {
        val known = listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su",
            "/debug_ramdisk/su", "/data/adb/ksu/bin/su"
        )
        if (known.any { File(it).exists() }) return true
        return shellBlocking("command -v su").successful
    }

    private fun detectRootManager(): String? = when {
        File("/data/adb/magisk").exists() || File("/sbin/.magisk").exists() -> "Magisk"
        File("/data/adb/ksu").exists() -> "KernelSU"
        File("/data/adb/ap").exists() || File("/data/adb/apatch").exists() -> "APatch"
        hasSuBinary() -> "su"
        else -> null
    }

    private fun shellBlocking(command: String): CommandResult =
        runBlockingCommand(listOf("sh", "-c", command))

    private fun runBlockingCommand(args: List<String>): CommandResult {
        return try {
            val process = ProcessBuilder(args).start()
            val stdout = process.inputStream.bufferedReader().use { it.readText() }
            val stderr = process.errorStream.bufferedReader().use { it.readText() }
            val code = process.waitFor()
            CommandResult(code, stdout, stderr)
        } catch (t: Throwable) {
            CommandResult(-1, stderr = t.message ?: t.javaClass.simpleName)
        }
    }
}
