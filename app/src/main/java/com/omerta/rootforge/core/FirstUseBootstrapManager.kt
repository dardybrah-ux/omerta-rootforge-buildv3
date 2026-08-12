package com.omerta.rootforge.core

import android.content.Context
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class FirstUseBootstrapManager(private val context: Context) {
    companion object {
        private const val PACK_ASSET =
            "rootforge/offline/rootforge-termux-aarch64.rfpack"
        private const val CHECKSUM_ASSET =
            "rootforge/offline/rootforge-termux-aarch64.rfpack.sha256"
        private const val SCRIPT_ASSET =
            "rootforge/rootforge_offline_firstuse.sh"
        private const val MARKER =
            "\$HOME/.rootforge/state/offline-v2.3.5.ok"
    }

    private val running = AtomicBoolean(false)
    private val bridge = TermuxBridgeManager(context)
    private val prefs = context.getSharedPreferences(
        "rootforge_bootstrap_state",
        Context.MODE_PRIVATE,
    )

    suspend fun tryBootstrap(): CommandResult? {
        if (prefs.getBoolean("offline_v2_3_5_ready", false)) {
            return CommandResult(
                0,
                stdout = "Embedded ROOTFORGE toolpack already prepared.",
            )
        }
        if (!running.compareAndSet(false, true)) return null

        try {
            if (!bridge.isInstalled() || !bridge.permissionGranted()) return null

            val supported = Build.SUPPORTED_ABIS.any {
                it.equals("arm64-v8a", ignoreCase = true)
            }
            if (!supported) {
                return CommandResult(
                    -2,
                    stderr = "Embedded ROOTFORGE v2.3.5 toolpack currently targets aarch64."
                )
            }

            val assetsReady = withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open(PACK_ASSET).use { }
                    context.assets.open(CHECKSUM_ASSET).use { }
                    context.assets.open(SCRIPT_ASSET).use { }
                    true
                }.getOrDefault(false)
            }
            if (!assetsReady) {
                return CommandResult(
                    -3,
                    stderr = "Embedded ROOTFORGE v2.3.5 offline asset is missing."
                )
            }

            val marker = bridge.run(
                "test -f $MARKER",
                timeoutMs = 15_000L
            )
            if (marker.exitCode == 0) {
                prefs.edit().putBoolean("offline_v2_3_5_ready", true).apply()
                return marker
            }

            val script = withContext(Dispatchers.IO) {
                context.assets.open(SCRIPT_ASSET)
                    .bufferedReader()
                    .use { it.readText() }
            }
            val scriptB64 = Base64.encodeToString(
                script.toByteArray(Charsets.UTF_8),
                Base64.NO_WRAP
            )

            val expectedSha = withContext(Dispatchers.IO) {
                context.assets.open(CHECKSUM_ASSET)
                    .bufferedReader()
                    .use {
                        it.readText()
                            .trim()
                            .split(Regex("\\s+"))
                            .first()
                            .lowercase()
                    }
            }

            if (!expectedSha.matches(Regex("[0-9a-f]{64}"))) {
                return CommandResult(
                    -4,
                    stderr = "Embedded ROOTFORGE checksum is invalid."
                )
            }

            return coroutineScope {
                OneShotAssetServer(context, PACK_ASSET).use { server ->
                    val serving = async(Dispatchers.IO) {
                        runCatching { server.serveOnce() }
                    }

                    val command = """
                        set -e
                        RF="${'$'}HOME/.rootforge"
                        mkdir -p "${'$'}RF/offline" "${'$'}RF/state"
                        DEST="${'$'}RF/offline/rootforge-termux-aarch64.tar.gz"
                        URL="http://127.0.0.1:${server.port}/rootforge-termux-aarch64.tar.gz"

                        fetch_pack() {
                          if command -v curl >/dev/null 2>&1; then
                            curl -fL --connect-timeout 15 "${'$'}URL" -o "${'$'}DEST"
                          elif command -v wget >/dev/null 2>&1; then
                            wget -O "${'$'}DEST" "${'$'}URL"
                          elif [ -x "${'$'}PREFIX/lib/apt/apt-helper" ]; then
                            "${'$'}PREFIX/lib/apt/apt-helper" download-file "${'$'}URL" "${'$'}DEST"
                          else
                            echo "No local HTTP fetch helper is available in Termux." >&2
                            exit 67
                          fi
                        }

                        fetch_pack

                        ACTUAL="${'$'}(sha256sum "${'$'}DEST" | awk '{print ${'$'}1}')"
                        if [ "${'$'}ACTUAL" != "$expectedSha" ]; then
                          echo "ROOTFORGE offline payload SHA256 mismatch." >&2
                          rm -f "${'$'}DEST"
                          exit 68
                        fi

                        printf '%s' '$scriptB64' | base64 -d > "${'$'}RF/offline-firstuse.sh"
                        chmod 700 "${'$'}RF/offline-firstuse.sh"
                        exec bash "${'$'}RF/offline-firstuse.sh" "${'$'}DEST"
                    """.trimIndent()

                    val result = try {
                        bridge.run(command, timeoutMs = 3_600_000L)
                    } finally {
                        server.close()
                    }

                    val serverFailure = serving.await().exceptionOrNull()
                    if (serverFailure != null && result.exitCode == 0) {
                        return@use CommandResult(
                            -5,
                            stdout = result.stdout,
                            stderr = "Offline asset server failed: " +
                                (serverFailure.message
                                    ?: serverFailure.javaClass.simpleName)
                        )
                    }

                    if (result.exitCode == 0) {
                        prefs.edit()
                            .putBoolean("offline_v2_3_5_ready", true)
                            .apply()
                    }
                    result
                }
            }
        } catch (t: Throwable) {
            return CommandResult(
                -6,
                stderr = "Offline bootstrap error: " +
                    (t.message ?: t.javaClass.simpleName)
            )
        } finally {
            running.set(false)
        }
    }
}

private class OneShotAssetServer(
    private val context: Context,
    private val assetPath: String
) : Closeable {
    private val server = ServerSocket(
        0,
        1,
        InetAddress.getByName("127.0.0.1")
    ).apply {
        soTimeout = 120_000
    }

    val port: Int get() = server.localPort

    fun serveOnce() {
        val socket = server.accept()
        socket.use { client ->
            consumeRequestHeaders(client)

            val out = client.getOutputStream().buffered()
            out.write(
                (
                    "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: application/gzip\r\n" +
                    "Cache-Control: no-store\r\n" +
                    "Connection: close\r\n\r\n"
                ).toByteArray(Charsets.US_ASCII)
            )

            context.assets.open(assetPath).use { input ->
                input.copyTo(out, 256 * 1024)
            }
            out.flush()
        }
    }

    private fun consumeRequestHeaders(socket: Socket) {
        val input = socket.getInputStream()
        var previous = -1
        var current: Int
        var matched = 0

        while (true) {
            current = input.read()
            if (current < 0) break

            matched = when {
                previous == '\r'.code &&
                    current == '\n'.code &&
                    matched == 0 -> 1
                matched == 1 && current == '\r'.code -> 2
                matched == 2 && current == '\n'.code -> 3
                else -> 0
            }

            if (matched == 3) break
            previous = current
        }
    }

    override fun close() {
        runCatching { server.close() }
    }
}
