package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConnectionState
import com.example.model.TvDevice
import com.example.ui.theme.VibrantAmberTop
import com.example.ui.theme.VibrantCoralBottom
import com.example.ui.theme.VibrantCoralTop
import com.example.ui.theme.VibrantCyanBottom
import com.example.ui.theme.VibrantCyanTop
import com.example.ui.theme.VibrantMintTop
import com.example.ui.theme.VibrantVioletBottom

@Composable
fun RemoteHeaderPill(
    activeDevice: TvDevice?,
    connectionState: ConnectionState,
    lastCommandLabel: String?,
    hasIrEmitter: Boolean,
    onSelectDeviceClick: () -> Unit,
    onReconnectClick: () -> Unit,
    onPowerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor by animateColorAsState(
        targetValue = when (connectionState) {
            ConnectionState.CONNECTED, ConnectionState.IR_READY -> VibrantMintTop
            ConnectionState.CONNECTING, ConnectionState.PAIRING_REQUIRED -> VibrantAmberTop
            ConnectionState.ERROR -> VibrantCoralTop
            ConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "statusDotColor"
    )

    val pulse = rememberInfiniteTransition(label = "connPulse")
    val pulseAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "pulseAlpha"
    )
    val effectiveAlpha = if (connectionState == ConnectionState.CONNECTING ||
        connectionState == ConnectionState.PAIRING_REQUIRED
    ) pulseAlpha else 1f

    val statusText = when {
        activeDevice == null && hasIrEmitter -> stringResource(R.string.status_ir_ready)
        activeDevice == null -> stringResource(R.string.tap_to_connect)
        connectionState == ConnectionState.CONNECTED && activeDevice.brand.isBluetooth ->
            "${activeDevice.brand.transportLabel} • ${activeDevice.bluetoothAddress}"
        connectionState == ConnectionState.CONNECTED -> "${activeDevice.brand.transportLabel} • ${activeDevice.ipAddress}"
        connectionState == ConnectionState.IR_READY -> stringResource(R.string.status_ir_ready)
        connectionState == ConnectionState.CONNECTING -> stringResource(R.string.status_connecting)
        connectionState == ConnectionState.PAIRING_REQUIRED -> stringResource(R.string.status_pairing_required)
        connectionState == ConnectionState.ERROR -> stringResource(R.string.status_disconnected)
        else -> "${activeDevice.brand.displayName} • ${stringResource(R.string.status_disconnected)}"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    VibrantCyanTop.copy(alpha = 0.45f),
                    VibrantVioletBottom.copy(alpha = 0.35f)
                )
            )
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = onSelectDeviceClick,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .weight(1f)
                    .testTag("device_selector_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(VibrantCyanTop, VibrantCyanBottom)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tv,
                            contentDescription = null,
                            tint = Color(0xFF042029),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .alpha(effectiveAlpha)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = activeDevice?.name ?: stringResource(R.string.no_tv_selected),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (!lastCommandLabel.isNullOrBlank()) {
                                "$statusText  •  $lastCommandLabel"
                            } else {
                                statusText
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Switch TV",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            if (activeDevice != null && !activeDevice.brand.isIrOnly) {
                Tactile3DKey(
                    onClick = onReconnectClick,
                    topColor = Color(0xFF2E374C),
                    bottomColor = Color(0xFF1A202F),
                    lipColor = Color(0xFF0A0D14),
                    shape = CircleShape,
                    depth = 3.dp,
                    testTag = "reconnect_tv_button",
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reconnect TV",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
            }

            Tactile3DKey(
                onClick = onPowerClick,
                topColor = VibrantCoralTop,
                bottomColor = VibrantCoralBottom,
                lipColor = Color(0xFF7F1D1D),
                shape = CircleShape,
                depth = 3.dp,
                testTag = "power_button",
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = stringResource(R.string.cd_power),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
