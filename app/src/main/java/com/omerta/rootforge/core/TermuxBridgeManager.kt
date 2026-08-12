package com.omerta.rootforge.core

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import java.util.UUID
import kotlin.coroutines.resume

class TermuxBridgeManager(private val context: Context) {
    companion object {
        const val TERMUX_PACKAGE = "com.termux"
        const val RUN_PERMISSION = "com.termux.permission.RUN_COMMAND"
        private const val ACTION_RUN = "com.termux.RUN_COMMAND"
        private const val SERVICE = "com.termux.app.RunCommandService"
        private const val EXTRA_PATH = "com.termux.RUN_COMMAND_PATH"
        private const val EXTRA_ARGS = "com.termux.RUN_COMMAND_ARGUMENTS"
        private const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
        private const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"
        private const val EXTRA_PENDING = "com.termux.RUN_COMMAND_PENDING_INTENT"
    }

    fun isInstalled(): Boolean = try {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(TERMUX_PACKAGE, 0)
        true
    } catch (_: Throwable) {
        false
    }

    fun permissionGranted(): Boolean =
        context.checkSelfPermission(RUN_PERMISSION) == PackageManager.PERMISSION_GRANTED

    suspend fun run(
        command: String,
        timeoutMs: Long = 180_000L,
    ): CommandResult = withTimeout(timeoutMs) {
        if (!isInstalled()) {
            return@withTimeout CommandResult(-1, stderr = "Termux is not installed")
        }

        suspendCancellableCoroutine { cont ->
            val action = "${context.packageName}.TERMUX_RESULT.${UUID.randomUUID()}"
            var registered = false
            lateinit var receiver: BroadcastReceiver

            fun cleanup() {
                if (registered) {
                    runCatching { context.unregisterReceiver(receiver) }
                    registered = false
                }
            }

            receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    @Suppress("DEPRECATION")
                    val result = intent?.getBundleExtra("result")
                    val stdout = result?.getString("stdout").orEmpty()
                    val stderr = result?.getString("stderr").orEmpty()
                    val exit = result?.getInt("exitCode", -1) ?: -1
                    cleanup()
                    if (cont.isActive) {
                        cont.resume(CommandResult(exit, stdout, stderr))
                    }
                }
            }

            try {
                val filter = IntentFilter(action)
                if (Build.VERSION.SDK_INT >= 33) {
                    context.registerReceiver(
                        receiver,
                        filter,
                        Context.RECEIVER_NOT_EXPORTED,
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.registerReceiver(receiver, filter)
                }
                registered = true

                val resultIntent = Intent(action).setPackage(context.packageName)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                val pending = PendingIntent.getBroadcast(
                    context,
                    action.hashCode(),
                    resultIntent,
                    flags,
                )

                // Termux RUN_COMMAND is asynchronous. Previously the Android coroutine
                // could time out while the child command kept running. Wrap the real
                // command with coreutils timeout so the Termux-side process tree is
                // terminated before the Android-side wait expires.
                val childSeconds = maxOf(1L, (timeoutMs - 5_000L) / 1_000L)
                val quotedCommand = shellQuote(command)
                val guardedCommand =
                    "exec timeout -k 5s ${childSeconds}s " +
                        "/data/data/com.termux/files/usr/bin/bash -lc $quotedCommand"

                val runIntent = Intent(ACTION_RUN).apply {
                    setClassName(TERMUX_PACKAGE, SERVICE)
                    putExtra(EXTRA_PATH, "/data/data/com.termux/files/usr/bin/bash")
                    putExtra(EXTRA_ARGS, arrayOf("-lc", guardedCommand))
                    putExtra(EXTRA_WORKDIR, "/data/data/com.termux/files/home")
                    putExtra(EXTRA_BACKGROUND, true)
                    putExtra(EXTRA_PENDING, pending)
                }

                context.startService(runIntent)
                cont.invokeOnCancellation { cleanup() }
            } catch (t: Throwable) {
                cleanup()
                if (cont.isActive) {
                    cont.resume(
                        CommandResult(
                            -1,
                            stderr = t.message ?: t.javaClass.simpleName,
                        )
                    )
                }
            }
        }
    }

    private fun shellQuote(value: String): String =
        "'" + value.replace("'", "'\"'\"'") + "'"
}
