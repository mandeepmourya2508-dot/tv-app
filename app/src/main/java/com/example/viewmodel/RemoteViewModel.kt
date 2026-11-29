package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FavoriteChannelEntity
import com.example.data.local.RemotePreferences
import com.example.data.repository.TvRepository
import com.example.model.BluetoothTvCandidate
import com.example.model.ConnectionState
import com.example.model.DiscoveredTv
import com.example.model.IrBrandProfile
import com.example.model.RemoteCommand
import com.example.model.RemoteControlMode
import com.example.model.TvAppShortcut
import com.example.model.TvBrand
import com.example.model.TvDevice
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BluetoothUiState(
    val isSupported: Boolean = false,
    val isEnabled: Boolean = false,
    val isHidSupported: Boolean = false,
    val hasPermission: Boolean = false,
    val isScanning: Boolean = false,
    val pairedDevices: List<BluetoothTvCandidate> = emptyList(),
    val discoveredDevices: List<BluetoothTvCandidate> = emptyList()
)

data class RemoteUiState(
    val savedDevices: List<TvDevice> = emptyList(),
    val activeDevice: TvDevice? = null,
    val discoveredTvs: List<DiscoveredTv> = emptyList(),
    val isWifiConnected: Boolean = false,
    val isScanning: Boolean = false,
    val hasScannedOnce: Boolean = false,
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val statusNote: String? = null,
    val controlMode: RemoteControlMode = RemoteControlMode.DPAD,
    val tvApps: List<TvAppShortcut> = emptyList(),
    val isLoadingApps: Boolean = false,
    val favoriteChannels: List<FavoriteChannelEntity> = emptyList(),
    val preferences: RemotePreferences = RemotePreferences(),
    val hasIrEmitter: Boolean = false,
    val lastCommandLabel: String? = null,
    val bluetoothState: BluetoothUiState = BluetoothUiState()
)

class RemoteViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TvRepository(application)

    private val _discoveredTvs = MutableStateFlow<List<DiscoveredTv>>(emptyList())
    private val _isWifiConnected = MutableStateFlow(repository.isWifiConnectedNow())
    private val _isScanning = MutableStateFlow(false)
    private val _hasScannedOnce = MutableStateFlow(false)
    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    private val _statusNote = MutableStateFlow<String?>(null)
    private val _controlMode = MutableStateFlow(RemoteControlMode.DPAD)
    private val _tvApps = MutableStateFlow<List<TvAppShortcut>>(repository.getStandardAppShortcuts())
    private val _isLoadingApps = MutableStateFlow(false)
    private val _lastCommandLabel = MutableStateFlow<String?>(null)
    private val _bluetoothState = MutableStateFlow(readInitialBluetoothState())

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private var scanJob: Job? = null
    private var lastAutoConnectedId: Long? = null

    private data class TransientState(
        val discovered: List<DiscoveredTv>,
        val isWifiConnected: Boolean,
        val isScanning: Boolean,
        val hasScannedOnce: Boolean,
        val connectionState: ConnectionState,
        val statusNote: String?,
        val controlMode: RemoteControlMode,
        val tvApps: List<TvAppShortcut>,
        val isLoadingApps: Boolean,
        val lastCommandLabel: String?,
        val bluetoothState: BluetoothUiState
    )

    private val transientFlow = combine(
        _discoveredTvs,
        _isWifiConnected,
        _isScanning,
        _hasScannedOnce,
        _connectionState
    ) { discovered, wifiConnected, scanning, scannedOnce, conn ->
        TransientState(
            discovered = discovered,
            isWifiConnected = wifiConnected,
            isScanning = scanning,
            hasScannedOnce = scannedOnce,
            connectionState = conn,
            statusNote = null,
            controlMode = RemoteControlMode.DPAD,
            tvApps = emptyList(),
            isLoadingApps = false,
            lastCommandLabel = null,
            bluetoothState = _bluetoothState.value
        )
    }.combine(_statusNote) { state, note ->
        state.copy(statusNote = note)
    }.combine(_controlMode) { state, mode ->
        state.copy(controlMode = mode)
    }.combine(_tvApps) { state, apps ->
        state.copy(tvApps = apps)
    }.combine(_isLoadingApps) { state, loadingApps ->
        state.copy(isLoadingApps = loadingApps)
    }.combine(_lastCommandLabel) { state, lastCmd ->
        state.copy(lastCommandLabel = lastCmd)
    }.combine(_bluetoothState) { state, bt ->
        state.copy(bluetoothState = bt)
    }

    val uiState: StateFlow<RemoteUiState> = combine(
        repository.savedDevices,
        repository.preferences,
        repository.favoriteChannels,
        transientFlow
    ) { devices, prefs, favorites, transient ->
        val active = devices.firstOrNull { it.id == prefs.activeDeviceId } ?: devices.firstOrNull()
        RemoteUiState(
            savedDevices = devices,
            activeDevice = active,
            discoveredTvs = transient.discovered,
            isWifiConnected = transient.isWifiConnected,
            isScanning = transient.isScanning,
            hasScannedOnce = transient.hasScannedOnce,
            connectionState = if (active == null && repository.hasIrEmitter) {
                ConnectionState.IR_READY
            } else {
                transient.connectionState
            },
            statusNote = transient.statusNote,
            controlMode = transient.controlMode,
            tvApps = transient.tvApps.ifEmpty { repository.getStandardAppShortcuts() },
            isLoadingApps = transient.isLoadingApps,
            favoriteChannels = favorites,
            preferences = prefs,
            hasIrEmitter = repository.hasIrEmitter,
            lastCommandLabel = transient.lastCommandLabel,
            bluetoothState = transient.bluetoothState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RemoteUiState(
            isWifiConnected = repository.isWifiConnectedNow(),
            tvApps = repository.getStandardAppShortcuts(),
            hasIrEmitter = repository.hasIrEmitter,
            bluetoothState = readInitialBluetoothState()
        )
    )

    init {
        viewModelScope.launch {
            uiState.collect { state ->
                val active = state.activeDevice
                if (active != null && active.id != lastAutoConnectedId) {
                    lastAutoConnectedId = active.id
                    connectDevice(active)
                }
            }
        }

        // Automatically run mDNS/NSD + SSDP discovery when Wi-Fi is connected or reconnects
        viewModelScope.launch {
            repository.observeWifiConnectivity()
                .distinctUntilChanged()
                .collect { wifiConnected ->
                    _isWifiConnected.value = wifiConnected
                    if (wifiConnected) {
                        startWifiScan()
                    } else {
                        scanJob?.cancel()
                        _isScanning.value = false
                    }
                }
        }
    }

    private fun readInitialBluetoothState(): BluetoothUiState {
        val hasPerm = repository.hasBluetoothConnectPermission && repository.hasBluetoothScanPermission
        return BluetoothUiState(
            isSupported = repository.isBluetoothSupported,
            isEnabled = repository.isBluetoothEnabled,
            isHidSupported = repository.isBluetoothHidSupported,
            hasPermission = hasPerm,
            pairedDevices = if (hasPerm) repository.getPairedBluetoothDevices() else emptyList()
        )
    }

    fun refreshBluetoothState() {
        val current = _bluetoothState.value
        val hasPerm = repository.hasBluetoothConnectPermission && repository.hasBluetoothScanPermission
        _bluetoothState.value = current.copy(
            isSupported = repository.isBluetoothSupported,
            isEnabled = repository.isBluetoothEnabled,
            isHidSupported = repository.isBluetoothHidSupported,
            hasPermission = hasPerm,
            pairedDevices = if (hasPerm) repository.getPairedBluetoothDevices() else emptyList()
        )
    }

    fun startBluetoothScan() {
        refreshBluetoothState()
        _bluetoothState.value = _bluetoothState.value.copy(
            isScanning = true,
            discoveredDevices = emptyList()
        )
        val result = repository.startBluetoothDiscovery(
            onFound = { candidate ->
                val current = _bluetoothState.value
                val merged = (current.discoveredDevices.filterNot { it.address == candidate.address } + candidate)
                    .sortedByDescending { it.isTvOrMediaDevice }
                _bluetoothState.value = current.copy(discoveredDevices = merged)
            },
            onFinished = {
                _bluetoothState.value = _bluetoothState.value.copy(
                    isScanning = false,
                    pairedDevices = repository.getPairedBluetoothDevices()
                )
            }
        )
        if (result.isFailure) {
            _bluetoothState.value = _bluetoothState.value.copy(isScanning = false)
            _snackbarMessages.tryEmit(
                result.exceptionOrNull()?.localizedMessage ?: "Bluetooth scan failed"
            )
        }
    }

    fun stopBluetoothScan() {
        repository.stopBluetoothDiscovery()
        _bluetoothState.value = _bluetoothState.value.copy(isScanning = false)
    }

    fun connectBluetoothTv(candidate: BluetoothTvCandidate) {
        viewModelScope.launch {
            val saved = repository.saveAndSelectDevice(
                TvDevice(
                    name = candidate.name,
                    ipAddress = candidate.address,
                    port = 0,
                    bluetoothAddress = candidate.address,
                    brand = TvBrand.BLUETOOTH_TV
                )
            )
            lastAutoConnectedId = saved.id
            connectDevice(saved)
        }
    }

    fun setControlMode(mode: RemoteControlMode) {
        _controlMode.value = mode
    }

    fun startWifiScan() {
        if (!repository.isWifiConnectedNow()) {
            _isWifiConnected.value = false
            _isScanning.value = false
            _snackbarMessages.tryEmit("Connect to a Wi-Fi network to scan for Smart TVs")
            return
        }
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _isWifiConnected.value = true
            _isScanning.value = true
            try {
                repository.scanWifiTvs().collect { list ->
                    _discoveredTvs.value = list
                }
            } catch (t: Throwable) {
                _snackbarMessages.tryEmit("Scan failed: ${t.localizedMessage ?: "Check Wi-Fi"}")
            } finally {
                _isScanning.value = false
                _hasScannedOnce.value = true
            }
        }
    }

    fun addDiscoveredTv(discovered: DiscoveredTv) {
        viewModelScope.launch {
            val saved = repository.saveAndSelectDevice(
                TvDevice(
                    name = discovered.name,
                    ipAddress = discovered.ipAddress,
                    port = discovered.port,
                    brand = discovered.brand,
                    modelName = discovered.modelName
                )
            )
            lastAutoConnectedId = saved.id
            connectDevice(saved)
        }
    }

    fun addManualTv(
        name: String,
        ipAddress: String,
        port: Int,
        macAddress: String,
        brand: TvBrand,
        pairingToken: String,
        enableIrFallback: Boolean
    ) {
        viewModelScope.launch {
            val resolvedName = name.trim().ifBlank { brand.displayName }
            val saved = repository.saveAndSelectDevice(
                TvDevice(
                    name = resolvedName,
                    ipAddress = ipAddress.trim(),
                    port = port,
                    macAddress = macAddress.trim(),
                    bluetoothAddress = if (brand == TvBrand.BLUETOOTH_TV) ipAddress.trim() else "",
                    brand = brand,
                    pairingToken = pairingToken.trim(),
                    isIrFallbackEnabled = enableIrFallback
                )
            )
            lastAutoConnectedId = saved.id
            connectDevice(saved)
        }
    }

    fun selectDevice(device: TvDevice) {
        viewModelScope.launch {
            repository.setActiveDeviceId(device.id)
            lastAutoConnectedId = device.id
            connectDevice(device)
        }
    }

    fun reconnectActiveDevice() {
        val active = uiState.value.activeDevice
        if (active != null) {
            connectDevice(active)
        } else {
            startWifiScan()
        }
    }

    private fun connectDevice(device: TvDevice) {
        viewModelScope.launch {
            repository.connectToDevice(
                device = device,
                onStateChanged = { state, note ->
                    _connectionState.value = state
                    _statusNote.value = note
                },
                onTokenUpdated = { id, token ->
                    viewModelScope.launch { repository.updatePairingToken(id, token) }
                }
            )
            if (device.brand == TvBrand.ROKU) {
                refreshTvApps(device)
            } else {
                _tvApps.value = repository.getStandardAppShortcuts()
            }
        }
    }

    fun deleteDevice(device: TvDevice) {
        viewModelScope.launch {
            if (uiState.value.activeDevice?.id == device.id) {
                repository.disconnect()
                _connectionState.value = ConnectionState.DISCONNECTED
                _statusNote.value = null
            }
            repository.deleteDevice(device.id)
        }
    }

    fun sendCommand(command: RemoteCommand, label: String? = null) {
        val state = uiState.value
        _lastCommandLabel.value = label ?: formatCommandLabel(command)
        viewModelScope.launch {
            val result = repository.sendCommand(
                device = state.activeDevice,
                command = command,
                irBrandProfile = state.preferences.irBrandProfile
            )
            if (result.isFailure) {
                val msg = result.exceptionOrNull()?.localizedMessage ?: "Command failed"
                _statusNote.value = msg
                _snackbarMessages.tryEmit(msg)
            }
        }
    }

    fun sendChannelDigits(digits: String) {
        viewModelScope.launch {
            val state = uiState.value
            for (ch in digits) {
                val cmd = when (ch) {
                    '0' -> RemoteCommand.NUM_0
                    '1' -> RemoteCommand.NUM_1
                    '2' -> RemoteCommand.NUM_2
                    '3' -> RemoteCommand.NUM_3
                    '4' -> RemoteCommand.NUM_4
                    '5' -> RemoteCommand.NUM_5
                    '6' -> RemoteCommand.NUM_6
                    '7' -> RemoteCommand.NUM_7
                    '8' -> RemoteCommand.NUM_8
                    '9' -> RemoteCommand.NUM_9
                    '-', '.' -> RemoteCommand.DASH
                    else -> null
                }
                if (cmd != null) {
                    repository.sendCommand(state.activeDevice, cmd, state.preferences.irBrandProfile)
                }
            }
            repository.sendCommand(state.activeDevice, RemoteCommand.ENTER, state.preferences.irBrandProfile)
        }
    }

    fun sendText(text: String) {
        val device = uiState.value.activeDevice
        if (device == null) {
            _snackbarMessages.tryEmit("Connect a Smart TV first to send text")
            return
        }
        viewModelScope.launch {
            val result = repository.sendText(device, text)
            if (result.isFailure) {
                _snackbarMessages.tryEmit(
                    result.exceptionOrNull()?.localizedMessage ?: "Text input unavailable"
                )
            }
        }
    }

    fun sendBackspace() {
        val device = uiState.value.activeDevice ?: return
        viewModelScope.launch {
            repository.sendBackspace(device)
        }
    }

    fun voiceSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val state = uiState.value
        _lastCommandLabel.value = "Voice: $clean"
        viewModelScope.launch {
            val result = repository.voiceSearch(
                device = state.activeDevice,
                query = clean,
                irBrandProfile = state.preferences.irBrandProfile
            )
            if (result.isSuccess) {
                _snackbarMessages.tryEmit("Searching TV for \"$clean\"")
            } else {
                _snackbarMessages.tryEmit(
                    result.exceptionOrNull()?.localizedMessage ?: "Voice search failed"
                )
            }
        }
    }

    suspend fun probeIpAddress(ip: String): DiscoveredTv? {
        return repository.probeIpAddress(ip)
    }

    fun sendPointerDelta(dx: Float, dy: Float) {
        repository.sendPointerDelta(uiState.value.activeDevice, dx, dy)
    }

    private var lastWheelCommandAtMs = 0L

    fun sendPointerClick() {
        val device = uiState.value.activeDevice
        if (device?.brand == TvBrand.LG_WEBOS || device?.brand == TvBrand.BLUETOOTH_TV) {
            repository.sendPointerClick(device)
        } else {
            sendCommand(RemoteCommand.DPAD_OK, "Select")
        }
    }

    fun sendScrollWheel(steps: Int) {
        if (steps == 0) return
        val state = uiState.value
        val device = state.activeDevice
        val isRealtimeWheel = device?.brand == TvBrand.BLUETOOTH_TV || device?.brand == TvBrand.LG_WEBOS
        val now = System.currentTimeMillis()
        if (!isRealtimeWheel && now - lastWheelCommandAtMs < 65L) {
            return
        }
        lastWheelCommandAtMs = now
        _lastCommandLabel.value = if (steps > 0) "Wheel ▲" else "Wheel ▼"
        viewModelScope.launch {
            val result = repository.sendScrollWheel(
                device = device,
                steps = steps,
                irBrandProfile = state.preferences.irBrandProfile
            )
            if (result.isFailure) {
                val msg = result.exceptionOrNull()?.localizedMessage ?: "Scroll failed"
                _statusNote.value = msg
            }
        }
    }

    fun refreshTvApps(device: TvDevice? = uiState.value.activeDevice) {
        if (device == null) return
        viewModelScope.launch {
            _isLoadingApps.value = true
            val result = repository.fetchTvApps(device)
            _isLoadingApps.value = false
            val fetched = result.getOrNull().orEmpty()
            if (fetched.isNotEmpty()) {
                _tvApps.value = fetched
            } else {
                _tvApps.value = repository.getStandardAppShortcuts()
            }
        }
    }

    fun launchApp(app: TvAppShortcut) {
        val device = uiState.value.activeDevice
        if (device == null) {
            _snackbarMessages.tryEmit("Connect a Wi-Fi Smart TV to launch apps")
            return
        }
        viewModelScope.launch {
            val result = repository.launchApp(device, app)
            if (result.isSuccess) {
                _snackbarMessages.tryEmit("Launching ${app.name} on ${device.name}")
            } else {
                _snackbarMessages.tryEmit(
                    result.exceptionOrNull()?.localizedMessage ?: "Unable to launch ${app.name}"
                )
            }
        }
    }

    fun wakeActiveTv() {
        val device = uiState.value.activeDevice
        if (device == null) {
            _snackbarMessages.tryEmit("Select a saved TV first")
            return
        }
        viewModelScope.launch {
            val wolResult = repository.wakeDevice(device)
            if (wolResult.isSuccess) {
                _snackbarMessages.tryEmit("Sent Wake-on-LAN packet to ${device.name}")
            } else {
                sendCommand(RemoteCommand.POWER, "Power")
            }
        }
    }

    fun addFavoriteChannel(label: String, channelNumber: String) {
        if (label.isBlank() || channelNumber.isBlank()) return
        viewModelScope.launch {
            repository.addFavoriteChannel(label.trim(), channelNumber.trim())
        }
    }

    fun deleteFavoriteChannel(id: Long) {
        viewModelScope.launch {
            repository.deleteFavoriteChannel(id)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHapticsEnabled(enabled) }
    }

    fun setHardwareVolumeKeysEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHardwareVolumeKeysEnabled(enabled) }
    }

    fun setTouchpadSensitivity(value: Float) {
        viewModelScope.launch { repository.setTouchpadSensitivity(value) }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { repository.setThemePreference(theme) }
    }

    fun setIrBrandProfile(profile: IrBrandProfile) {
        viewModelScope.launch { repository.setIrBrandProfile(profile) }
    }

    fun handleHardwareVolumeKey(isVolumeUp: Boolean): Boolean {
        val state = uiState.value
        if (!state.preferences.hardwareVolumeKeysEnabled) return false
        if (state.activeDevice == null && !state.hasIrEmitter) return false
        sendCommand(
            if (isVolumeUp) RemoteCommand.VOLUME_UP else RemoteCommand.VOLUME_DOWN,
            if (isVolumeUp) "Volume +" else "Volume -"
        )
        return true
    }

    private fun formatCommandLabel(command: RemoteCommand): String = when (command) {
        RemoteCommand.POWER -> "Power"
        RemoteCommand.VOLUME_UP -> "Vol +"
        RemoteCommand.VOLUME_DOWN -> "Vol -"
        RemoteCommand.MUTE -> "Mute"
        RemoteCommand.CHANNEL_UP -> "Ch +"
        RemoteCommand.CHANNEL_DOWN -> "Ch -"
        RemoteCommand.SCROLL_UP -> "Scroll ▲"
        RemoteCommand.SCROLL_DOWN -> "Scroll ▼"
        RemoteCommand.DPAD_UP -> "Up"
        RemoteCommand.DPAD_DOWN -> "Down"
        RemoteCommand.DPAD_LEFT -> "Left"
        RemoteCommand.DPAD_RIGHT -> "Right"
        RemoteCommand.DPAD_OK -> "OK"
        RemoteCommand.BACK -> "Back"
        RemoteCommand.HOME -> "Home"
        RemoteCommand.MENU -> "Menu"
        RemoteCommand.INFO -> "Info"
        RemoteCommand.INPUT_SOURCE -> "Source"
        RemoteCommand.INPUT_HDMI_1 -> "HDMI 1"
        RemoteCommand.INPUT_HDMI_2 -> "HDMI 2"
        RemoteCommand.INPUT_HDMI_3 -> "HDMI 3"
        RemoteCommand.INPUT_TV -> "Live TV"
        RemoteCommand.PLAY_PAUSE -> "Play / Pause"
        RemoteCommand.REWIND -> "Rewind"
        RemoteCommand.FAST_FORWARD -> "Forward"
        RemoteCommand.PREVIOUS -> "Previous"
        RemoteCommand.NEXT -> "Next"
        RemoteCommand.SEARCH -> "Search"
        RemoteCommand.ENTER -> "Enter"
        RemoteCommand.DASH -> "-"
        else -> command.name.removePrefix("NUM_")
    }

    override fun onCleared() {
        super.onCleared()
        repository.disconnect()
    }
}
