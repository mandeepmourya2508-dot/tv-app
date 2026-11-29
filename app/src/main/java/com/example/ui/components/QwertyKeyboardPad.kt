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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
fun QwertyKeyboardPad(
    tvName: String,
    onSendChar: (String) -> Unit,
    onBackspace: () -> Unit,
    onCommand: (RemoteCommand) -> Unit,
    onSpeakToSearch: () -> Unit,
    hapticTap: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var isUppercase by remember { mutableStateOf(false) }
    var typedPreview by remember { mutableStateOf("") }

    val row1 = remember { listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p") }
    val row2 = remember { listOf("a", "s", "d", "f", "g", "h", "j", "k", "l") }
    val row3 = remember { listOf("z", "x", "c", "v", "b", "n", "m") }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("az_keyboard_pad")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Live Typed Preview Bar + Voice Mic Shortcut
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (typedPreview.isEmpty()) "Tap A–Z keys to type on $tvName" else typedPreview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (typedPreview.isEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (typedPreview.isNotEmpty()) {
                        IconButton(
                            onClick = { typedPreview = "" },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("kbd_clear_preview")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear preview",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Tactile3DKey(
                        onClick = {
                            hapticTap(true)
                            onSpeakToSearch()
                        },
                        topColor = VibrantPinkTop,
                        bottomColor = VibrantPinkBottom,
                        lipColor = Color(0xFF581C87),
                        shape = RoundedCornerShape(12.dp),
                        depth = 3.dp,
                        testTag = "kbd_voice_mic_button",
                        modifier = Modifier.size(width = 48.dp, height = 44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Speak to Search",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Row 1: Q - P (Sky-tinted 3D keycaps)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                row1.forEach { key ->
                    val label = if (isUppercase) key.uppercase() else key
                    KeyboardLetterKey(
                        label = label,
                        topColor = Color(0xFF28374E),
                        bottomColor = Color(0xFF1A2334),
                        rimColor = VibrantSkyTop.copy(alpha = 0.45f),
                        testTag = "kbd_key_$key",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            hapticTap(false)
                            typedPreview += label
                            onSendChar(label)
                        }
                    )
                }
            }

            // Row 2: A - L (Violet-tinted 3D keycaps, slightly inset for true QWERTY ergonomics)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                row2.forEach { key ->
                    val label = if (isUppercase) key.uppercase() else key
                    KeyboardLetterKey(
                        label = label,
                        topColor = Color(0xFF2E2C4D),
                        bottomColor = Color(0xFF1D1C34),
                        rimColor = VibrantVioletTop.copy(alpha = 0.50f),
                        testTag = "kbd_key_$key",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            hapticTap(false)
                            typedPreview += label
                            onSendChar(label)
                        }
                    )
                }
            }

            // Row 3: Shift + Z - M + Backspace
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Tactile3DKey(
                    onClick = {
                        hapticTap(false)
                        isUppercase = !isUppercase
                    },
                    topColor = if (isUppercase) VibrantAmberTop else Color(0xFF333B4D),
                    bottomColor = if (isUppercase) VibrantAmberBottom else Color(0xFF202532),
                    lipColor = if (isUppercase) Color(0xFF9A3412) else Color(0xFF0B0E14),
                    shape = RoundedCornerShape(10.dp),
                    depth = 3.dp,
                    testTag = "kbd_shift_button",
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = "Shift / Caps",
                        tint = if (isUppercase) Color(0xFF1A1002) else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                row3.forEach { key ->
                    val label = if (isUppercase) key.uppercase() else key
                    KeyboardLetterKey(
                        label = label,
                        topColor = Color(0xFF233B42),
                        bottomColor = Color(0xFF16262C),
                        rimColor = VibrantMintTop.copy(alpha = 0.45f),
                        testTag = "kbd_key_$key",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            hapticTap(false)
                            typedPreview += label
                            onSendChar(label)
                        }
                    )
                }

                Tactile3DKey(
                    onClick = {
                        hapticTap(true)
                        if (typedPreview.isNotEmpty()) {
                            typedPreview = typedPreview.dropLast(1)
                        }
                        onBackspace()
                    },
                    topColor = VibrantCoralTop,
                    bottomColor = VibrantCoralBottom,
                    lipColor = Color(0xFF7F1D1D),
                    shape = RoundedCornerShape(10.dp),
                    depth = 3.dp,
                    testTag = "kbd_backspace_button",
                    modifier = Modifier
                        .weight(1.45f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Backspace",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Row 4: Search Icon + Spacebar + Dot + Enter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Tactile3DKey(
                    onClick = {
                        hapticTap(false)
                        onCommand(RemoteCommand.SEARCH)
                    },
                    topColor = VibrantVioletTop,
                    bottomColor = VibrantVioletBottom,
                    lipColor = Color(0xFF312E81),
                    shape = RoundedCornerShape(12.dp),
                    depth = 3.dp,
                    testTag = "kbd_tv_search_button",
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "TV Search",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Tactile3DKey(
                    onClick = {
                        hapticTap(false)
                        typedPreview += " "
                        onSendChar(" ")
                    },
                    topColor = Color(0xFF2D3546),
                    bottomColor = Color(0xFF1B202C),
                    lipColor = Color(0xFF0A0D12),
                    rimColor = VibrantSkyTop.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(12.dp),
                    depth = 3.dp,
                    testTag = "kbd_space_button",
                    modifier = Modifier
                        .weight(3.2f)
                        .height(48.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.SpaceBar,
                            contentDescription = "Space",
                            tint = Color(0xFFE2E8F0),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "SPACE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }

                Tactile3DKey(
                    onClick = {
                        hapticTap(false)
                        typedPreview += "."
                        onSendChar(".")
                    },
                    topColor = Color(0xFF2D3546),
                    bottomColor = Color(0xFF1B202C),
                    lipColor = Color(0xFF0A0D12),
                    shape = RoundedCornerShape(12.dp),
                    depth = 3.dp,
                    testTag = "kbd_dot_button",
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                ) {
                    Text(
                        text = ".",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Tactile3DKey(
                    onClick = {
                        hapticTap(true)
                        typedPreview = ""
                        onCommand(RemoteCommand.ENTER)
                    },
                    topColor = VibrantCyanTop,
                    bottomColor = VibrantCyanBottom,
                    lipColor = Color(0xFF0E7490),
                    shape = RoundedCornerShape(12.dp),
                    depth = 3.dp,
                    testTag = "kbd_enter_button",
                    modifier = Modifier
                        .weight(1.7f)
                        .height(48.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                            contentDescription = "Enter",
                            tint = Color(0xFF031F26),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "GO",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF031F26)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardLetterKey(
    label: String,
    topColor: Color,
    bottomColor: Color,
    rimColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Tactile3DKey(
        onClick = onClick,
        topColor = topColor,
        bottomColor = bottomColor,
        lipColor = Color(0xFF090C12),
        rimColor = rimColor,
        shape = RoundedCornerShape(10.dp),
        depth = 3.dp,
        testTag = testTag,
        modifier = modifier.height(48.dp)
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFF8FAFC)
        )
    }
}
