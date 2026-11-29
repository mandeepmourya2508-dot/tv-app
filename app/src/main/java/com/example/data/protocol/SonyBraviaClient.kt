package com.example.data.protocol

import com.example.model.RemoteCommand
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class SonyBraviaClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .build()
) {
    suspend fun probe(ip: String, port: Int = 80): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = """{"method":"getSystemInformation","params":[],"id":1,"version":"1.0"}"""
            val req = Request.Builder()
                .url("http://$ip:$port/sony/system")
                .post(json.toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 401 && resp.code != 403) {
                    error("HTTP ${resp.code}")
                }
            }
        }
    }

    suspend fun sendCommand(
        ip: String,
        port: Int,
        psk: String,
        command: RemoteCommand
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val irccCode = mapCommandToIrcc(command)
            ?: return@withContext Result.failure(UnsupportedOperationException("Unsupported on Sony Bravia: $command"))

        runCatching {
            val soap = """
                <?xml version="1.0"?>
                <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
                  <s:Body>
                    <u:X_SendIRCC xmlns:u="urn:schemas-sony-com:service:IRCC:1">
                      <IRCCCode>$irccCode</IRCCCode>
                    </u:X_SendIRCC>
                  </s:Body>
                </s:Envelope>
            """.trimIndent()

            val builder = Request.Builder()
                .url("http://$ip:$port/sony/IRCC")
                .header("Content-Type", "text/xml; charset=UTF-8")
                .header("SOAPACTION", "\"urn:schemas-sony-com:service:IRCC:1#X_SendIRCC\"")
                .post(soap.toRequestBody("text/xml; charset=utf-8".toMediaType()))

            if (psk.isNotBlank()) {
                builder.header("X-Auth-PSK", psk.trim())
            }

            httpClient.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) error("Sony IRCC HTTP ${resp.code}")
            }
        }
    }

    private fun mapCommandToIrcc(command: RemoteCommand): String? = when (command) {
        RemoteCommand.POWER -> "AAAAAQAAAAEAAAAVAw=="
        RemoteCommand.VOLUME_UP -> "AAAAAQAAAAEAAAASAw=="
        RemoteCommand.VOLUME_DOWN -> "AAAAAQAAAAEAAAATAw=="
        RemoteCommand.MUTE -> "AAAAAQAAAAEAAAAUAw=="
        RemoteCommand.CHANNEL_UP -> "AAAAAQAAAAEAAAAQAw=="
        RemoteCommand.CHANNEL_DOWN -> "AAAAAQAAAAEAAAARAw=="
        RemoteCommand.SCROLL_UP, RemoteCommand.DPAD_UP -> "AAAAAQAAAAEAAAB0Aw=="
        RemoteCommand.SCROLL_DOWN, RemoteCommand.DPAD_DOWN -> "AAAAAQAAAAEAAAB1Aw=="
        RemoteCommand.DPAD_LEFT -> "AAAAAQAAAAEAAAA0Aw=="
        RemoteCommand.DPAD_RIGHT -> "AAAAAQAAAAEAAAAzAw=="
        RemoteCommand.DPAD_OK, RemoteCommand.ENTER -> "AAAAAQAAAAEAAABlAw=="
        RemoteCommand.BACK -> "AAAAAgAAAJcAAAAjAw=="
        RemoteCommand.HOME -> "AAAAAQAAAAEAAABgAw=="
        RemoteCommand.MENU -> "AAAAAgAAAJcAAAA2Aw=="
        RemoteCommand.INFO -> "AAAAAQAAAAEAAAA6Aw=="
        RemoteCommand.INPUT_SOURCE -> "AAAAAQAAAAEAAAAlAw=="
        RemoteCommand.INPUT_HDMI_1 -> "AAAAAgAAABoAAABaAw=="
        RemoteCommand.INPUT_HDMI_2 -> "AAAAAgAAABoAAABbAw=="
        RemoteCommand.INPUT_HDMI_3 -> "AAAAAgAAABoAAABcAw=="
        RemoteCommand.INPUT_TV -> "AAAAAQAAAAEAAAAkAw=="
        RemoteCommand.PLAY_PAUSE -> "AAAAAgAAAJcAAAAaAw=="
        RemoteCommand.REWIND -> "AAAAAgAAAJcAAAAbAw=="
        RemoteCommand.FAST_FORWARD -> "AAAAAgAAAJcAAAAcAw=="
        RemoteCommand.PREVIOUS -> "AAAAAgAAAJcAAAA8Aw=="
        RemoteCommand.NEXT -> "AAAAAgAAAJcAAAA9Aw=="
        RemoteCommand.NUM_0 -> "AAAAAQAAAAEAAAAJAw=="
        RemoteCommand.NUM_1 -> "AAAAAQAAAAEAAAAAAw=="
        RemoteCommand.NUM_2 -> "AAAAAQAAAAEAAAABAw=="
        RemoteCommand.NUM_3 -> "AAAAAQAAAAEAAAACAw=="
        RemoteCommand.NUM_4 -> "AAAAAQAAAAEAAAADAw=="
        RemoteCommand.NUM_5 -> "AAAAAQAAAAEAAAAEAw=="
        RemoteCommand.NUM_6 -> "AAAAAQAAAAEAAAAFAw=="
        RemoteCommand.NUM_7 -> "AAAAAQAAAAEAAAAGAw=="
        RemoteCommand.NUM_8 -> "AAAAAQAAAAEAAAAHAw=="
        RemoteCommand.NUM_9 -> "AAAAAQAAAAEAAAAIAw=="
        else -> null
    }
}
