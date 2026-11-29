package com.example.ui.screens

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BluetoothTvCandidate
import com.example.model.ConnectionState
import com.example.model.DiscoveredTv
import com.example.model.IrBrandProfile
import com.example.model.TvBrand
import com.example.model.TvDevice
import com.example.ui.components.AddTvDialog
import com.example.ui.theme.ThemePreference
import com.example.viewmodel.RemoteUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DevicesScreen(
    uiState: RemoteUiState,
    onStartScan: () -> Unit,
    onAddDiscoveredTv: (DiscoveredTv) -> Unit,
    onProbeIp: suspend (String) -> DiscoveredTv?,
    onAddManualTv: (
        name: String,
        ip: String,
        port: Int,
        mac: String,
        brand: TvBrand,
        token: String,
        irFallback: Boolean
    ) -> Unit,
    onSelectDevice: (TvDevice) -> Unit,
    onWakeDevice: () -> Unit,
    onDeleteDevice: (TvDevice) -> Unit,
    onStartBluetoothScan: () -> Unit,
    onConnectBluetoothTv: (BluetoothTvCandidate) -> Unit,
    onRefreshBluetooth: () -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onHardwareVolumeChange: (Boolean) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onThemeChange: (ThemePreference) -> Unit,
    onIrBrandChange: (IrBrandProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }

    val requiredBtPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    var pendingActionAfterPerm by remember { mutableStateOf<(() -> Unit)?>(null) }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        onRefreshBluetooth()
        if (results.values.all { it }) {
            pendingActionAfterPerm?.invoke()
        }
        pendingActionAfterPerm = null
    }

    val btEnableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshBluetooth()
    }

    val btDiscoverableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshBluetooth()
    }

    fun ensureBtPermissionsAndRun(action: () -> Unit) {
        if (uiState.bluetoothState.hasPermission) {
            action()
        } else {
            pendingActionAfterPerm = action
            btPermissionLauncher.launch(requiredBtPermissions)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Wi-Fi Discovery Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_tv_hero),
                                contentDescription = "Smart TV wireless connection illustration",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = "Smart TV Discovery (mDNS + LAN Scan)",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (uiState.isWifiConnected) {
                                        "Wi-Fi connected • Scanning mDNS, SSDP & local IP subnet"
                                    } else {
                                        "Wi-Fi disconnected • Connect to Wi-Fi to auto-discover TVs"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onStartScan,
                                enabled = !uiState.isScanning && uiState.isWifiConnected,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("scan_wifi_tvs_button")
                            ) {
                                if (uiState.isScanning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.scanning_wifi))
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.WifiFind,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.scan_wifi_tvs))
                                }
                            }

                            OutlinedButton(
                                onClick = { showAddDialog = true },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("add_tv_manual_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Add TV")
                            }
                        }
                    }
                }
            }

            // Bluetooth Android TV Control Card
            item {
                val bt = uiState.bluetoothState
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bluetooth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Bluetooth Android TV (HID)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = when {
                                        !bt.isSupported -> "Bluetooth adapter not detected on this device"
                                        !bt.isHidSupported -> "Bluetooth HID remote requires Android 9 or newer"
                                        !bt.hasPermission -> "Grant Nearby Devices permission to pair & control Android TV over Bluetooth"
                                        !bt.isEnabled -> "Turn on Bluetooth to discover and control Android TV"
                                        else -> "Controls Android TV / Google TV directly over Bluetooth (D-Pad, Touchpad, Keyboard, Volume)"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (bt.isSupported && bt.isHidSupported) {
                            if (!bt.hasPermission) {
                                Button(
                                    onClick = { btPermissionLauncher.launch(requiredBtPermissions) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("grant_bluetooth_permission_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bluetooth,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Allow Bluetooth Access")
                                }
                            } else if (!bt.isEnabled) {
                                Button(
                                    onClick = {
                                        btEnableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("enable_bluetooth_button")
                                ) {
                                    Text("Turn On Bluetooth")
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { ensureBtPermissionsAndRun(onStartBluetoothScan) },
                                        enabled = !bt.isScanning,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("scan_bluetooth_tv_button")
                                    ) {
                                        if (bt.isScanning) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Scanning…")
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.BluetoothSearching,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Scan BT")
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                                                putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 180)
                                            }
                                            btDiscoverableLauncher.launch(intent)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("bluetooth_discoverable_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Pair from TV")
                                    }
                                }

                                val allCandidates = (bt.pairedDevices + bt.discoveredDevices)
                                    .distinctBy { it.address }
                                if (allCandidates.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        allCandidates.forEach { candidate ->
                                            BluetoothCandidateRow(
                                                candidate = candidate,
                                                onConnect = {
                                                    ensureBtPermissionsAndRun {
                                                        onConnectBluetoothTv(candidate)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Discovered Wi-Fi TVs Section
            if (uiState.discoveredTvs.isNotEmpty() || uiState.hasScannedOnce) {
                item {
                    Text(
                        text = "Found on Wi-Fi (${uiState.discoveredTvs.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (uiState.discoveredTvs.isEmpty() && !uiState.isScanning) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "No Smart TVs responded on local Wi-Fi",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Make sure your TV is powered on, on the same Wi-Fi network, and Network Control / External Control is enabled — or pair via Bluetooth TV above.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(uiState.discoveredTvs, key = { it.uniqueKey }) { discovered ->
                        DiscoveredTvRow(
                            tv = discovered,
                            onConnect = { onAddDiscoveredTv(discovered) }
                        )
                    }
                }
            }

            // Saved TVs Section
            item {
                Text(
                    text = "Saved TVs (${uiState.savedDevices.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (uiState.savedDevices.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tv,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "No saved TVs yet. Scan Wi-Fi or Bluetooth above, or tap \"Add TV\" to configure Roku, Samsung, LG webOS, Sony Bravia, or Bluetooth HID.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(uiState.savedDevices, key = { it.id }) { device ->
                    val isActive = uiState.activeDevice?.id == device.id
                    SavedTvRow(
                        device = device,
                        isActive = isActive,
                        connectionState = if (isActive) uiState.connectionState else ConnectionState.DISCONNECTED,
                        onSelect = {
                            if (device.brand.isBluetooth) {
                                ensureBtPermissionsAndRun { onSelectDevice(device) }
                            } else {
                                onSelectDevice(device)
                            }
                        },
                        onWake = onWakeDevice,
                        onDelete = { onDeleteDevice(device) }
                    )
                }
            }

            // Hardware IR Blaster Status & Brand Profile
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.SettingsRemote,
                                contentDescription = null,
                                tint = if (uiState.hasIrEmitter) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (uiState.hasIrEmitter) {
                                        stringResource(R.string.status_ir_ready)
                                    } else {
                                        stringResource(R.string.status_ir_unavailable)
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (uiState.hasIrEmitter) {
                                        "Built-in infrared emitter detected. Select your TV brand profile below."
                                    } else {
                                        "No physical IR emitter on this device — use Wi-Fi or Bluetooth control."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (uiState.hasIrEmitter) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IrBrandProfile.entries.forEach { profile ->
                                    FilterChip(
                                        selected = uiState.preferences.irBrandProfile == profile,
                                        onClick = { onIrBrandChange(profile) },
                                        label = { Text(profile.displayName) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Preferences Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.titleLarge
                        )

                        PreferenceToggleRow(
                            title = stringResource(R.string.pref_haptics),
                            subtitle = stringResource(R.string.pref_haptics_desc),
                            checked = uiState.preferences.hapticsEnabled,
                            testTag = "pref_haptics_switch",
                            onCheckedChange = onHapticsChange
                        )

                        PreferenceToggleRow(
                            title = stringResource(R.string.pref_hw_volume),
                            subtitle = stringResource(R.string.pref_hw_volume_desc),
                            checked = uiState.preferences.hardwareVolumeKeysEnabled,
                            testTag = "pref_hw_volume_switch",
                            onCheckedChange = onHardwareVolumeChange
                        )

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.pref_sensitivity),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${(uiState.preferences.touchpadSensitivity * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = uiState.preferences.touchpadSensitivity,
                                onValueChange = onSensitivityChange,
                                valueRange = 0.5f..2.0f
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.pref_theme),
                                style = MaterialTheme.typography.titleMedium
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemePreference.entries.forEach { theme ->
                                    FilterChip(
                                        selected = uiState.preferences.themePreference == theme,
                                        onClick = { onThemeChange(theme) },
                                        label = { Text(theme.label) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddTvDialog(
            hasIrEmitter = uiState.hasIrEmitter,
            onProbeIp = onProbeIp,
            onSave = { name, ip, port, mac, brand, token, irFallback ->
                onAddManualTv(name, ip, port, mac, brand, token, irFallback)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
private fun BluetoothCandidateRow(
    candidate: BluetoothTvCandidate,
    onConnect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (candidate.isTvOrMediaDevice) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (candidate.isTvOrMediaDevice) Icons.Rounded.Tv else Icons.Rounded.Bluetooth,
                contentDescription = null,
                tint = if (candidate.isTvOrMediaDevice) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = candidate.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${candidate.address} • ${if (candidate.isPaired) "Paired" else "Nearby"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onConnect,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("bt_connect_${candidate.address}")
            ) {
                Text("Connect")
            }
        }
    }
}

@Composable
private fun DiscoveredTvRow(
    tv: DiscoveredTv,
    onConnect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tv,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tv.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val details = buildString {
                    append(tv.brand.displayName)
                    if (tv.modelName.isNotBlank()) append(" (${tv.modelName})")
                    append(" • ${tv.ipAddress}:${tv.port}")
                }
                Text(
                    text = details,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sourceLine = if (tv.serviceType.isNotBlank()) {
                    "${tv.discoverySource} • ${tv.serviceType}"
                } else {
                    tv.discoverySource
                }
                Text(
                    text = sourceLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onConnect,
                modifier = Modifier.height(48.dp)
            ) {
                Text(stringResource(R.string.connect))
            }
        }
    }
}

@Composable
private fun SavedTvRow(
    device: TvDevice,
    isActive: Boolean,
    connectionState: ConnectionState,
    onSelect: () -> Unit,
    onWake: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_tv_card_${device.id}")
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isActive) Icons.Rounded.CheckCircle else if (device.brand.isBluetooth) Icons.Rounded.Bluetooth else Icons.Rounded.Tv,
                contentDescription = null,
                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val endpoint = when {
                    device.brand.isIrOnly -> device.brand.transportLabel
                    device.brand.isBluetooth -> "${device.brand.transportLabel} • ${device.bluetoothAddress}"
                    else -> "${device.brand.displayName} • ${device.ipAddress}:${device.port}"
                }
                Text(
                    text = if (isActive) "$endpoint (${connectionState.name.lowercase()})" else endpoint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isActive && device.macAddress.isNotBlank()) {
                IconButton(
                    onClick = onWake,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = stringResource(R.string.wake_tv),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.forget_tv),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
