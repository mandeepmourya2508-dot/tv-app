package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConnectionState
import com.example.model.DiscoveredTv
import com.example.model.RemoteCommand
import com.example.model.RemoteControlMode
import com.example.model.TvBrand
import com.example.ui.components.AddFavoriteChannelDialog
import com.example.ui.components.InputSourceSheet
import com.example.ui.components.KeyboardInputSheet
import com.example.ui.components.NumpadGrid
import com.example.ui.components.QwertyKeyboardPad
import com.example.ui.components.RemoteHeaderPill
import com.example.ui.components.RockerControlsDeck
import com.example.ui.components.TactileDPad
import com.example.ui.components.TouchpadSurface
import com.example.ui.components.VoiceSearchSheet
import com.example.ui.components.rememberRemoteHaptic
import com.example.viewmodel.RemoteUiState

@Composable
fun RemoteScreen(
    uiState: RemoteUiState,
    onSelectMode: (RemoteControlMode) -> Unit,
    onSendCommand: (RemoteCommand) -> Unit,
    onSendChannelDigits: (String) -> Unit,
    onSendText: (String) -> Unit,
    onBackspace: () -> Unit,
    onVoiceSearch: (String) -> Unit,
    onScrollWheel: (Int) -> Unit,
    onPointerDelta: (Float, Float) -> Unit,
    onPointerClick: () -> Unit,
    onReconnect: () -> Unit,
    onScanWifi: () -> Unit,
    onConnectDiscoveredTv: (DiscoveredTv) -> Unit,
    onAddFavoriteChannel: (String, String) -> Unit,
    onNavigateToDevices: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticTap = rememberRemoteHaptic(uiState.preferences.hapticsEnabled)
    var showKeyboardSheet by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    var showInputSheet by remember { mutableStateOf(false) }
    var showAddFavDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Status & Device Pill
            RemoteHeaderPill(
                activeDevice = uiState.activeDevice,
                connectionState = uiState.connectionState,
                lastCommandLabel = uiState.lastCommandLabel,
                hasIrEmitter = uiState.hasIrEmitter,
                onSelectDeviceClick = onNavigateToDevices,
                onReconnectClick = onReconnect,
                onPowerClick = {
                    hapticTap(true)
                    onSendCommand(RemoteCommand.POWER)
                }
            )

            // Actionable Banner when no TV is paired & no IR blaster exists, or pairing is pending
            AnimatedVisibility(
                visible = (uiState.activeDevice == null && !uiState.hasIrEmitter) ||
                    uiState.connectionState == ConnectionState.PAIRING_REQUIRED
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        uiState.connectionState == ConnectionState.PAIRING_REQUIRED ->
                                            "Confirm on TV Screen"
                                        uiState.discoveredTvs.isNotEmpty() ->
                                            "Compatible TVs Found (${uiState.discoveredTvs.size})"
                                        uiState.isScanning ->
                                            "Scanning Wi-Fi & Subnet…"
                                        else -> "Connect Your Smart TV"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = uiState.statusNote ?: when {
                                        !uiState.isWifiConnected ->
                                            "Connect to Wi-Fi for automatic mDNS + LAN scan, or pair via Bluetooth."
                                        uiState.discoveredTvs.isNotEmpty() ->
                                            "Tap Connect below to control immediately."
                                        else ->
                                            "Tap Scan or open Devices to enter TV IP or pair via Bluetooth."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            if (uiState.activeDevice == null) {
                                Spacer(Modifier.width(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (uiState.isWifiConnected && !uiState.isScanning) {
                                        OutlinedButton(
                                            onClick = onScanWifi,
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("quick_scan_cta")
                                        ) {
                                            Text("Scan")
                                        }
                                    }
                                    Button(
                                        onClick = onNavigateToDevices,
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("pair_tv_cta")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WifiFind,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Devices")
                                    }
                                }
                            }
                        }

                        if (uiState.activeDevice == null && uiState.discoveredTvs.isNotEmpty()) {
                            uiState.discoveredTvs.take(3).forEach { discovered ->
                                Surface(
                                    onClick = { onConnectDiscoveredTv(discovered) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quick_connect_${discovered.uniqueKey}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = discovered.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${discovered.brand.displayName} • ${discovered.ipAddress} (${discovered.discoverySource})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "Connect",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Segmented Control Mode Switcher: D-Pad / Touch / A-Z / 123
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("remote_mode_switcher")
            ) {
                val modes = listOf(
                    Triple(RemoteControlMode.DPAD, stringResource(R.string.mode_dpad), Icons.Rounded.Gamepad),
                    Triple(RemoteControlMode.TOUCHPAD, stringResource(R.string.mode_touchpad), Icons.Rounded.TouchApp),
                    Triple(RemoteControlMode.KEYBOARD, stringResource(R.string.mode_keyboard), Icons.Rounded.Keyboard),
                    Triple(RemoteControlMode.NUMPAD, stringResource(R.string.mode_numpad), Icons.Rounded.Dialpad)
                )
                modes.forEachIndexed { index, (mode, label, icon) ->
                    SegmentedButton(
                        selected = uiState.controlMode == mode,
                        onClick = {
                            hapticTap(false)
                            onSelectMode(mode)
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("mode_tab_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Center Interactive Zone
            AnimatedContent(
                targetState = uiState.controlMode,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                label = "controlModeTransition"
            ) { mode ->
                when (mode) {
                    RemoteControlMode.DPAD -> TactileDPad(
                        onCommand = onSendCommand,
                        onOpenInputs = { showInputSheet = true },
                        hapticTap = hapticTap
                    )

                    RemoteControlMode.TOUCHPAD -> TouchpadSurface(
                        sensitivity = uiState.preferences.touchpadSensitivity,
                        isPointerNative = uiState.activeDevice?.brand == TvBrand.LG_WEBOS ||
                            uiState.activeDevice?.brand == TvBrand.BLUETOOTH_TV,
                        hapticsEnabled = uiState.preferences.hapticsEnabled,
                        onCommand = onSendCommand,
                        onScrollWheel = onScrollWheel,
                        onPointerDelta = onPointerDelta,
                        onPointerClick = onPointerClick,
                        hapticTap = hapticTap
                    )

                    RemoteControlMode.KEYBOARD -> QwertyKeyboardPad(
                        tvName = uiState.activeDevice?.name ?: "TV",
                        onSendChar = onSendText,
                        onBackspace = onBackspace,
                        onCommand = onSendCommand,
                        onSpeakToSearch = { showVoiceSheet = true },
                        hapticTap = hapticTap
                    )

                    RemoteControlMode.NUMPAD -> NumpadGrid(
                        favoriteChannels = uiState.favoriteChannels,
                        onCommand = onSendCommand,
                        onTuneFavorite = onSendChannelDigits,
                        onAddFavoriteClick = { showAddFavDialog = true },
                        hapticTap = hapticTap
                    )
                }
            }

            // Lower Ergonomic 3D Rocker, PC Mouse Scroll Wheel, Voice Search & Media Deck
            RockerControlsDeck(
                onCommand = onSendCommand,
                onScrollWheel = onScrollWheel,
                onWheelClick = onPointerClick,
                onOpenKeyboard = { showKeyboardSheet = true },
                onSpeakToSearch = { showVoiceSheet = true },
                hapticsEnabled = uiState.preferences.hapticsEnabled,
                hapticTap = hapticTap
            )

            Spacer(Modifier.height(8.dp))
        }
    }

    if (showKeyboardSheet) {
        KeyboardInputSheet(
            tvName = uiState.activeDevice?.name ?: "TV",
            onSendText = onSendText,
            onBackspace = onBackspace,
            onSubmitEnter = { onSendCommand(RemoteCommand.ENTER) },
            onDismiss = { showKeyboardSheet = false }
        )
    }

    if (showVoiceSheet) {
        VoiceSearchSheet(
            tvName = uiState.activeDevice?.name ?: "Smart TV",
            onSearchQuery = onVoiceSearch,
            onDismiss = { showVoiceSheet = false }
        )
    }

    if (showInputSheet) {
        InputSourceSheet(
            onSelectCommand = onSendCommand,
            onDismiss = { showInputSheet = false }
        )
    }

    if (showAddFavDialog) {
        AddFavoriteChannelDialog(
            onSave = onAddFavoriteChannel,
            onDismiss = { showAddFavDialog = false }
        )
    }
}
