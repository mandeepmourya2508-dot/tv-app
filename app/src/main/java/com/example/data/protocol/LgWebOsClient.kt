package com.example.data.protocol

import com.example.model.ConnectionState
import com.example.model.RemoteCommand
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject

class LgWebOsClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(3000, TimeUnit.MILLISECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .build()
) {
    private var mainSocket: WebSocket? = null
    private var pointerSocket: WebSocket? = null
    private val requestCounter = AtomicInteger(1)
    private var pointerRequestId: String? = null
    private var isRegistered = false

    suspend fun connect(
        ip: String,
        port: Int = 3000,
        clientKey: String,
        onStateChanged: (ConnectionState, String?) -> Unit,
        onClientKeyReceived: (String) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        disconnect()
        val deferred = CompletableDeferred<Result<Unit>>()
        onStateChanged(ConnectionState.CONNECTING, null)

        val request = Request.Builder().url("ws://$ip:$port").build()
        mainSocket = httpClient.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    val handshake = buildRegisterPayload(clientKey)
                    webSocket.send(handshake.toString())
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val json = runCatching { JSONObject(text) }.getOrNull() ?: return
                    val type = json.optString("type")
                    val id = json.optString("id")
                    val payload = json.optJSONObject("payload")

                    when (type) {
                        "response" -> {
                            val responseType = payload?.optString("pairingType").orEmpty()
                            if (responseType == "PROMPT") {
                                onStateChanged(
                                    ConnectionState.PAIRING_REQUIRED,
                                    "Accept the pairing prompt on your LG TV"
                                )
                            } else if (id == pointerRequestId) {
                                val socketPath = payload?.optString("socketPath").orEmpty()
                                if (socketPath.isNotBlank()) {
                                    connectPointerSocket(socketPath)
                                }
                            }
                        }
                        "registered" -> {
                            isRegistered = true
                            val newKey = payload?.optString("client-key").orEmpty()
                            if (newKey.isNotBlank()) {
                                onClientKeyReceived(newKey)
                            }
                            onStateChanged(ConnectionState.CONNECTED, null)
                            requestPointerSocket(webSocket)
                            if (!deferred.isCompleted) deferred.complete(Result.success(Unit))
                        }
                        "error" -> {
                            val errorMsg = json.optString("error", "LG webOS error")
                            onStateChanged(ConnectionState.ERROR, errorMsg)
                            if (!deferred.isCompleted) {
                                deferred.complete(Result.failure(IllegalStateException(errorMsg)))
                            }
                        }
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    isRegistered = false
                    onStateChanged(ConnectionState.DISCONNECTED, t.localizedMessage)
                    if (!deferred.isCompleted) deferred.complete(Result.failure(t))
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    isRegistered = false
                    onStateChanged(ConnectionState.DISCONNECTED, null)
                }
            }
        )

        withTimeoutOrNull(5000L) { deferred.await() }
            ?: Result.failure(IllegalStateException("Timed out connecting to LG TV at $ip:$port"))
    }

    fun sendCommand(command: RemoteCommand): Result<Unit> {
        val ws = mainSocket
            ?: return Result.failure(IllegalStateException("Not connected to LG webOS TV"))

        val pointerButton = when (command) {
            RemoteCommand.DPAD_UP -> "UP"
            RemoteCommand.DPAD_DOWN -> "DOWN"
            RemoteCommand.DPAD_LEFT -> "LEFT"
            RemoteCommand.DPAD_RIGHT -> "RIGHT"
            RemoteCommand.DPAD_OK, RemoteCommand.ENTER -> "ENTER"
            RemoteCommand.BACK -> "BACK"
            RemoteCommand.HOME -> "HOME"
            RemoteCommand.MENU -> "MENU"
            RemoteCommand.INFO -> "INFO"
            else -> null
        }

        if (pointerButton != null) {
            val ps = pointerSocket
            if (ps != null) {
                val msg = "type:button\nname:$pointerButton\n\n"
                if (ps.send(msg)) return Result.success(Unit)
            }
            if (command == RemoteCommand.HOME) {
                return sendSsapRequest(ws, "ssap://system.launcher/open", JSONObject().apply {
                    put("target", "home")
                })
            }
            return Result.failure(IllegalStateException("Pointer input socket not ready yet"))
        }

        if (command == RemoteCommand.SCROLL_UP || command == RemoteCommand.SCROLL_DOWN) {
            val ps = pointerSocket
            if (ps != null) {
                val dy = if (command == RemoteCommand.SCROLL_UP) 120 else -120
                if (ps.send("type:scroll\ndx:0\ndy:$dy\n\n")) return Result.success(Unit)
            }
            return sendSsapRequest(
                ws,
                if (command == RemoteCommand.SCROLL_UP) "ssap://tv/channelUp" else "ssap://tv/channelDown"
            )
        }

        return when (command) {
            RemoteCommand.POWER -> sendSsapRequest(ws, "ssap://system/turnOff")
            RemoteCommand.VOLUME_UP -> sendSsapRequest(ws, "ssap://audio/volumeUp")
            RemoteCommand.VOLUME_DOWN -> sendSsapRequest(ws, "ssap://audio/volumeDown")
            RemoteCommand.MUTE -> sendSsapRequest(ws, "ssap://audio/setMute", JSONObject().put("mute", true))
            RemoteCommand.CHANNEL_UP -> sendSsapRequest(ws, "ssap://tv/channelUp")
            RemoteCommand.CHANNEL_DOWN -> sendSsapRequest(ws, "ssap://tv/channelDown")
            RemoteCommand.PLAY_PAUSE -> sendSsapRequest(ws, "ssap://media.controls/play")
            RemoteCommand.REWIND, RemoteCommand.PREVIOUS -> sendSsapRequest(ws, "ssap://media.controls/rewind")
            RemoteCommand.FAST_FORWARD, RemoteCommand.NEXT -> sendSsapRequest(ws, "ssap://media.controls/fastForward")
            RemoteCommand.INPUT_HDMI_1 -> launchApp("com.webos.app.hdmi1")
            RemoteCommand.INPUT_HDMI_2 -> launchApp("com.webos.app.hdmi2")
            RemoteCommand.INPUT_HDMI_3 -> launchApp("com.webos.app.hdmi3")
            RemoteCommand.INPUT_TV -> launchApp("com.webos.app.livetv")
            RemoteCommand.INPUT_SOURCE -> launchApp("com.webos.app.home")
            else -> Result.failure(UnsupportedOperationException("Unsupported LG command: $command"))
        }
    }

    fun sendMoveDelta(dx: Float, dy: Float) {
        pointerSocket?.send("type:move\ndx:${dx.toInt()}\ndy:${dy.toInt()}\ndown:0\n\n")
    }

    fun sendScrollWheel(steps: Int): Boolean {
        val ps = pointerSocket ?: return false
        val dy = steps.coerceIn(-10, 10) * 60
        return ps.send("type:scroll\ndx:0\ndy:$dy\n\n")
    }

    fun sendClick() {
        pointerSocket?.send("type:click\n\n")
    }

    fun sendText(text: String): Result<Unit> {
        val ws = mainSocket
            ?: return Result.failure(IllegalStateException("Not connected to LG webOS TV"))
        return sendSsapRequest(
            ws,
            "ssap://com.webos.service.ime/insertText",
            JSONObject().apply {
                put("text", text)
                put("replace", 0)
            }
        )
    }

    fun launchApp(appId: String): Result<Unit> {
        val ws = mainSocket
            ?: return Result.failure(IllegalStateException("Not connected to LG webOS TV"))
        return sendSsapRequest(
            ws,
            "ssap://system.launcher/launch",
            JSONObject().put("id", appId)
        )
    }

    fun disconnect() {
        runCatching { pointerSocket?.close(1000, "Disconnected") }
        runCatching { mainSocket?.close(1000, "Disconnected") }
        pointerSocket = null
        mainSocket = null
        isRegistered = false
    }

    private fun requestPointerSocket(ws: WebSocket) {
        val id = "ptr_${requestCounter.getAndIncrement()}"
        pointerRequestId = id
        val req = JSONObject().apply {
            put("id", id)
            put("type", "request")
            put("uri", "ssap://com.webos.service.networkinput/getPointerInputSocket")
        }
        ws.send(req.toString())
    }

    private fun connectPointerSocket(socketUrl: String) {
        val req = Request.Builder().url(socketUrl).build()
        pointerSocket = httpClient.newWebSocket(req, object : WebSocketListener() {})
    }

    private fun sendSsapRequest(
        ws: WebSocket,
        uri: String,
        payload: JSONObject? = null
    ): Result<Unit> {
        val req = JSONObject().apply {
            put("id", "req_${requestCounter.getAndIncrement()}")
            put("type", "request")
            put("uri", uri)
            if (payload != null) put("payload", payload)
        }
        return if (ws.send(req.toString())) Result.success(Unit)
        else Result.failure(IllegalStateException("Failed to send LG SSAP message"))
    }

    private fun buildRegisterPayload(clientKey: String): JSONObject {
        val permissions = JSONArray(
            listOf(
                "LAUNCH",
                "LAUNCH_WEBAPP",
                "APP_TO_APP",
                "CLOSE",
                "TEST_OPEN",
                "TEST_PROTECTED",
                "CONTROL_AUDIO",
                "CONTROL_DISPLAY",
                "CONTROL_INPUT_JOYSTICK",
                "CONTROL_INPUT_MEDIA_RECORDING",
                "CONTROL_INPUT_MEDIA_PLAYBACK",
                "CONTROL_INPUT_TV",
                "CONTROL_POWER",
                "READ_APP_STATUS",
                "READ_CURRENT_CHANNEL",
                "READ_INPUT_DEVICE_LIST",
                "READ_NETWORK_STATE",
                "READ_RUNNING_APPS",
                "READ_TV_CHANNEL_LIST",
                "WRITE_NOTIFICATION_TOAST",
                "CONTROL_MOUSE_AND_KEYBOARD"
            )
        )

        val manifest = JSONObject().apply {
            put("manifestVersion", 1)
            put("appVersion", "1.0")
            put("permissions", permissions)
        }

        val payload = JSONObject().apply {
            put("forcePairing", false)
            put("pairingType", "PROMPT")
            put("manifest", manifest)
            if (clientKey.isNotBlank()) {
                put("client-key", clientKey)
            }
        }

        return JSONObject().apply {
            put("id", "register_0")
            put("type", "register")
            put("payload", payload)
        }
    }
}
