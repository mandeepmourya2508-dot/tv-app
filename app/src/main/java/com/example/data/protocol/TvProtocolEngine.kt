package com.example.data.protocol

import android.content.Context
import com.example.model.ConnectionState
import com.example.model.IrBrandProfile
import com.example.model.RemoteCommand
import com.example.model.TvAppShortcut
import com.example.model.TvBrand
import com.example.model.TvDevice
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class TvProtocolEngine(context: Context) {

    val irClient = IrBlasterClient(context)
    val bluetoothClient = BluetoothHidRemoteClient(context)
    private val rokuClient = RokuEcpClient()
    private val samsungClient = SamsungTizenClient()
    private val lgClient = LgWebOsClient()
    private val sonyClient = SonyBraviaClient()

    val hasIrEmitter: Boolean
        get() = irClient.hasIrEmitter

    suspend fun connect(
        device: TvDevice,
        onStateChanged: (ConnectionState, String?) -> Unit,
        onTokenUpdated: (Long, String) -> Unit
    ): Result<Unit> {
        samsungClient.disconnect()
        lgClient.disconnect()
        if (device.brand != TvBrand.BLUETOOTH_TV) {
            bluetoothClient.disconnect()
        }

        return when (device.brand) {
            TvBrand.IR_UNIVERSAL -> {
                if (irClient.hasIrEmitter) {
                    onStateChanged(ConnectionState.IR_READY, null)
                    Result.success(Unit)
                } else {
                    onStateChanged(
                        ConnectionState.ERROR,
                        "This phone does not have a built-in IR blaster"
                    )
                    Result.failure(IllegalStateException("No IR hardware detected"))
                }
            }

            TvBrand.BLUETOOTH_TV -> {
                bluetoothClient.connect(
                    bluetoothAddress = device.bluetoothAddress,
                    onStateChanged = onStateChanged
                )
            }

            TvBrand.ROKU -> {
                onStateChanged(ConnectionState.CONNECTING, null)
                val probe = rokuClient.probe(device.ipAddress, device.port)
                if (probe.isSuccess) {
                    onStateChanged(ConnectionState.CONNECTED, null)
                    Result.success(Unit)
                } else {
                    onStateChanged(
                        ConnectionState.DISCONNECTED,
                        "Could not reach Roku TV at ${device.ipAddress}:${device.port}"
                    )
                    probe.map {}
                }
            }

            TvBrand.SAMSUNG -> {
                samsungClient.connect(
                    ip = device.ipAddress,
                    port = device.port,
                    token = device.pairingToken,
                    onStateChanged = onStateChanged,
                    onTokenReceived = { token -> onTokenUpdated(device.id, token) }
                )
            }

            TvBrand.LG_WEBOS -> {
                lgClient.connect(
                    ip = device.ipAddress,
                    port = device.port,
                    clientKey = device.pairingToken,
                    onStateChanged = onStateChanged,
                    onClientKeyReceived = { key -> onTokenUpdated(device.id, key) }
                )
            }

            TvBrand.SONY_BRAVIA -> {
                onStateChanged(ConnectionState.CONNECTING, null)
                val probe = sonyClient.probe(device.ipAddress, device.port)
                if (probe.isSuccess) {
                    onStateChanged(ConnectionState.CONNECTED, null)
                    Result.success(Unit)
                } else {
                    onStateChanged(
                        ConnectionState.DISCONNECTED,
                        "Sony TV unreachable at ${device.ipAddress}"
                    )
                    probe
                }
            }

            TvBrand.ANDROID_TV -> {
                onStateChanged(ConnectionState.CONNECTING, null)
                val reachable = checkTcpReachable(device.ipAddress, device.port)
                if (reachable) {
                    onStateChanged(ConnectionState.CONNECTED, null)
                    Result.success(Unit)
                } else {
                    onStateChanged(
                        ConnectionState.DISCONNECTED,
                        "Android TV unreachable at ${device.ipAddress}:${device.port}"
                    )
                    Result.failure(IllegalStateException("Device unreachable"))
                }
            }
        }
    }

    suspend fun sendCommand(
        device: TvDevice?,
        command: RemoteCommand,
        irBrandProfile: IrBrandProfile
    ): Result<Unit> {
        if (device == null) {
            return if (irClient.hasIrEmitter) {
                irClient.sendCommand(irBrandProfile, command)
            } else {
                Result.failure(IllegalStateException("Connect a Smart TV first"))
            }
        }

        if (device.brand == TvBrand.IR_UNIVERSAL) {
            return irClient.sendCommand(irBrandProfile, command)
        }

        if (device.brand == TvBrand.BLUETOOTH_TV) {
            return bluetoothClient.sendCommand(command)
        }

        val networkResult = when (device.brand) {
            TvBrand.ROKU -> rokuClient.sendCommand(device.ipAddress, device.port, command)
            TvBrand.SAMSUNG -> samsungClient.sendCommand(command)
            TvBrand.LG_WEBOS -> lgClient.sendCommand(command)
            TvBrand.SONY_BRAVIA -> sonyClient.sendCommand(
                ip = device.ipAddress,
                port = device.port,
                psk = device.pairingToken,
                command = command
            )
            TvBrand.ANDROID_TV -> {
                if (irClient.hasIrEmitter && device.isIrFallbackEnabled) {
                    irClient.sendCommand(irBrandProfile, command)
                } else {
                    Result.failure(
                        IllegalStateException(
                            "Switch to Bluetooth TV (HID) in Devices to control Android TV wirelessly"
                        )
                    )
                }
            }
            TvBrand.BLUETOOTH_TV -> bluetoothClient.sendCommand(command)
            TvBrand.IR_UNIVERSAL -> irClient.sendCommand(irBrandProfile, command)
        }

        if (networkResult.isFailure && device.isIrFallbackEnabled && irClient.hasIrEmitter) {
            return irClient.sendCommand(mapTvBrandToIr(device.brand, irBrandProfile), command)
        }
        return networkResult
    }

    suspend fun sendText(device: TvDevice, text: String): Result<Unit> {
        return when (device.brand) {
            TvBrand.BLUETOOTH_TV -> bluetoothClient.sendText(text)
            TvBrand.ROKU -> rokuClient.sendText(device.ipAddress, device.port, text)
            TvBrand.SAMSUNG -> samsungClient.sendText(text)
            TvBrand.LG_WEBOS -> lgClient.sendText(text)
            else -> Result.failure(UnsupportedOperationException("Text input not supported on ${device.brand.displayName}"))
        }
    }

    suspend fun sendBackspace(device: TvDevice): Result<Unit> {
        return when (device.brand) {
            TvBrand.BLUETOOTH_TV -> bluetoothClient.sendBackspace()
            TvBrand.ROKU -> rokuClient.sendBackspace(device.ipAddress, device.port)
            TvBrand.SAMSUNG -> samsungClient.sendCommand(RemoteCommand.BACK)
            TvBrand.LG_WEBOS -> lgClient.sendCommand(RemoteCommand.BACK)
            else -> Result.failure(UnsupportedOperationException("Backspace not supported on ${device.brand.displayName}"))
        }
    }

    suspend fun voiceSearch(
        device: TvDevice?,
        query: String,
        irBrandProfile: IrBrandProfile
    ): Result<Unit> {
        val clean = query.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("Speak a search query first"))
        }
        if (device == null) {
            return Result.failure(IllegalStateException("Connect a Smart TV first to use Speak to Search"))
        }
        return when (device.brand) {
            TvBrand.ROKU -> rokuClient.searchQuery(device.ipAddress, device.port, clean)
            TvBrand.SAMSUNG, TvBrand.LG_WEBOS, TvBrand.BLUETOOTH_TV -> {
                val searchRes = sendCommand(device, RemoteCommand.SEARCH, irBrandProfile)
                if (searchRes.isFailure) return searchRes
                delay(650)
                val textRes = sendText(device, clean)
                if (textRes.isFailure) return textRes
                delay(250)
                sendCommand(device, RemoteCommand.ENTER, irBrandProfile)
            }
            else -> Result.failure(
                UnsupportedOperationException(
                    "Voice Search works on Roku, Samsung, LG webOS, or Bluetooth TV (HID)"
                )
            )
        }
    }

    suspend fun fetchTvApps(device: TvDevice): Result<List<TvAppShortcut>> {
        return when (device.brand) {
            TvBrand.ROKU -> rokuClient.fetchInstalledApps(device.ipAddress, device.port)
            else -> Result.success(emptyList())
        }
    }

    suspend fun launchApp(device: TvDevice, app: TvAppShortcut): Result<Unit> {
        return when (device.brand) {
            TvBrand.ROKU -> {
                val id = app.rokuAppId
                if (id.isBlank()) Result.failure(UnsupportedOperationException("No Roku App ID for ${app.name}"))
                else rokuClient.launchApp(device.ipAddress, device.port, id)
            }
            TvBrand.LG_WEBOS -> {
                val id = app.webOsAppId
                if (id.isBlank()) Result.failure(UnsupportedOperationException("No webOS App ID for ${app.name}"))
                else lgClient.launchApp(id)
            }
            TvBrand.SAMSUNG -> {
                val id = app.samsungAppId
                if (id.isBlank()) Result.failure(UnsupportedOperationException("No Samsung App ID for ${app.name}"))
                else samsungClient.launchApp(id)
            }
            else -> Result.failure(UnsupportedOperationException("Direct app launch requires Wi-Fi Roku, LG, or Samsung TV"))
        }
    }

    suspend fun wakeDevice(device: TvDevice): Result<Unit> {
        return if (device.macAddress.isNotBlank()) {
            WakeOnLanClient.sendMagicPacket(device.macAddress, device.ipAddress)
        } else {
            Result.failure(IllegalStateException("Add TV MAC address to use Wake-on-LAN"))
        }
    }

    fun sendPointerDelta(device: TvDevice?, dx: Float, dy: Float) {
        when (device?.brand) {
            TvBrand.LG_WEBOS -> lgClient.sendMoveDelta(dx, dy)
            TvBrand.BLUETOOTH_TV -> bluetoothClient.sendMouseDelta(dx, dy)
            else -> Unit
        }
    }

    fun sendPointerClick(device: TvDevice?) {
        when (device?.brand) {
            TvBrand.LG_WEBOS -> lgClient.sendClick()
            TvBrand.BLUETOOTH_TV -> bluetoothClient.sendMouseClick()
            else -> Unit
        }
    }

    suspend fun sendScrollWheel(
        device: TvDevice?,
        steps: Int,
        irBrandProfile: IrBrandProfile
    ): Result<Unit> {
        if (steps == 0) return Result.success(Unit)
        return when (device?.brand) {
            TvBrand.BLUETOOTH_TV -> {
                if (bluetoothClient.sendScrollWheel(steps)) {
                    Result.success(Unit)
                } else {
                    Result.failure(IllegalStateException("Connect to your Bluetooth TV first"))
                }
            }
            TvBrand.LG_WEBOS -> {
                if (lgClient.sendScrollWheel(steps)) {
                    Result.success(Unit)
                } else {
                    val cmd = if (steps > 0) RemoteCommand.SCROLL_UP else RemoteCommand.SCROLL_DOWN
                    sendCommand(device, cmd, irBrandProfile)
                }
            }
            else -> {
                val cmd = if (steps > 0) RemoteCommand.SCROLL_UP else RemoteCommand.SCROLL_DOWN
                sendCommand(device, cmd, irBrandProfile)
            }
        }
    }

    fun disconnect() {
        samsungClient.disconnect()
        lgClient.disconnect()
        bluetoothClient.disconnect()
    }

    private suspend fun checkTcpReachable(ip: String, port: Int): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(ip, port), 1800)
                    true
                }
            }.getOrDefault(false)
        }

    private fun mapTvBrandToIr(brand: TvBrand, fallback: IrBrandProfile): IrBrandProfile = when (brand) {
        TvBrand.SAMSUNG -> IrBrandProfile.SAMSUNG
        TvBrand.LG_WEBOS -> IrBrandProfile.LG
        TvBrand.SONY_BRAVIA -> IrBrandProfile.SONY
        TvBrand.ROKU -> IrBrandProfile.ROKU
        else -> fallback
    }
}
