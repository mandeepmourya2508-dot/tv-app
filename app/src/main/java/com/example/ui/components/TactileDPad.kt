package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.RemoteCommand
import com.example.ui.theme.VibrantAmberBottom
import com.example.ui.theme.VibrantAmberTop
import com.example.ui.theme.VibrantCoralBottom
import com.example.ui.theme.VibrantCoralTop
import com.example.ui.theme.VibrantCyanBottom
import com.example.ui.theme.VibrantCyanTop
import com.example.ui.theme.VibrantSkyBottom
import com.example.ui.theme.VibrantSkyTop
import com.example.ui.theme.VibrantVioletBottom
import com.example.ui.theme.VibrantVioletTop

@Composable
fun TactileDPad(
    onCommand: (RemoteCommand) -> Unit,
    onOpenInputs: () -> Unit,
    hapticTap: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Upper Navigation Utility Row: Back & Home (Colorful 3D Pills)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            UtilityPillButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                label = stringResource(R.string.cd_back),
                testTag = "dpad_back_button",
                topColor = VibrantCoralTop.copy(alpha = 0.9f),
                bottomColor = VibrantCoralBottom,
                lipColor = Color(0xFF7F1D1D),
                contentColor = Color.White,
                onClick = {
                    hapticTap(false)
                    onCommand(RemoteCommand.BACK)
                }
            )
            UtilityPillButton(
                icon = Icons.Rounded.Home,
                label = stringResource(R.string.cd_home),
                testTag = "dpad_home_button",
                topColor = VibrantSkyTop,
                bottomColor = VibrantSkyBottom,
                lipColor = Color(0xFF1E3A8A),
                contentColor = Color.White,
                onClick = {
                    hapticTap(false)
                    onCommand(RemoteCommand.HOME)
                }
            )
        }

        // Sculpted 3D Circular 5-Way D-Pad Dish
        val bezelBrush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF283044),
                Color(0xFF161B26),
                Color(0xFF0E121A)
            )
        )

        Box(
            modifier = Modifier
                .size(234.dp)
                .shadow(14.dp, CircleShape)
                .clip(CircleShape)
                .background(bezelBrush)
                .border(
                    width = 2.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            VibrantCyanTop.copy(alpha = 0.5f),
                            VibrantVioletBottom.copy(alpha = 0.35f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            // Up
            DirectionPadButton(
                icon = Icons.Rounded.KeyboardArrowUp,
                contentDescription = stringResource(R.string.cd_dpad_up),
                testTag = "dpad_up_button",
                accentTint = VibrantCyanTop,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp),
                onClick = {
                    hapticTap(false)
                    onCommand(RemoteCommand.DPAD_UP)
                }
            )

            // Down
            DirectionPadButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.cd_dpad_down),
                testTag = "dpad_down_button",
                accentTint = VibrantCyanTop,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp),
                onClick = {
                    hapticTap(false)
                    onCommand(RemoteCommand.DPAD_DOWN)
                }
            )

            // Left
            DirectionPadButton(
                icon = Icons.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.cd_dpad_left),
                testTag = "dpad_left_button",
                accentTint = VibrantSkyTop,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp),
                onClick = {
                    hapticTap(false)
                    onCommand(RemoteCommand.DPAD_LEFT)
                }
            )

            // Right
            DirectionPadButton(
                icon = Icons.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.cd_dpad_right),
                testTag = "dpad_right_button",
                accentTint = VibrantSkyTop,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp),
                onClick = {
                    hapticTap(false)
                    onCommand(RemoteCommand.DPAD_RIGHT)
                }
            )

            // Center 3D Glowing OK Dome
            Tactile3DKey(
                onClick = {
                    hapticTap(true)
                    onCommand(RemoteCommand.DPAD_OK)
                },
                topColor = VibrantCyanTop,
                bottomColor = VibrantCyanBottom,
                lipColor = Color(0xFF0E7490),
                rimColor = Color.White.copy(alpha = 0.55f),
                shape = CircleShape,
                depth = 5.dp,
                testTag = "dpad_ok_button",
                modifier = Modifier.size(86.dp)
            ) {
                Text(
                    text = "OK",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF042029)
                )
            }
        }

        // Lower Navigation Utility Row: Menu & Source
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            UtilityPillButton(
                icon = Icons.Rounded.Menu,
                label = stringResource(R.string.cd_menu),
                testTag = "dpad_menu_button",
                topColor = VibrantVioletTop,
                bottomColor = VibrantVioletBottom,
                lipColor = Color(0xFF312E81),
                contentColor = Color.White,
                onClick = {
                    hapticTap(false)
                    onCommand(RemoteCommand.MENU)
                }
            )
            UtilityPillButton(
                icon = Icons.Rounded.Input,
                label = "Input",
                testTag = "dpad_input_button",
                topColor = VibrantAmberTop,
                bottomColor = VibrantAmberBottom,
                lipColor = Color(0xFF9A3412),
                contentColor = Color(0xFF1F1203),
                onClick = {
                    hapticTap(false)
                    onOpenInputs()
                }
            )
        }
    }
}

@Composable
private fun DirectionPadButton(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    accentTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    Tactile3DKey(
        onClick = onClick,
        topColor = Color(0xFF2D364B),
        bottomColor = Color(0xFF1B2130),
        lipColor = Color(0xFF0A0D14),
        rimColor = accentTint.copy(alpha = 0.45f),
        shape = CircleShape,
        depth = 4.dp,
        testTag = testTag,
        modifier = modifier.size(size)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(30.dp)
        )
    }
}

@Composable
fun UtilityPillButton(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    topColor: Color = Color(0xFF2D3548),
    bottomColor: Color = Color(0xFF1B2130),
    lipColor: Color = Color(0xFF0A0D14),
    contentColor: Color = Color.White
) {
    Tactile3DKey(
        onClick = onClick,
        topColor = topColor,
        bottomColor = bottomColor,
        lipColor = lipColor,
        shape = RoundedCornerShape(18.dp),
        depth = 4.dp,
        testTag = testTag,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor
            )
        }
    }
}
