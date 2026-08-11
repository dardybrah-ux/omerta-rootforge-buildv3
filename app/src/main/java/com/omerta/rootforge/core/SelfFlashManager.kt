package com.omerta.rootforge.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PreparedFlash(
    val item: VaultItem,
    val partition: String,
    val blockDevice: String,
    val partitionSize: Long,
)

class SelfFlashManager(private val context: Context) {
    companion object {
        val ALLOWED_PARTITIONS = listOf("boot", "init_boot", "vendor_boot", "recovery", "vbmeta", "dtbo")
    }

    private val local = LocalDeviceManager(context)

    suspend fun prepare(item: VaultItem, partition: String): Result<PreparedFlash> = withContext(Dispatchers.IO) {
        runCatching {
            require(partition in ALLOWED_PARTITIONS) { "Partition is not allowed for Self Flash" }
            require(item.name.lowercase().endsWith(".img")) { "Self Flash accepts raw .img files only" }
            val root = local.rootCommand("id")
            require(root.successful && root.combined.contains("uid=0")) { "Root access was not granted" }
            val resolve = local.rootCommand(
                "for p in /dev/block/by-name/$partition /dev/block/bootdevice/by-name/$partition /dev/block/platform/*/by-name/$partition; do " +
                    "if [ -e \"\$p\" ]; then readlink -f \"\$p\"; exit 0; fi; done; exit 1"
            )
            require(resolve.successful) { "Could not locate $partition block device: ${resolve.combined}" }
            val block = resolve.stdout.lineSequence().firstOrNull { it.startsWith("/") }?.trim()
                ?: error("Could not resolve block device")
            val sizeResult = local.rootCommand("blockdev --getsize64 ${shellQuote(block)}")
            require(sizeResult.successful) { "Could not read target partition size" }
            val partitionSize = sizeResult.stdout.trim().toLongOrNull() ?: error("Invalid partition size")
            require(item.sizeBytes in 1..partitionSize) {
                "Image is larger than the target partition (${item.sizeBytes} > $partitionSize)"
            }
            PreparedFlash(item, partition, block, partitionSize)
        }
    }

    suspend fun backup(prepared: PreparedFlash): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "partition-backups").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            val out = File(dir, "${prepared.partition}-$stamp.img")
            val uid = context.applicationInfo.uid
            val cmd = "dd if=${shellQuote(prepared.blockDevice)} of=${shellQuote(out.absolutePath)} bs=4194304 2>&1; " +
                "rc=\$?; sync; chown $uid:$uid ${shellQuote(out.absolutePath)} 2>/dev/null || true; exit \$rc"
            val result = local.rootCommand(cmd)
            require(result.successful) { result.combined.ifBlank { "Backup failed" } }
            out.absolutePath
        }
    }

    suspend fun flash(prepared: PreparedFlash): Result<CommandResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cmd = "dd if=${shellQuote(prepared.item.path)} of=${shellQuote(prepared.blockDevice)} bs=4194304 2>&1 && sync"
            val result = local.rootCommand(cmd)
            require(result.successful) { result.combined.ifBlank { "Flash failed" } }
            result
        }
    }

    private fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
}
