package com.example.data.protocol

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WakeOnLanClient {

    suspend fun sendMagicPacket(macAddress: String, ipAddress: String? = null): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val macBytes = parseMacBytes(macAddress)
                val packetBytes = ByteArray(6 + 16 * macBytes.size)
                for (i in 0 until 6) {
                    packetBytes[i] = 0xFF.toByte()
                }
                for (i in 6 until packetBytes.size step macBytes.size) {
                    System.arraycopy(macBytes, 0, packetBytes, i, macBytes.size)
                }

                val targets = buildList {
                    add("255.255.255.255")
                    if (!ipAddress.isNullOrBlank()) {
                        val parts = ipAddress.split(".")
                        if (parts.size == 4) {
                            add("${parts[0]}.${parts[1]}.${parts[2]}.255")
                        }
                    }
                }.distinct()

                DatagramSocket().use { socket ->
                    socket.broadcast = true
                    for (host in targets) {
                        val address = InetAddress.getByName(host)
                        val packet = DatagramPacket(packetBytes, packetBytes.size, address, 9)
                        socket.send(packet)
                    }
                }
            }
        }

    fun isValidMac(macAddress: String): Boolean {
        val cleaned = macAddress.trim()
        return Regex("^([0-9A-Fa-f]{2}[:-]){5}([0-9A-Fa-f]{2})$").matches(cleaned)
    }

    private fun parseMacBytes(macAddress: String): ByteArray {
        val hexParts = macAddress.trim().split(":", "-")
        require(hexParts.size == 6) { "Invalid MAC address format: $macAddress" }
        return ByteArray(6) { index ->
            hexParts[index].toInt(16).toByte()
        }
    }
}
