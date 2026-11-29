package com.example.data.protocol

import android.util.Base64
import com.example.model.ConnectionState
import com.example.model.RemoteCommand
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject

class SamsungTizenClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(3000, TimeUnit.MILLISECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .build()
) {
    private var activeWebSocket: WebSocket? = null
    private var activeIp: String? = null
    private var isConnected = false

    suspend fun connect(
        ip: String,
        port: Int = 8001,
        token: String,
        onStateChanged: (ConnectionState, String?) -> Unit,
        onTokenReceived: (String) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        disconnect()
        val deferred = CompletableDeferred<Result<Unit>>()
        val encodedName = Base64.encodeToString("TV Remote".toByteArray(), Base64.NO_WRAP)
        val tokenParam = if (token.isNotBlank()) "&token=$token" else ""
        val url = "ws://$ip:$port/api/v2/channels/samsung.remote.control?name=$encodedName$tokenParam"

        onStateChanged(ConnectionState.CONNECTING, null)
        val request = Request.Builder().url(url).build()
        activeIp = ip
        activeWebSocket = httpClient.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    isConnected = true
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val json = runCatching { JSONObject(text) }.getOrNull() ?: return
                    val event = json.optString("event")
                    when (event) {
                        "ms.channel.connect" -> {
                            isConnected = true
                            val data = json.optJSONObject("data")
                            val newToken = data?.optString("token").orEmpty()
                            if (newToken.isNotBlank()) {
                                onTokenReceived(newToken)
                            }
                            onStateChanged(ConnectionState.CONNECTED, null)
                            if (!deferred.isCompleted) deferred.complete(Result.success(Unit))
                        }
                        "ms.channel.unauthorized" -> {
                            onStateChanged(
                                ConnectionState.PAIRING_REQUIRED,
                                "Allow connection on your Samsung TV screen"
                            )
                            if (!deferred.isCompleted) {
                                deferred.complete(Result.failure(IllegalStateException("Authorization needed on TV")))
                            }
                        }
                        "ms.channel.timeOut" -> {
                            onStateChanged(ConnectionState.ERROR, "Pairing prompt timed out on TV")
                            if (!deferred.isCompleted) {
                                deferred.complete(Result.failure(IllegalStateException("TV pairing timed out")))
                            }
                        }
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    isConnected = false
                    onStateChanged(ConnectionState.DISCONNECTED, t.localizedMessage)
                    if (!deferred.isCompleted) deferred.complete(Result.failure(t))
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    isConnected = false
                    onStateChanged(ConnectionState.DISCONNECTED, null)
                }
            }
        )

        withTimeoutOrNull(4500L) { deferred.await() }
            ?: if (isConnected) {
                onStateChanged(ConnectionState.CONNECTED, null)
                Result.success(Unit)
            } else {
                onStateChanged(ConnectionState.PAIRING_REQUIRED, "Check TV screen or verify IP")
                Result.failure(IllegalStateException("Timed out connecting to Samsung TV at $ip:$port"))
            }
    }

    fun sendCommand(command: RemoteCommand): Result<Unit> {
        val ws = activeWebSocket
            ?: return Result.failure(IllegalStateException("Not connected to Samsung TV"))
        val key = mapCommand(command)
            ?: return Result.failure(UnsupportedOperationException("Unsupported Samsung command: $command"))

        val payload = JSONObject().apply {
            put("method", "ms.remote.control")
            put(
                "params",
                JSONObject().apply {
                    put("Cmd", "Click")
                    put("DataOfCmd", key)
                    put("Option", "false")
                    put("TypeOfRemote", "SendRemoteKey")
                }
            )
        }
        val sent = ws.send(payload.toString())
        return if (sent) Result.success(Unit)
        else Result.failure(IllegalStateException("Failed to send command over Samsung WebSocket"))
    }

    fun sendText(text: String): Result<Unit> {
        val ws = activeWebSocket
            ?: return Result.failure(IllegalStateException("Not connected to Samsung TV"))
        val encoded = Base64.encodeToString(text.toByteArray(), Base64.NO_WRAP)
        val payload = JSONObject().apply {
            put("method", "ms.remote.control")
            put(
                "params",
                JSONObject().apply {
                    put("Cmd", encoded)
                    put("DataOfCmd", "base64")
                    put("TypeOfRemote", "SendInputString")
                }
            )
        }
        return if (ws.send(payload.toString())) Result.success(Unit)
        else Result.failure(IllegalStateException("Failed to send text to Samsung TV"))
    }

    fun launchApp(appId: String): Result<Unit> {
        val ws = activeWebSocket
            ?: return Result.failure(IllegalStateException("Not connected to Samsung TV"))
        val payload = JSONObject().apply {
            put("method", "ms.channel.emit")
            put(
                "params",
                JSONObject().apply {
                    put("event", "ed.apps.launch")
                    put("to", "host")
                    put(
                        "data",
                        JSONObject().apply {
                            put("appId", appId)
                            put("action_type", "DEEP_LINK")
                        }
                    )
                }
            )
        }
        return if (ws.send(payload.toString())) Result.success(Unit)
        else Result.failure(IllegalStateException("Failed to launch app on Samsung TV"))
    }

    fun disconnect() {
        runCatching { activeWebSocket?.close(1000, "Client disconnected") }
        activeWebSocket = null
        activeIp = null
        isConnected = false
    }

    private fun mapCommand(command: RemoteCommand): String? = when (command) {
        RemoteCommand.POWER -> "KEY_POWER"
        RemoteCommand.VOLUME_UP -> "KEY_VOLUP"
        RemoteCommand.VOLUME_DOWN -> "KEY_VOLDOWN"
        RemoteCommand.MUTE -> "KEY_MUTE"
        RemoteCommand.CHANNEL_UP -> "KEY_CHUP"
        RemoteCommand.CHANNEL_DOWN -> "KEY_CHDOWN"
        RemoteCommand.SCROLL_UP -> "KEY_PAGEUP"
        RemoteCommand.SCROLL_DOWN -> "KEY_PAGEDOWN"
        RemoteCommand.DPAD_UP -> "KEY_UP"
        RemoteCommand.DPAD_DOWN -> "KEY_DOWN"
        RemoteCommand.DPAD_LEFT -> "KEY_LEFT"
        RemoteCommand.DPAD_RIGHT -> "KEY_RIGHT"
        RemoteCommand.DPAD_OK, RemoteCommand.ENTER -> "KEY_ENTER"
        RemoteCommand.BACK -> "KEY_RETURN"
        RemoteCommand.HOME -> "KEY_HOME"
        RemoteCommand.MENU -> "KEY_MENU"
        RemoteCommand.INFO -> "KEY_INFO"
        RemoteCommand.INPUT_SOURCE -> "KEY_SOURCE"
        RemoteCommand.INPUT_HDMI_1 -> "KEY_HDMI1"
        RemoteCommand.INPUT_HDMI_2 -> "KEY_HDMI2"
        RemoteCommand.INPUT_HDMI_3 -> "KEY_HDMI3"
        RemoteCommand.INPUT_TV -> "KEY_TV"
        RemoteCommand.PLAY_PAUSE -> "KEY_PLAY"
        RemoteCommand.REWIND -> "KEY_REWIND"
        RemoteCommand.FAST_FORWARD -> "KEY_FF"
        RemoteCommand.PREVIOUS -> "KEY_PREVIOUS"
        RemoteCommand.NEXT -> "KEY_NEXT"
        RemoteCommand.SEARCH -> "KEY_SEARCH"
        RemoteCommand.NUM_0 -> "KEY_0"
        RemoteCommand.NUM_1 -> "KEY_1"
        RemoteCommand.NUM_2 -> "KEY_2"
        RemoteCommand.NUM_3 -> "KEY_3"
        RemoteCommand.NUM_4 -> "KEY_4"
        RemoteCommand.NUM_5 -> "KEY_5"
        RemoteCommand.NUM_6 -> "KEY_6"
        RemoteCommand.NUM_7 -> "KEY_7"
        RemoteCommand.NUM_8 -> "KEY_8"
        RemoteCommand.NUM_9 -> "KEY_9"
        RemoteCommand.DASH -> "KEY_MINUS"
    }
}
