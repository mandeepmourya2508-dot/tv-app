package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.SettingsInputHdmi
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.DiscoveredTv
import com.example.model.RemoteCommand
import com.example.model.TvBrand
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyboardInputSheet(
    tvName: String,
    onSendText: (String) -> Unit,
    onBackspace: () -> Unit,
    onSubmitEnter: () -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Type on $tvName",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Send search queries, login emails, or URLs directly to your TV's active text field.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Search movies, shows, apps…") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (text.isNotBlank()) {
                                onSendText(text)
                                text = ""
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tv_keyboard_input")
                )

                IconButton(
                    onClick = onBackspace,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("tv_keyboard_backspace")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Backspace on TV"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onSubmitEnter()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("tv_keyboard_enter")
                ) {
                    Text("Press Enter")
                }

                Button(
                    onClick = {
                        if (text.isNotBlank()) {
                            onSendText(text)
                            text = ""
                        }
                    },
                    enabled = text.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("tv_keyboard_send")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Send Text")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InputSourceSheet(
    onSelectCommand: (RemoteCommand) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "TV Input Source",
                style = MaterialTheme.typography.titleLarge
            )

            val sources = listOf(
                Triple("Source Menu", Icons.Rounded.Hd, RemoteCommand.INPUT_SOURCE),
                Triple("HDMI 1", Icons.Rounded.SettingsInputHdmi, RemoteCommand.INPUT_HDMI_1),
                Triple("HDMI 2", Icons.Rounded.SettingsInputHdmi, RemoteCommand.INPUT_HDMI_2),
                Triple("HDMI 3", Icons.Rounded.SettingsInputHdmi, RemoteCommand.INPUT_HDMI_3),
                Triple("Live TV / Tuner", Icons.Rounded.LiveTv, RemoteCommand.INPUT_TV)
            )

            sources.forEach { (label, icon, cmd) ->
                InputSourceRow(
                    label = label,
                    icon = icon,
                    onClick = {
                        onSelectCommand(cmd)
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun InputSourceRow(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddTvDialog(
    hasIrEmitter: Boolean,
    onProbeIp: (suspend (String) -> DiscoveredTv?)? = null,
    onSave: (
        name: String,
        ip: String,
        port: Int,
        mac: String,
        brand: TvBrand,
        token: String,
        irFallback: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedBrand by remember { mutableStateOf(TvBrand.ROKU) }
    var name by remember { mutableStateOf("") }
    var ipAddress by remember { mutableStateOf("") }
    var portText by remember { mutableStateOf(TvBrand.ROKU.defaultPort.toString()) }
    var macAddress by remember { mutableStateOf("") }
    var pairingToken by remember { mutableStateOf("") }
    var irFallback by remember { mutableStateOf(false) }
    var ipError by remember { mutableStateOf<String?>(null) }
    var isProbing by remember { mutableStateOf(false) }
    var probeStatus by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Smart TV", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Select TV Platform",
                    style = MaterialTheme.typography.labelLarge
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TvBrand.entries.forEach { brand ->
                        FilterChip(
                            selected = selectedBrand == brand,
                            onClick = {
                                selectedBrand = brand
                                portText = brand.defaultPort.toString()
                            },
                            label = { Text(brand.displayName) }
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("TV Name (e.g. Living Room TV)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_tv_name_input")
                )

                if (selectedBrand.isBluetooth) {
                    OutlinedTextField(
                        value = ipAddress,
                        onValueChange = {
                            ipAddress = it
                            ipError = null
                        },
                        label = { Text("TV Bluetooth Address") },
                        placeholder = { Text("AA:BB:CC:DD:EE:FF") },
                        isError = ipError != null,
                        supportingText = ipError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_tv_bt_input")
                    )
                    Text(
                        text = "Tip: You can also scan and tap your paired Android TV directly in the Bluetooth TV section.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (!selectedBrand.isIrOnly) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ipAddress,
                            onValueChange = {
                                ipAddress = it
                                ipError = null
                                probeStatus = null
                            },
                            label = { Text("TV IP Address") },
                            placeholder = { Text("192.168.1.50") },
                            isError = ipError != null,
                            supportingText = ipError?.let { msg -> { Text(msg) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier
                                .weight(2f)
                                .testTag("add_tv_ip_input")
                        )

                        OutlinedTextField(
                            value = portText,
                            onValueChange = { portText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Port") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_tv_port_input")
                        )
                    }

                    if (onProbeIp != null) {
                        OutlinedButton(
                            onClick = {
                                val ip = ipAddress.trim()
                                if (ip.isBlank()) {
                                    ipError = "Enter your TV's IP first"
                                    return@OutlinedButton
                                }
                                scope.launch {
                                    isProbing = true
                                    probeStatus = null
                                    val found = onProbeIp(ip)
                                    isProbing = false
                                    if (found != null) {
                                        selectedBrand = found.brand
                                        portText = found.port.toString()
                                        if (name.isBlank()) name = found.name
                                        probeStatus = "Detected ${found.name} (${found.brand.displayName})"
                                    } else {
                                        probeStatus = "No TV responded at $ip — verify TV is on the same Wi-Fi"
                                    }
                                }
                            },
                            enabled = !isProbing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("probe_tv_ip_button")
                        ) {
                            if (isProbing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Probing TV…")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.WifiFind,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Auto-Detect TV from IP")
                            }
                        }

                        if (!probeStatus.isNullOrBlank()) {
                            Text(
                                text = probeStatus!!,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = macAddress,
                        onValueChange = { macAddress = it },
                        label = { Text("MAC Address (Optional, Wake-on-LAN)") },
                        placeholder = { Text("AA:BB:CC:DD:EE:FF") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (selectedBrand == TvBrand.SONY_BRAVIA) {
                        OutlinedTextField(
                            value = pairingToken,
                            onValueChange = { pairingToken = it },
                            label = { Text("Pre-Shared Key (PSK)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (hasIrEmitter) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Use IR Blaster if Wi-Fi fails",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = irFallback,
                                onCheckedChange = { irFallback = it }
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (hasIrEmitter) {
                            "Uses your phone's built-in IR emitter. Configure the TV brand profile in Devices & Preferences."
                        } else {
                            "No hardware IR blaster detected on this phone. Wi-Fi or Bluetooth control is recommended."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!selectedBrand.isIrOnly && ipAddress.isBlank()) {
                        ipError = if (selectedBrand.isBluetooth) "Enter TV Bluetooth MAC" else "Enter your TV's IP"
                        return@Button
                    }
                    val port = portText.toIntOrNull() ?: selectedBrand.defaultPort
                    onSave(
                        name,
                        if (selectedBrand.isIrOnly) "IR" else ipAddress,
                        port,
                        macAddress,
                        selectedBrand,
                        pairingToken,
                        irFallback
                    )
                },
                modifier = Modifier.testTag("confirm_add_tv_button")
            ) {
                Text("Save & Connect")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddFavoriteChannelDialog(
    onSave: (label: String, channelNumber: String) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember { mutableStateOf("") }
    var channel by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Favorite Channel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Channel Name (e.g. News, Sports)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = channel,
                    onValueChange = { channel = it },
                    label = { Text("Channel Number (e.g. 204 or 4-1)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (label.isNotBlank() && channel.isNotBlank()) {
                        onSave(label, channel)
                        onDismiss()
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
