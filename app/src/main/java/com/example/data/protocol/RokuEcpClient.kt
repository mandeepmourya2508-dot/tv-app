package com.example.data.protocol

import android.util.Xml
import com.example.model.RemoteCommand
import com.example.model.TvAppShortcut
import java.io.StringReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.xmlpull.v1.XmlPullParser

data class RokuDeviceInfo(
    val friendlyName: String,
    val modelName: String,
    val wifiMac: String
)

class RokuEcpClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .build()
) {
    suspend fun probe(ip: String, port: Int = 8060): Result<RokuDeviceInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("http://$ip:$port/query/device-info")
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val xml = resp.body?.string().orEmpty()
                    parseDeviceInfoXml(xml)
                }
            }
        }

    suspend fun sendCommand(ip: String, port: Int, command: RemoteCommand): Result<Unit> {
        val key = mapCommand(command)
            ?: return Result.failure(UnsupportedOperationException("Unsupported on Roku: $command"))
        return sendKeyRaw(ip, port, key)
    }

    suspend fun sendText(ip: String, port: Int, text: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                for (ch in text) {
                    val key = if (ch == '\n') {
                        "Enter"
                    } else {
                        "Lit_${URLEncoder.encode(ch.toString(), "UTF-8").replace("+", "%20")}"
                    }
                    sendKeyRaw(ip, port, key).getOrThrow()
                }
            }
        }

    suspend fun searchQuery(ip: String, port: Int, query: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val encoded = URLEncoder.encode(query, "UTF-8")
                val req = Request.Builder()
                    .url("http://$ip:$port/search/browse?keyword=$encoded")
                    .post("".toRequestBody(null))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        sendKeyRaw(ip, port, "Search").getOrThrow()
                        sendText(ip, port, query).getOrThrow()
                        sendKeyRaw(ip, port, "Enter").getOrThrow()
                    }
                }
            }
        }

    suspend fun sendBackspace(ip: String, port: Int): Result<Unit> =
        sendKeyRaw(ip, port, "Backspace")

    suspend fun fetchInstalledApps(ip: String, port: Int = 8060): Result<List<TvAppShortcut>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("http://$ip:$port/query/apps")
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val xml = resp.body?.string().orEmpty()
                    parseAppsXml(xml)
                }
            }
        }

    suspend fun launchApp(ip: String, port: Int = 8060, appId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("http://$ip:$port/launch/$appId")
                    .post("".toRequestBody(null))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                }
            }
        }

    private suspend fun sendKeyRaw(ip: String, port: Int, key: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("http://$ip:$port/keypress/$key")
                    .post("".toRequestBody(null))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                }
            }
        }

    private fun mapCommand(command: RemoteCommand): String? = when (command) {
        RemoteCommand.POWER -> "PowerOff"
        RemoteCommand.VOLUME_UP -> "VolumeUp"
        RemoteCommand.VOLUME_DOWN -> "VolumeDown"
        RemoteCommand.MUTE -> "VolumeMute"
        RemoteCommand.CHANNEL_UP -> "ChannelUp"
        RemoteCommand.CHANNEL_DOWN -> "ChannelDown"
        RemoteCommand.SCROLL_UP, RemoteCommand.DPAD_UP -> "Up"
        RemoteCommand.SCROLL_DOWN, RemoteCommand.DPAD_DOWN -> "Down"
        RemoteCommand.DPAD_LEFT -> "Left"
        RemoteCommand.DPAD_RIGHT -> "Right"
        RemoteCommand.DPAD_OK, RemoteCommand.ENTER -> "Select"
        RemoteCommand.BACK -> "Back"
        RemoteCommand.HOME -> "Home"
        RemoteCommand.MENU, RemoteCommand.INFO -> "Info"
        RemoteCommand.INPUT_SOURCE, RemoteCommand.INPUT_HDMI_1 -> "InputHDMI1"
        RemoteCommand.INPUT_HDMI_2 -> "InputHDMI2"
        RemoteCommand.INPUT_HDMI_3 -> "InputHDMI3"
        RemoteCommand.INPUT_TV -> "InputTuner"
        RemoteCommand.PLAY_PAUSE -> "Play"
        RemoteCommand.REWIND, RemoteCommand.PREVIOUS -> "Rev"
        RemoteCommand.FAST_FORWARD, RemoteCommand.NEXT -> "Fwd"
        RemoteCommand.SEARCH -> "Search"
        RemoteCommand.NUM_0 -> "Lit_0"
        RemoteCommand.NUM_1 -> "Lit_1"
        RemoteCommand.NUM_2 -> "Lit_2"
        RemoteCommand.NUM_3 -> "Lit_3"
        RemoteCommand.NUM_4 -> "Lit_4"
        RemoteCommand.NUM_5 -> "Lit_5"
        RemoteCommand.NUM_6 -> "Lit_6"
        RemoteCommand.NUM_7 -> "Lit_7"
        RemoteCommand.NUM_8 -> "Lit_8"
        RemoteCommand.NUM_9 -> "Lit_9"
        RemoteCommand.DASH -> "Lit_-"
    }

    private fun parseDeviceInfoXml(xml: String): RokuDeviceInfo {
        var friendlyName = ""
        var modelName = ""
        var wifiMac = ""
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml))
        var eventType = parser.eventType
        var currentTag = ""
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> currentTag = parser.name
                XmlPullParser.TEXT -> {
                    val value = parser.text?.trim().orEmpty()
                    when (currentTag) {
                        "friendly-device-name", "user-device-name" ->
                            if (friendlyName.isEmpty()) friendlyName = value
                        "model-name" -> modelName = value
                        "wifi-mac" -> wifiMac = value
                    }
                }
                XmlPullParser.END_TAG -> currentTag = ""
            }
            eventType = parser.next()
        }
        return RokuDeviceInfo(
            friendlyName = friendlyName.ifEmpty { "Roku TV" },
            modelName = modelName,
            wifiMac = wifiMac
        )
    }

    private fun parseAppsXml(xml: String): List<TvAppShortcut> {
        val apps = mutableListOf<TvAppShortcut>()
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml))
        var eventType = parser.eventType
        var currentAppId: String? = null
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "app") {
                        currentAppId = parser.getAttributeValue(null, "id")
                    }
                }
                XmlPullParser.TEXT -> {
                    val id = currentAppId
                    val name = parser.text?.trim().orEmpty()
                    if (!id.isNullOrBlank() && name.isNotBlank()) {
                        apps.add(
                            TvAppShortcut(
                                id = "roku_$id",
                                name = name,
                                rokuAppId = id,
                                category = "Installed on TV",
                                isFromTv = true
                            )
                        )
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "app") currentAppId = null
                }
            }
            eventType = parser.next()
        }
        return apps
    }
}
