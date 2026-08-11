package com.omerta.rootforge.data.network

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Streams real console output from a running flash job over the backend's
 * WebSocket endpoint (/api/flash/ws/{job_id}) — this is what drives the live
 * console the Flash screen shows, replacing the original app's scripted
 * delay()-based fake log lines.
 */
@Singleton
class FlashConsoleClient @Inject constructor(private val apiClientProvider: ApiClientProvider) {

    private val client = OkHttpClient.Builder().build()

    fun streamJob(jobId: String, baseUrl: String, token: String): Flow<String> = callbackFlow {
        val wsUrl = baseUrl
            .replaceFirst("http://", "ws://")
            .replaceFirst("https://", "wss://")
            .trimEnd('/') + "/api/flash/ws/$jobId?token=$token"

        val request = Request.Builder().url(wsUrl).build()
        val ws: WebSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                trySend(text)
                if (text == "[done]") close()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                trySend("[error] websocket failed: ${t.message}")
                close(t)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                close()
            }
        })

        awaitClose { ws.close(1000, "screen closed") }
    }
}
