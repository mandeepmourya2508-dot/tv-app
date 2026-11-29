package com.example.data.repository

import android.content.Context
import com.example.data.discovery.TvDiscoveryManager
import com.example.data.local.FavoriteChannelEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.RemotePreferences
import com.example.data.local.TvDatabase
import com.example.data.local.TvDeviceEntity
import com.example.data.protocol.TvProtocolEngine
import com.example.model.BluetoothTvCandidate
import com.example.model.ConnectionState
import com.example.model.DiscoveredTv
import com.example.model.IrBrandProfile
import com.example.model.RemoteCommand
import com.example.model.TvAppShortcut
import com.example.model.TvBrand
import com.example.model.TvDevice
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TvRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dao = TvDatabase.getInstance(appContext).tvDeviceDao()
    private val prefsRepo = PreferencesRepository(appContext)
    private val discoveryManager = TvDiscoveryManager(appContext)
    private val protocolEngine = TvProtocolEngine(appContext)

    val savedDevices: Flow<List<TvDevice>> = dao.observeAllDevices().map { list ->
        list.map { it.toDomain() }
    }

    val favoriteChannels: Flow<List<FavoriteChannelEntity>> = dao.observeFavoriteChannels()

    val preferences: Flow<RemotePreferences> = prefsRepo.preferences

    val hasIrEmitter: Boolean
        get() = protocolEngine.hasIrEmitter

    val isBluetoothSupported: Boolean
        get() = protocolEngine.bluetoothClient.isBluetoothSupported

    val isBluetoothEnabled: Boolean
        get() = protocolEngine.bluetoothClient.isBluetoothEnabled

    val isBluetoothHidSupported: Boolean
        get() = protocolEngine.bluetoothClient.isHidProfileSupported

    val hasBluetoothConnectPermission: Boolean
        get() = protocolEngine.bluetoothClient.hasConnectPermission()

    val hasBluetoothScanPermission: Boolean
        get() = protocolEngine.bluetoothClient.hasScanPermission()

    fun getPairedBluetoothDevices(): List<BluetoothTvCandidate> =
        protocolEngine.bluetoothClient.getPairedCandidates()

    fun startBluetoothDiscovery(
        onFound: (BluetoothTvCandidate) -> Unit,
        onFinished: () -> Unit
    ): Result<Unit> = protocolEngine.bluetoothClient.startDiscovery(onFound, onFinished)

    fun stopBluetoothDiscovery() = protocolEngine.bluetoothClient.stopDiscovery()

    fun observeWifiConnectivity(): Flow<Boolean> = discoveryManager.observeWifiConnectivity()

    fun isWifiConnectedNow(): Boolean = discoveryManager.isWifiCurrentlyConnected()

    fun scanWifiTvs(): Flow<List<DiscoveredTv>> = discoveryManager.discoverTvs(durationMs = 7000L)

    suspend fun probeIpAddress(ip: String): DiscoveredTv? = discoveryManager.probeSingleIp(ip)

    suspend fun saveAndSelectDevice(device: TvDevice): TvDevice {
        val existing = if (device.brand == TvBrand.BLUETOOTH_TV && device.bluetoothAddress.isNotBlank()) {
            dao.findByBluetoothAddress(device.bluetoothAddress, device.brand.name)
        } else {
            dao.findByIpAndBrand(device.ipAddress, device.brand.name)
        }

        val id = if (existing != null && device.id == 0L) {
            val updated = existing.copy(
                name = device.name,
                port = device.port,
                macAddress = device.macAddress.ifBlank { existing.macAddress },
                bluetoothAddress = device.bluetoothAddress.ifBlank { existing.bluetoothAddress },
                modelName = device.modelName.ifBlank { existing.modelName },
                pairingToken = device.pairingToken.ifBlank { existing.pairingToken },
                isIrFallbackEnabled = device.isIrFallbackEnabled,
                lastConnectedAt = System.currentTimeMillis()
            )
            dao.updateDevice(updated)
            updated.id
        } else {
            dao.insertDevice(TvDeviceEntity.fromDomain(device.copy(lastConnectedAt = System.currentTimeMillis())))
        }
        prefsRepo.setActiveDeviceId(id)
        return dao.getDeviceById(id)?.toDomain() ?: device.copy(id = id)
    }

    suspend fun setActiveDeviceId(id: Long) {
        prefsRepo.setActiveDeviceId(id)
        dao.touchLastConnected(id, System.currentTimeMillis())
    }

    suspend fun updatePairingToken(deviceId: Long, token: String) {
        dao.updatePairingToken(deviceId, token)
    }

    suspend fun deleteDevice(deviceId: Long) {
        dao.deleteDeviceById(deviceId)
    }

    suspend fun connectToDevice(
        device: TvDevice,
        onStateChanged: (ConnectionState, String?) -> Unit,
        onTokenUpdated: (Long, String) -> Unit
    ): Result<Unit> {
        return protocolEngine.connect(device, onStateChanged, onTokenUpdated)
    }

    suspend fun sendCommand(
        device: TvDevice?,
        command: RemoteCommand,
        irBrandProfile: IrBrandProfile
    ): Result<Unit> {
        return protocolEngine.sendCommand(device, command, irBrandProfile)
    }

    suspend fun sendText(device: TvDevice, text: String): Result<Unit> {
        return protocolEngine.sendText(device, text)
    }

    suspend fun sendBackspace(device: TvDevice): Result<Unit> {
        return protocolEngine.sendBackspace(device)
    }

    suspend fun voiceSearch(
        device: TvDevice?,
        query: String,
        irBrandProfile: IrBrandProfile
    ): Result<Unit> {
        return protocolEngine.voiceSearch(device, query, irBrandProfile)
    }

    suspend fun fetchTvApps(device: TvDevice): Result<List<TvAppShortcut>> {
        return protocolEngine.fetchTvApps(device)
    }

    suspend fun launchApp(device: TvDevice, app: TvAppShortcut): Result<Unit> {
        return protocolEngine.launchApp(device, app)
    }

    suspend fun wakeDevice(device: TvDevice): Result<Unit> {
        return protocolEngine.wakeDevice(device)
    }

    fun sendPointerDelta(device: TvDevice?, dx: Float, dy: Float) {
        protocolEngine.sendPointerDelta(device, dx, dy)
    }

    fun sendPointerClick(device: TvDevice?) {
        protocolEngine.sendPointerClick(device)
    }

    suspend fun sendScrollWheel(
        device: TvDevice?,
        steps: Int,
        irBrandProfile: IrBrandProfile
    ): Result<Unit> {
        return protocolEngine.sendScrollWheel(device, steps, irBrandProfile)
    }

    suspend fun addFavoriteChannel(label: String, channelNumber: String) {
        dao.insertFavoriteChannel(FavoriteChannelEntity(label = label, channelNumber = channelNumber))
    }

    suspend fun deleteFavoriteChannel(id: Long) {
        dao.deleteFavoriteChannel(id)
    }

    suspend fun setHapticsEnabled(enabled: Boolean) = prefsRepo.setHapticsEnabled(enabled)
    suspend fun setHardwareVolumeKeysEnabled(enabled: Boolean) =
        prefsRepo.setHardwareVolumeKeysEnabled(enabled)
    suspend fun setTouchpadSensitivity(value: Float) = prefsRepo.setTouchpadSensitivity(value)
    suspend fun setThemePreference(theme: ThemePreference) = prefsRepo.setThemePreference(theme)
    suspend fun setIrBrandProfile(profile: IrBrandProfile) = prefsRepo.setIrBrandProfile(profile)

    fun disconnect() = protocolEngine.disconnect()

    fun getStandardAppShortcuts(): List<TvAppShortcut> = listOf(
        TvAppShortcut(
            id = "std_netflix",
            name = "Netflix",
            rokuAppId = "12",
            webOsAppId = "netflix",
            samsungAppId = "11101200001",
            category = "Movies & Series"
        ),
        TvAppShortcut(
            id = "std_youtube",
            name = "YouTube",
            rokuAppId = "837",
            webOsAppId = "youtube.leanback.v4",
            samsungAppId = "111299001912",
            category = "Video"
        ),
        TvAppShortcut(
            id = "std_prime",
            name = "Prime Video",
            rokuAppId = "13",
            webOsAppId = "amazon",
            samsungAppId = "3201512006785",
            category = "Movies & Series"
        ),
        TvAppShortcut(
            id = "std_disney",
            name = "Disney+",
            rokuAppId = "291097",
            webOsAppId = "com.disney.disneyplus-prod",
            samsungAppId = "3201901017640",
            category = "Movies & Series"
        ),
        TvAppShortcut(
            id = "std_spotify",
            name = "Spotify",
            rokuAppId = "22297",
            webOsAppId = "spotify-beehive",
            samsungAppId = "3201606009684",
            category = "Music"
        ),
        TvAppShortcut(
            id = "std_hulu",
            name = "Hulu",
            rokuAppId = "2285",
            webOsAppId = "hulu",
            samsungAppId = "3201601007625",
            category = "Live & TV"
        ),
        TvAppShortcut(
            id = "std_plex",
            name = "Plex",
            rokuAppId = "13535",
            webOsAppId = "cdp-30",
            samsungAppId = "3201512006963",
            category = "Media Server"
        ),
        TvAppShortcut(
            id = "std_appletv",
            name = "Apple TV",
            rokuAppId = "551012",
            webOsAppId = "com.apple.appletv",
            samsungAppId = "3201807016597",
            category = "Movies & Series"
        )
    )
}
