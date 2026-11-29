package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.RemoteCommand
import com.example.ui.theme.VibrantCoralBottom
import com.example.ui.theme.VibrantCoralTop
import com.example.ui.theme.VibrantCyanBottom
import com.example.ui.theme.VibrantCyanTop
import com.example.ui.theme.VibrantSkyBottom
import com.example.ui.theme.VibrantSkyTop
import com.example.ui.theme.VibrantVioletTop
import kotlin.math.abs

@Composable
fun TouchpadSurface(
    sensitivity: Float,
    isPointerNative: Boolean,
    hapticsEnabled: Boolean,
    onCommand: (RemoteCommand) -> Unit,
    onScrollWheel: (Int) -> Unit,
    onPointerDelta: (Float, Float) -> Unit,
    onPointerClick: () -> Unit,
    hapticTap: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var fingerPos by remember { mutableStateOf<Offset?>(null) }
    var accX by remember { mutableFloatStateOf(0f) }
    var accY by remember { mutableFloatStateOf(0f) }
    var lastGestureLabel by remember { mutableStateOf("Swipe pad • Spin PC wheel to scroll") }

    val gridColor = VibrantCyanTop.copy(alpha = 0.25f)
    val glowColor = VibrantCyanTop

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 3D Glassy Touchpad Surface
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.Transparent,
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            VibrantCyanTop.copy(alpha = 0.65f),
                            VibrantVioletTop.copy(alpha = 0.35f)
                        )
                    )
                ),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .shadow(12.dp, RoundedCornerShape(26.dp))
                    .testTag("touchpad_surface")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF1D2434),
                                    Color(0xFF121621)
                                )
                            )
                        )
                        .pointerInput(sensitivity, isPointerNative) {
                            detectTapGestures(
                                onTap = { pos ->
                                    fingerPos = pos
                                    hapticTap(true)
                                    lastGestureLabel = "Select"
                                    onPointerClick()
                                }
                            )
                        }
                        .pointerInput(sensitivity, isPointerNative) {
                            val stepThreshold = (72f / sensitivity).coerceIn(28f, 130f)
                            detectDragGestures(
                                onDragStart = { offset ->
                                    fingerPos = offset
                                    accX = 0f
                                    accY = 0f
                                },
                                onDragEnd = {
                                    fingerPos = null
                                    accX = 0f
                                    accY = 0f
                                },
                                onDragCancel = {
                                    fingerPos = null
                                    accX = 0f
                                    accY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    fingerPos = change.position
                                    if (isPointerNative) {
                                        onPointerDelta(
                                            dragAmount.x * sensitivity,
                                            dragAmount.y * sensitivity
                                        )
                                    } else {
                                        accX += dragAmount.x
                                        accY += dragAmount.y
                                        if (abs(accX) > abs(accY) && abs(accX) >= stepThreshold) {
                                            val cmd = if (accX > 0) {
                                                lastGestureLabel = "Right"
                                                RemoteCommand.DPAD_RIGHT
                                            } else {
                                                lastGestureLabel = "Left"
                                                RemoteCommand.DPAD_LEFT
                                            }
                                            hapticTap(false)
                                            onCommand(cmd)
                                            accX = 0f
                                            accY = 0f
                                        } else if (abs(accY) >= abs(accX) && abs(accY) >= stepThreshold) {
                                            val cmd = if (accY > 0) {
                                                lastGestureLabel = "Down"
                                                RemoteCommand.DPAD_DOWN
                                            } else {
                                                lastGestureLabel = "Up"
                                                RemoteCommand.DPAD_UP
                                            }
                                            hapticTap(false)
                                            onCommand(cmd)
                                            accX = 0f
                                            accY = 0f
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val spacing = 24.dp.toPx()
                        val startX = spacing / 2f
                        val startY = spacing / 2f
                        var x = startX
                        while (x < size.width) {
                            var y = startY
                            while (y < size.height) {
                                drawCircle(
                                    color = gridColor,
                                    radius = 1.6.dp.toPx(),
                                    center = Offset(x, y)
                                )
                                y += spacing
                            }
                            x += spacing
                        }

                        fingerPos?.let { pos ->
                            drawCircle(
                                color = glowColor.copy(alpha = 0.24f),
                                radius = 42.dp.toPx(),
                                center = pos
                            )
                            drawCircle(
                                color = glowColor.copy(alpha = 0.85f),
                                radius = 9.dp.toPx(),
                                center = pos
                            )
                        }
                    }

                    Text(
                        text = lastGestureLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                    )
                }
            }

            // PC Mouse Scroll Wheel Column
            TallMouseScrollWheelPanel(
                onScrollStep = { steps ->
                    lastGestureLabel = if (steps > 0) "Mouse Wheel ▲" else "Mouse Wheel ▼"
                    onScrollWheel(steps)
                },
                onWheelClick = {
                    lastGestureLabel = "Wheel Click"
                    onPointerClick()
                },
                hapticsEnabled = hapticsEnabled,
                hapticTap = hapticTap,
                modifier = Modifier.fillMaxHeight()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            UtilityPillButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                label = stringResource(R.string.cd_back),
                testTag = "touchpad_back_button",
                topColor = VibrantCoralTop,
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
                testTag = "touchpad_home_button",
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
    }
}
