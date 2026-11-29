package com.example.data.protocol

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.example.model.BluetoothTvCandidate
import com.example.model.ConnectionState
import com.example.model.RemoteCommand
import java.util.concurrent.Executors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class BluetoothHidRemoteClient(context: Context) {

    private val appContext = context.applicationContext
    private val bluetoothManager: BluetoothManager? =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val hidExecutor = Executors.newSingleThreadExecutor()
    private var hidDeviceProxy: BluetoothHidDevice? = null
    private var isAppRegistered = false
    private var connectedHost: BluetoothDevice? = null
    private var stateCallback: ((ConnectionState, String?) -> Unit)? = null
    private var discoveryReceiver: BroadcastReceiver? = null
    private var bondReceiver: BroadcastReceiver? = null

    val isBluetoothSupported: Boolean
        get() = adapter != null &&
            appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)

    val isBluetoothEnabled: Boolean
        get() = runCatching { adapter?.isEnabled == true }.getOrDefault(false)

    val isHidProfileSupported: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun getPairedCandidates(): List<BluetoothTvCandidate> {
        val btAdapter = adapter ?: return emptyList()
        if (!hasConnectPermission() || !btAdapter.isEnabled) return emptyList()
        val bonded = runCatching { btAdapter.bondedDevices.orEmpty() }.getOrDefault(emptySet())
        return bonded.map { device ->
            val name = runCatching { device.name }.getOrNull().orEmpty().ifBlank { device.address }
            val majorClass = runCatching { device.bluetoothClass?.majorDeviceClass }.getOrNull()
            val isTv = majorClass == BluetoothClass.Device.Major.AUDIO_VIDEO ||
                name.contains("TV", ignoreCase = true) ||
                name.contains("BRAVIA", ignoreCase = true) ||
                name.contains("Shield", ignoreCase = true) ||
                name.contains("Chromecast", ignoreCase = true) ||
                name.contains("Fire", ignoreCase = true) ||
                name.contains("Mi Box", ignoreCase = true) ||
                name.contains("Google", ignoreCase = true) ||
                name.contains("Samsung", ignoreCase = true) ||
                name.contains("LG", ignoreCase = true)
            BluetoothTvCandidate(
                address = device.address,
                name = name,
                isPaired = true,
                isTvOrMediaDevice = isTv
            )
        }.sortedByDescending { it.isTvOrMediaDevice }
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery(
        onDeviceFound: (BluetoothTvCandidate) -> Unit,
        onDiscoveryFinished: () -> Unit
    ): Result<Unit> {
        val btAdapter = adapter
            ?: return Result.failure(IllegalStateException("Bluetooth hardware unavailable"))
        if (!btAdapter.isEnabled) {
            return Result.failure(IllegalStateException("Turn on Bluetooth first"))
        }
        if (!hasScanPermission() || !hasConnectPermission()) {
            return Result.failure(SecurityException("Bluetooth permission required"))
        }

        stopDiscovery()

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        val device = getParcelableDevice(intent) ?: return
                        val name = runCatching { device.name }.getOrNull().orEmpty()
                        if (name.isBlank()) return
                        val majorClass = runCatching { device.bluetoothClass?.majorDeviceClass }.getOrNull()
                        val isTv = majorClass == BluetoothClass.Device.Major.AUDIO_VIDEO ||
                            name.contains("TV", ignoreCase = true) ||
                            name.contains("BRAVIA", ignoreCase = true) ||
                            name.contains("Shield", ignoreCase = true) ||
                            name.contains("Chromecast", ignoreCase = true) ||
                            name.contains("Fire", ignoreCase = true)
                        val bonded = runCatching {
                            device.bondState == BluetoothDevice.BOND_BONDED
                        }.getOrDefault(false)
                        onDeviceFound(
                            BluetoothTvCandidate(
                                address = device.address,
                                name = name,
                                isPaired = bonded,
                                isTvOrMediaDevice = isTv
                            )
                        )
                    }

                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                        stopDiscovery()
                        onDiscoveryFinished()
                    }
                }
            }
        }

        discoveryReceiver = receiver
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        ContextCompat.registerReceiver(
            appContext,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )

        if (btAdapter.isDiscovering) {
            btAdapter.cancelDiscovery()
        }
        val started = btAdapter.startDiscovery()
        return if (started) Result.success(Unit)
        else {
            stopDiscovery()
            Result.failure(IllegalStateException("Unable to start Bluetooth scan"))
        }
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        runCatching {
            if (hasScanPermission() && adapter?.isDiscovering == true) {
                adapter?.cancelDiscovery()
            }
        }
        discoveryReceiver?.let { receiver ->
            runCatching { appContext.unregisterReceiver(receiver) }
        }
        discoveryReceiver = null
    }

    @SuppressLint("MissingPermission")
    suspend fun connect(
        bluetoothAddress: String,
        onStateChanged: (ConnectionState, String?) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isBluetoothSupported) {
            onStateChanged(ConnectionState.ERROR, "Bluetooth hardware not available")
            return@withContext Result.failure(IllegalStateException("Bluetooth unsupported"))
        }
        if (!isHidProfileSupported) {
            onStateChanged(ConnectionState.ERROR, "Bluetooth TV remote requires Android 9 or higher")
            return@withContext Result.failure(IllegalStateException("Requires Android 9+"))
        }
        if (!hasConnectPermission()) {
            onStateChanged(ConnectionState.PAIRING_REQUIRED, "Grant Nearby Devices permission")
            return@withContext Result.failure(SecurityException("Missing BLUETOOTH_CONNECT permission"))
        }
        val btAdapter = adapter
        if (btAdapter == null || !btAdapter.isEnabled) {
            onStateChanged(ConnectionState.DISCONNECTED, "Enable Bluetooth to connect")
            return@withContext Result.failure(IllegalStateException("Bluetooth is turned off"))
        }

        stopDiscovery()
        stateCallback = onStateChanged
        onStateChanged(ConnectionState.CONNECTING, "Initializing Bluetooth HID Remote…")

        val proxyResult = ensureHidRegistered()
        if (proxyResult.isFailure) {
            val msg = proxyResult.exceptionOrNull()?.localizedMessage ?: "HID registration failed"
            onStateChanged(ConnectionState.ERROR, msg)
            return@withContext proxyResult.map {}
        }

        val hid = proxyResult.getOrThrow()
        val targetDevice = runCatching { btAdapter.getRemoteDevice(bluetoothAddress) }.getOrNull()
        if (targetDevice == null) {
            onStateChanged(ConnectionState.ERROR, "Invalid Bluetooth address")
            return@withContext Result.failure(IllegalArgumentException("Invalid Bluetooth address"))
        }

        if (targetDevice.bondState != BluetoothDevice.BOND_BONDED) {
            onStateChanged(
                ConnectionState.PAIRING_REQUIRED,
                "Accept Bluetooth pairing on your Android TV"
            )
            val bonded = bondAndWait(targetDevice)
            if (!bonded) {
                onStateChanged(
                    ConnectionState.PAIRING_REQUIRED,
                    "Pair in Android TV Settings → Remotes & Accessories"
                )
                return@withContext Result.failure(IllegalStateException("Pairing not completed"))
            }
        }

        val connected = connectHidHost(hid, targetDevice)
        if (connected) {
            connectedHost = targetDevice
            onStateChanged(ConnectionState.CONNECTED, null)
            Result.success(Unit)
        } else {
            onStateChanged(
                ConnectionState.PAIRING_REQUIRED,
                "Select this phone on your Android TV Bluetooth screen"
            )
            Result.failure(IllegalStateException("Could not open Bluetooth HID link"))
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    @SuppressLint("MissingPermission")
    private suspend fun ensureHidRegistered(): Result<BluetoothHidDevice> {
        val btAdapter = adapter ?: return Result.failure(IllegalStateException("No Bluetooth adapter"))
        val existing = hidDeviceProxy
        if (existing != null && isAppRegistered) {
            return Result.success(existing)
        }

        val proxyDeferred = CompletableDeferred<BluetoothHidDevice?>()
        val regDeferred = CompletableDeferred<Boolean>()

        val serviceListener = object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                if (profile == BluetoothProfile.HID_DEVICE && proxy is BluetoothHidDevice) {
                    hidDeviceProxy = proxy
                    if (!proxyDeferred.isCompleted) proxyDeferred.complete(proxy)
                }
            }

            override fun onServiceDisconnected(profile: Int) {
                if (profile == BluetoothProfile.HID_DEVICE) {
                    hidDeviceProxy = null
                    isAppRegistered = false
                    connectedHost = null
                    stateCallback?.invoke(ConnectionState.DISCONNECTED, "Bluetooth HID disconnected")
                }
            }
        }

        if (existing == null) {
            val ok = btAdapter.getProfileProxy(appContext, serviceListener, BluetoothProfile.HID_DEVICE)
            if (!ok) {
                return Result.failure(IllegalStateException("Bluetooth HID profile unavailable on this phone"))
            }
        } else {
            proxyDeferred.complete(existing)
        }

        val hid = withTimeoutOrNull(3500L) { proxyDeferred.await() }
            ?: return Result.failure(IllegalStateException("Timed out acquiring Bluetooth HID proxy"))

        if (isAppRegistered) return Result.success(hid)

        val sdp = BluetoothHidDeviceAppSdpSettings(
            "TV Remote",
            "Android TV Bluetooth Remote",
            "TV Remote",
            BluetoothHidDevice.SUBCLASS1_COMBO,
            HID_REPORT_DESCRIPTOR
        )

        val callback = object : BluetoothHidDevice.Callback() {
            override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
                isAppRegistered = registered
                if (!regDeferred.isCompleted) regDeferred.complete(registered)
            }

            override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
                when (state) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        connectedHost = device
                        stateCallback?.invoke(ConnectionState.CONNECTED, null)
                    }
                    BluetoothProfile.STATE_CONNECTING -> {
                        stateCallback?.invoke(ConnectionState.CONNECTING, null)
                    }
                    BluetoothProfile.STATE_DISCONNECTED -> {
                        if (connectedHost?.address == device.address) {
                            connectedHost = null
                            stateCallback?.invoke(ConnectionState.DISCONNECTED, null)
                        }
                    }
                }
            }
        }

        val registerStarted = hid.registerApp(sdp, null, null, hidExecutor, callback)
        if (!registerStarted) {
            return Result.failure(IllegalStateException("Failed to register Bluetooth HID remote"))
        }

        val registered = withTimeoutOrNull(3500L) { regDeferred.await() } == true
        return if (registered) {
            Result.success(hid)
        } else {
            Result.failure(IllegalStateException("Bluetooth HID registration timed out"))
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun bondAndWait(device: BluetoothDevice): Boolean {
        val deferred = CompletableDeferred<Boolean>()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == BluetoothDevice.ACTION_BOND_STATE_CHANGED) {
                    val dev = getParcelableDevice(intent) ?: return
                    if (dev.address != device.address) return
                    when (intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.ERROR)) {
                        BluetoothDevice.BOND_BONDED -> if (!deferred.isCompleted) deferred.complete(true)
                        BluetoothDevice.BOND_NONE -> if (!deferred.isCompleted) deferred.complete(false)
                    }
                }
            }
        }
        bondReceiver = receiver
        ContextCompat.registerReceiver(
            appContext,
            receiver,
            IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED),
            ContextCompat.RECEIVER_EXPORTED
        )
        return try {
            device.createBond()
            withTimeoutOrNull(18000L) { deferred.await() } == true
        } finally {
            runCatching { appContext.unregisterReceiver(receiver) }
            bondReceiver = null
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    @SuppressLint("MissingPermission")
    private suspend fun connectHidHost(hid: BluetoothHidDevice, device: BluetoothDevice): Boolean {
        val currentState = hid.getConnectionState(device)
        if (currentState == BluetoothProfile.STATE_CONNECTED) return true

        val initiated = hid.connect(device)
        if (!initiated) return false

        repeat(20) {
            delay(200)
            if (hid.getConnectionState(device) == BluetoothProfile.STATE_CONNECTED) {
                return true
            }
        }
        return hid.getConnectionState(device) == BluetoothProfile.STATE_CONNECTED
    }

    @SuppressLint("MissingPermission")
    suspend fun sendCommand(command: RemoteCommand): Result<Unit> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return@withContext Result.failure(IllegalStateException("Requires Android 9+"))
        }
        val hid = hidDeviceProxy
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth HID not initialized"))
        val host = connectedHost
            ?: return@withContext Result.failure(IllegalStateException("Connect to your Bluetooth TV first"))
        if (!hasConnectPermission()) {
            return@withContext Result.failure(SecurityException("Missing BLUETOOTH_CONNECT permission"))
        }

        if (command == RemoteCommand.SCROLL_UP || command == RemoteCommand.SCROLL_DOWN) {
            val wheel: Byte = if (command == RemoteCommand.SCROLL_UP) 3 else (-3).toByte()
            val sent = hid.sendReport(host, REPORT_ID_MOUSE, byteArrayOf(0x00, 0x00, 0x00, wheel))
            return@withContext if (sent) Result.success(Unit)
            else Result.failure(IllegalStateException("Failed sending Bluetooth scroll"))
        }

        val keyCode = mapCommandToKeyboardHid(command)
        if (keyCode != null) {
            return@withContext sendKeyboardReport(hid, host, 0x00, keyCode)
        }

        val consumerUsage = mapCommandToConsumerUsage(command)
            ?: return@withContext Result.failure(UnsupportedOperationException("Unsupported BT command: $command"))
        sendConsumerReport(hid, host, consumerUsage)
    }

    @SuppressLint("MissingPermission")
    suspend fun sendText(text: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return@withContext Result.failure(IllegalStateException("Requires Android 9+"))
        }
        val hid = hidDeviceProxy
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth HID not initialized"))
        val host = connectedHost
            ?: return@withContext Result.failure(IllegalStateException("Connect to your Bluetooth TV first"))

        for (ch in text) {
            val (modifier, code) = charToHidKey(ch) ?: continue
            sendKeyboardReport(hid, host, modifier, code).getOrElse { return@withContext Result.failure(it) }
        }
        Result.success(Unit)
    }

    @SuppressLint("MissingPermission")
    suspend fun sendBackspace(): Result<Unit> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return@withContext Result.failure(IllegalStateException("Requires Android 9+"))
        }
        val hid = hidDeviceProxy
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth HID not initialized"))
        val host = connectedHost
            ?: return@withContext Result.failure(IllegalStateException("Connect to your Bluetooth TV first"))
        sendKeyboardReport(hid, host, 0x00, 0x2A)
    }

    @SuppressLint("MissingPermission")
    fun sendMouseDelta(dx: Float, dy: Float) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val hid = hidDeviceProxy ?: return
        val host = connectedHost ?: return
        if (!hasConnectPermission()) return
        val clampedX = dx.toInt().coerceIn(-127, 127).toByte()
        val clampedY = dy.toInt().coerceIn(-127, 127).toByte()
        hid.sendReport(host, REPORT_ID_MOUSE, byteArrayOf(0x00, clampedX, clampedY, 0x00))
    }

    @SuppressLint("MissingPermission")
    fun sendScrollWheel(steps: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val hid = hidDeviceProxy ?: return false
        val host = connectedHost ?: return false
        if (!hasConnectPermission()) return false
        val clampedWheel = steps.coerceIn(-12, 12).toByte()
        if (clampedWheel == 0.toByte()) return true
        return hid.sendReport(host, REPORT_ID_MOUSE, byteArrayOf(0x00, 0x00, 0x00, clampedWheel))
    }

    @SuppressLint("MissingPermission")
    fun sendMouseClick() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val hid = hidDeviceProxy ?: return
        val host = connectedHost ?: return
        if (!hasConnectPermission()) return
        hid.sendReport(host, REPORT_ID_MOUSE, byteArrayOf(0x01, 0x00, 0x00, 0x00))
        hid.sendReport(host, REPORT_ID_MOUSE, byteArrayOf(0x00, 0x00, 0x00, 0x00))
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        stopDiscovery()
        bondReceiver?.let { receiver ->
            runCatching { appContext.unregisterReceiver(receiver) }
        }
        bondReceiver = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && hasConnectPermission()) {
            val host = connectedHost
            if (host != null) {
                runCatching { hidDeviceProxy?.disconnect(host) }
            }
        }
        connectedHost = null
    }

    @RequiresApi(Build.VERSION_CODES.P)
    @SuppressLint("MissingPermission")
    private suspend fun sendKeyboardReport(
        hid: BluetoothHidDevice,
        host: BluetoothDevice,
        modifier: Int,
        keyCode: Int
    ): Result<Unit> = runCatching {
        val press = byteArrayOf(
            modifier.toByte(),
            0x00,
            keyCode.toByte(),
            0x00,
            0x00,
            0x00,
            0x00,
            0x00
        )
        val release = ByteArray(8)
        check(hid.sendReport(host, REPORT_ID_KEYBOARD, press)) {
            "Failed sending Bluetooth key report"
        }
        delay(25)
        hid.sendReport(host, REPORT_ID_KEYBOARD, release)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    @SuppressLint("MissingPermission")
    private suspend fun sendConsumerReport(
        hid: BluetoothHidDevice,
        host: BluetoothDevice,
        usage: Int
    ): Result<Unit> = runCatching {
        val low = (usage and 0xFF).toByte()
        val high = ((usage shr 8) and 0xFF).toByte()
        check(hid.sendReport(host, REPORT_ID_CONSUMER, byteArrayOf(low, high))) {
            "Failed sending Bluetooth consumer key"
        }
        delay(25)
        hid.sendReport(host, REPORT_ID_CONSUMER, byteArrayOf(0x00, 0x00))
    }

    @Suppress("DEPRECATION")
    private fun getParcelableDevice(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    private fun mapCommandToKeyboardHid(command: RemoteCommand): Int? = when (command) {
        RemoteCommand.DPAD_UP -> 0x52
        RemoteCommand.DPAD_DOWN -> 0x51
        RemoteCommand.DPAD_LEFT -> 0x50
        RemoteCommand.DPAD_RIGHT -> 0x4F
        RemoteCommand.DPAD_OK, RemoteCommand.ENTER -> 0x28
        RemoteCommand.NUM_1 -> 0x1E
        RemoteCommand.NUM_2 -> 0x1F
        RemoteCommand.NUM_3 -> 0x20
        RemoteCommand.NUM_4 -> 0x21
        RemoteCommand.NUM_5 -> 0x22
        RemoteCommand.NUM_6 -> 0x23
        RemoteCommand.NUM_7 -> 0x24
        RemoteCommand.NUM_8 -> 0x25
        RemoteCommand.NUM_9 -> 0x26
        RemoteCommand.NUM_0 -> 0x27
        RemoteCommand.DASH -> 0x2D
        else -> null
    }

    private fun mapCommandToConsumerUsage(command: RemoteCommand): Int? = when (command) {
        RemoteCommand.POWER -> 0x0030
        RemoteCommand.VOLUME_UP -> 0x00E9
        RemoteCommand.VOLUME_DOWN -> 0x00EA
        RemoteCommand.MUTE -> 0x00E2
        RemoteCommand.CHANNEL_UP -> 0x009C
        RemoteCommand.CHANNEL_DOWN -> 0x009D
        RemoteCommand.BACK -> 0x0224
        RemoteCommand.HOME -> 0x0223
        RemoteCommand.MENU -> 0x0040
        RemoteCommand.INFO -> 0x01BD
        RemoteCommand.INPUT_SOURCE,
        RemoteCommand.INPUT_HDMI_1,
        RemoteCommand.INPUT_HDMI_2,
        RemoteCommand.INPUT_HDMI_3,
        RemoteCommand.INPUT_TV -> 0x00B8
        RemoteCommand.PLAY_PAUSE -> 0x00CD
        RemoteCommand.FAST_FORWARD -> 0x00B3
        RemoteCommand.REWIND -> 0x00B4
        RemoteCommand.NEXT -> 0x00B5
        RemoteCommand.PREVIOUS -> 0x00B6
        RemoteCommand.SEARCH -> 0x0221
        else -> null
    }

    private fun charToHidKey(ch: Char): Pair<Int, Int>? {
        val shift = 0x02
        return when (ch) {
            in 'a'..'z' -> 0 to (0x04 + (ch - 'a'))
            in 'A'..'Z' -> shift to (0x04 + (ch - 'A'))
            '0' -> 0 to 0x27
            in '1'..'9' -> 0 to (0x1E + (ch - '1'))
            ' ' -> 0 to 0x2C
            '\n' -> 0 to 0x28
            '-' -> 0 to 0x2D
            '_' -> shift to 0x2D
            '=' -> 0 to 0x2E
            '+' -> shift to 0x2E
            '.' -> 0 to 0x37
            ',' -> 0 to 0x36
            '/' -> 0 to 0x38
            '?' -> shift to 0x38
            '@' -> shift to 0x1F
            '!' -> shift to 0x1E
            ':' -> shift to 0x33
            ';' -> 0 to 0x33
            '\'' -> 0 to 0x34
            '"' -> shift to 0x34
            else -> null
        }
    }

    companion object {
        private const val REPORT_ID_KEYBOARD = 1
        private const val REPORT_ID_CONSUMER = 2
        private const val REPORT_ID_MOUSE = 3

        private val HID_REPORT_DESCRIPTOR = byteArrayOf(
            // Report ID 1: Keyboard
            0x05.toByte(), 0x01.toByte(),
            0x09.toByte(), 0x06.toByte(),
            0xA1.toByte(), 0x01.toByte(),
            0x85.toByte(), REPORT_ID_KEYBOARD.toByte(),
            0x05.toByte(), 0x07.toByte(),
            0x19.toByte(), 0xE0.toByte(),
            0x29.toByte(), 0xE7.toByte(),
            0x15.toByte(), 0x00.toByte(),
            0x25.toByte(), 0x01.toByte(),
            0x75.toByte(), 0x01.toByte(),
            0x95.toByte(), 0x08.toByte(),
            0x81.toByte(), 0x02.toByte(),
            0x95.toByte(), 0x01.toByte(),
            0x75.toByte(), 0x08.toByte(),
            0x81.toByte(), 0x01.toByte(),
            0x95.toByte(), 0x06.toByte(),
            0x75.toByte(), 0x08.toByte(),
            0x15.toByte(), 0x00.toByte(),
            0x25.toByte(), 0x65.toByte(),
            0x05.toByte(), 0x07.toByte(),
            0x19.toByte(), 0x00.toByte(),
            0x29.toByte(), 0x65.toByte(),
            0x81.toByte(), 0x00.toByte(),
            0xC0.toByte(),

            // Report ID 2: Consumer Control (Media & TV Keys)
            0x05.toByte(), 0x0C.toByte(),
            0x09.toByte(), 0x01.toByte(),
            0xA1.toByte(), 0x01.toByte(),
            0x85.toByte(), REPORT_ID_CONSUMER.toByte(),
            0x19.toByte(), 0x00.toByte(),
            0x2A.toByte(), 0xFF.toByte(), 0x03.toByte(),
            0x15.toByte(), 0x00.toByte(),
            0x26.toByte(), 0xFF.toByte(), 0x03.toByte(),
            0x75.toByte(), 0x10.toByte(),
            0x95.toByte(), 0x01.toByte(),
            0x81.toByte(), 0x00.toByte(),
            0xC0.toByte(),

            // Report ID 3: Mouse / Touchpad
            0x05.toByte(), 0x01.toByte(),
            0x09.toByte(), 0x02.toByte(),
            0xA1.toByte(), 0x01.toByte(),
            0x85.toByte(), REPORT_ID_MOUSE.toByte(),
            0x09.toByte(), 0x01.toByte(),
            0xA1.toByte(), 0x00.toByte(),
            0x05.toByte(), 0x09.toByte(),
            0x19.toByte(), 0x01.toByte(),
            0x29.toByte(), 0x03.toByte(),
            0x15.toByte(), 0x00.toByte(),
            0x25.toByte(), 0x01.toByte(),
            0x95.toByte(), 0x03.toByte(),
            0x75.toByte(), 0x01.toByte(),
            0x81.toByte(), 0x02.toByte(),
            0x95.toByte(), 0x01.toByte(),
            0x75.toByte(), 0x05.toByte(),
            0x81.toByte(), 0x01.toByte(),
            0x05.toByte(), 0x01.toByte(),
            0x09.toByte(), 0x30.toByte(),
            0x09.toByte(), 0x31.toByte(),
            0x09.toByte(), 0x38.toByte(),
            0x15.toByte(), 0x81.toByte(),
            0x25.toByte(), 0x7F.toByte(),
            0x75.toByte(), 0x08.toByte(),
            0x95.toByte(), 0x03.toByte(),
            0x81.toByte(), 0x06.toByte(),
            0xC0.toByte(),
            0xC0.toByte()
        )
    }
}
