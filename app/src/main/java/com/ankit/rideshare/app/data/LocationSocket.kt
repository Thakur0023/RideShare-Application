package com.ankit.rideshare.app.data

import com.google.gson.Gson
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

class LocationSocket(private val serverUrl: String) {
    private val client = OkHttpClient.Builder()
        .followRedirects(false)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()
    private val gson = Gson()
    private fun request(rideId: Long, token: String): Request {
        val url = serverUrl.replaceFirst("http", "ws") + "ws/rides/$rideId/location"
        return Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .build()
    }
    fun locations(rideId: Long, token: String): Flow<LocationUpdate> = callbackFlow {
        val socket = client.newWebSocket(request(rideId, token), object : WebSocketListener() {

            override fun onMessage(webSocket: WebSocket, text: String) {
                val update = try {
                    gson.fromJson(text, LocationUpdate::class.java)
                } catch (e: Exception) {
                    null
                }
                if (update != null && !(update.lat == 0.0 && update.lng == 0.0)) {
                    trySend(update)
                }
            }
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, null)
            }
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                close()
            }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                close(t)
            }
        })

        awaitClose { socket.cancel() }
    }

    suspend fun sendLocations(rideId: Long, token: String, locations: Flow<LocationUpdate>) {
        coroutineScope {
            val closed = CompletableDeferred<Unit>()

            val socket = client.newWebSocket(request(rideId, token), object : WebSocketListener() {
                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    webSocket.close(code, null)
                }
                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    closed.complete(Unit)
                }
                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    closed.complete(Unit)
                }
            })
            val sender = launch {
                locations.collect { location -> socket.send(gson.toJson(location)) }
            }
            try {
                closed.await()
            } finally {
                sender.cancel()
                socket.cancel()
            }
        }
    }
}
