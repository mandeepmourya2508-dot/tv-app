package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.RemoteCommand
import com.example.ui.theme.VibrantAmberBottom
import com.example.ui.theme.VibrantAmberTop
import com.example.ui.theme.VibrantCoralBottom
import com.example.ui.theme.VibrantCoralTop
import com.example.ui.theme.VibrantCyanBottom
import com.example.ui.theme.VibrantCyanTop
import com.example.ui.theme.VibrantMintBottom
import com.example.ui.theme.VibrantMintTop
import com.example.ui.theme.VibrantPinkBottom
import com.example.ui.theme.VibrantPinkTop
import com.example.ui.theme.VibrantSkyBottom
import com.example.ui.theme.VibrantSkyTop
import com.example.ui.theme.VibrantVioletBottom
import com.example.ui.theme.VibrantVioletTop

@Composable
fun RockerControlsDeck(
    onCommand: (RemoteCommand) -> Unit,
    onScrollWheel: (Int) -> Unit,
    onWheelClick: () -> Unit,
    onOpenKeyboard: () -> Unit,
    onSpeakToSearch: () -> Unit,
    hapticsEnabled: Boolean,
    hapticTap: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Primary Rockers + Center Action Cluster (Mute, Voice Mic, Keyboard, Info)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: 3D Violet Volume Rocker
            VerticalRockerPill(
                title = "VOL",
                upIcon = Icons.Rounded.Add,
                downIcon = Icons.Rounded.Remove,
                upDesc = stringResource(R.string.cd_vol_up),
                downDesc = stringResource(R.string.cd_vol_down),
                upTag = "volume_up_button",
                downTag = "volume_down_button",
                topColor = VibrantVioletTop,
                bottomColor = VibrantVioletBottom,
                lipColor = Color(0xFF312E81),
                contentColor = Color.White,
                onUp = {
                    hapticTap(false)
                    onCommand(RemoteCommand.VOLUME_UP)
                },
                onDown = {
                    hapticTap(false)
                    onCommand(RemoteCommand.VOLUME_DOWN)
                }
            )

            // Center Column: Speak-to-Search + Mute + Keyboard + Info
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Tactile3DKey(
                        onClick = {
                            hapticTap(true)
                            onCommand(RemoteCommand.MUTE)
                        },
                        topColor = VibrantCoralTop,
                        bottomColor = VibrantCoralBottom,
                        lipColor = Color(0xFF7F1D1D),
                        shape = CircleShape,
                        depth = 4.dp,
                        testTag = "mute_button",
                        modifier = Modifier.size(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = stringResource(R.string.cd_mute),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Glowing 3D Speak-to-Search Button
                    Tactile3DKey(
                        onClick = {
                            hapticTap(true)
                            onSpeakToSearch()
                        },
                        topColor = VibrantPinkTop,
                        bottomColor = VibrantPinkBottom,
                        lipColor = Color(0xFF581C87),
                        rimColor = Color.White.copy(alpha = 0.45f),
                        shape = CircleShape,
                        depth = 4.dp,
                        testTag = "voice_search_button",
                        modifier = Modifier.size(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.cd_voice_search),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Tactile3DKey(
                        onClick = {
                            hapticTap(false)
                            onOpenKeyboard()
                        },
                        topColor = VibrantSkyTop,
                        bottomColor = VibrantSkyBottom,
                        lipColor = Color(0xFF1E3A8A),
                        shape = CircleShape,
                        depth = 4.dp,
                        testTag = "keyboard_button",
                        modifier = Modifier.size(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Keyboard,
                            contentDescription = stringResource(R.string.cd_keyboard),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Tactile3DKey(
                        onClick = {
                            hapticTap(false)
                            onCommand(RemoteCommand.INFO)
                        },
                        topColor = Color(0xFF313B52),
                        bottomColor = Color(0xFF1D2333),
                        lipColor = Color(0xFF0A0D14),
                        shape = CircleShape,
                        depth = 4.dp,
                        testTag = "info_button",
                        modifier = Modifier.size(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = stringResource(R.string.cd_info),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Right: 3D Amber Channel Rocker
            VerticalRockerPill(
                title = "CH",
                upIcon = Icons.Rounded.KeyboardArrowUp,
                downIcon = Icons.Rounded.KeyboardArrowDown,
                upDesc = stringResource(R.string.cd_ch_up),
                downDesc = stringResource(R.string.cd_ch_down),
                upTag = "channel_up_button",
                downTag = "channel_down_button",
                topColor = VibrantAmberTop,
                bottomColor = VibrantAmberBottom,
                lipColor = Color(0xFF9A3412),
                contentColor = Color(0xFF1E1002),
                onUp = {
                    hapticTap(false)
                    onCommand(RemoteCommand.CHANNEL_UP)
                },
                onDown = {
                    hapticTap(false)
                    onCommand(RemoteCommand.CHANNEL_DOWN)
                }
            )
        }

        // Tactile 3D PC Mouse Scroll Wheel Dock + Search Key
        MouseWheelDeckBar(
            onScrollStep = onScrollWheel,
            onWheelClick = onWheelClick,
            hapticsEnabled = hapticsEnabled,
            hapticTap = hapticTap,
            trailingContent = {
                Tactile3DKey(
                    onClick = {
                        hapticTap(false)
                        onCommand(RemoteCommand.SEARCH)
                    },
                    topColor = Color(0xFF333B52),
                    bottomColor = Color(0xFF1D2333),
                    lipColor = Color(0xFF090C12),
                    shape = RoundedCornerShape(14.dp),
                    depth = 3.dp,
                    testTag = "search_button",
                    modifier = Modifier.size(width = 50.dp, height = 74.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        )

        // Media Playback Transport Strip (3D Mint Play/Pause)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TransportButton(
                    icon = Icons.Rounded.FastRewind,
                    contentDescription = stringResource(R.string.cd_rewind),
                    testTag = "media_rewind_button",
                    onClick = {
                        hapticTap(false)
                        onCommand(RemoteCommand.REWIND)
                    }
                )
                Tactile3DKey(
                    onClick = {
                        hapticTap(true)
                        onCommand(RemoteCommand.PLAY_PAUSE)
                    },
                    topColor = VibrantMintTop,
                    bottomColor = VibrantMintBottom,
                    lipColor = Color(0xFF065F46),
                    shape = RoundedCornerShape(16.dp),
                    depth = 4.dp,
                    testTag = "media_play_pause_button",
                    modifier = Modifier.size(width = 104.dp, height = 50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = Color(0xFF022C22),
                        modifier = Modifier.size(28.dp)
                    )
                }
                TransportButton(
                    icon = Icons.Rounded.FastForward,
                    contentDescription = stringResource(R.string.cd_fast_forward),
                    testTag = "media_forward_button",
                    onClick = {
                        hapticTap(false)
                        onCommand(RemoteCommand.FAST_FORWARD)
                    }
                )
            }
        }
    }
}

@Composable
private fun VerticalRockerPill(
    title: String,
    upIcon: ImageVector,
    downIcon: ImageVector,
    upDesc: String,
    downDesc: String,
    upTag: String,
    downTag: String,
    topColor: Color,
    bottomColor: Color,
    lipColor: Color,
    contentColor: Color,
    onUp: () -> Unit,
    onDown: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, topColor.copy(alpha = 0.45f)),
        modifier = Modifier.width(76.dp)
    ) {
        Column(
            modifier = Modifier.padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Tactile3DKey(
                onClick = onUp,
                topColor = topColor,
                bottomColor = bottomColor,
                lipColor = lipColor,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
                depth = 3.dp,
                testTag = upTag,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = upIcon,
                    contentDescription = upDesc,
                    tint = contentColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Tactile3DKey(
                onClick = onDown,
                topColor = topColor,
                bottomColor = bottomColor,
                lipColor = lipColor,
                shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
                depth = 3.dp,
                testTag = downTag,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = downIcon,
                    contentDescription = downDesc,
                    tint = contentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun TransportButton(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Tactile3DKey(
        onClick = onClick,
        topColor = Color(0xFF2E374C),
        bottomColor = Color(0xFF1A202F),
        lipColor = Color(0xFF0A0D14),
        shape = RoundedCornerShape(14.dp),
        depth = 3.dp,
        testTag = testTag,
        modifier = Modifier.size(width = 74.dp, height = 48.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
    }
}
