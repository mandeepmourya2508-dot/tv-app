package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VibrantCyanBottom
import com.example.ui.theme.VibrantCyanTop
import com.example.ui.theme.VibrantSkyBottom
import com.example.ui.theme.VibrantSkyTop
import com.example.ui.theme.VibrantVioletTop
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * Tactile 3D PC Mouse Scroll Wheel with cylindrical ridged tread rendering,
 * inertial flywheel decay physics, notch haptic ticks, and middle-wheel click.
 */
@Composable
fun MouseScrollWheelCylinder(
    onScrollStep: (Int) -> Unit,
    onWheelClick: () -> Unit,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    testTag: String = "pc_mouse_scroll_wheel"
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val stepPx = with(density) { 20.dp.toPx() }

    val wheelOffset = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var lastDirection by remember { mutableIntStateOf(0) } // +1 up, -1 down, 0 idle

    val glowIntensity by animateFloatAsState(
        targetValue = if (isDragging || wheelOffset.isRunning) 1f else 0.35f,
        label = "wheelGlow"
    )

    val wheelShape = RoundedCornerShape(18.dp)

    // Recessed mouse shell well
    Box(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0D14),
                        Color(0xFF141926),
                        Color(0xFF090B11)
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        VibrantCyanTop.copy(alpha = 0.5f * glowIntensity + 0.15f),
                        VibrantVioletTop.copy(alpha = 0.35f)
                    )
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .padding(6.dp)
    ) {
        // Spinning 3D Ridged Cylinder
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(wheelShape)
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.12f),
                    shape = wheelShape
                )
                .testTag(testTag)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onWheelClick()
                        }
                    )
                }
                .pointerInput(stepPx, hapticsEnabled) {
                    val decaySpec = exponentialDecay<Float>(frictionMultiplier = 2.6f)
                    var detentAcc = 0f
                    val velocityTracker = VelocityTracker()

                    detectVerticalDragGestures(
                        onDragStart = {
                            isDragging = true
                            detentAcc = 0f
                            velocityTracker.resetTracking()
                            scope.launch { wheelOffset.stop() }
                        },
                        onDragCancel = {
                            isDragging = false
                            lastDirection = 0
                        },
                        onDragEnd = {
                            isDragging = false
                            val velocityY = velocityTracker.calculateVelocity().y.coerceIn(-4500f, 4500f)
                            if (abs(velocityY) > 160f) {
                                var prevVal = wheelOffset.value
                                scope.launch {
                                    wheelOffset.animateDecay(velocityY, decaySpec) {
                                        val delta = value - prevVal
                                        prevVal = value
                                        detentAcc += delta
                                        while (detentAcc <= -stepPx) {
                                            detentAcc += stepPx
                                            lastDirection = 1
                                            if (hapticsEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            onScrollStep(1)
                                        }
                                        while (detentAcc >= stepPx) {
                                            detentAcc -= stepPx
                                            lastDirection = -1
                                            if (hapticsEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            onScrollStep(-1)
                                        }
                                    }
                                    lastDirection = 0
                                }
                            } else {
                                lastDirection = 0
                            }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            scope.launch {
                                wheelOffset.snapTo(wheelOffset.value + dragAmount)
                            }
                            detentAcc += dragAmount
                            while (detentAcc <= -stepPx) {
                                detentAcc += stepPx
                                lastDirection = 1
                                if (hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onScrollStep(1)
                            }
                            while (detentAcc >= stepPx) {
                                detentAcc -= stepPx
                                lastDirection = -1
                                if (hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onScrollStep(-1)
                            }
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val centerY = h / 2f
                val radius = h * 0.48f

                // Metallic Cylindrical Wheel Core Shading
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A0D14),
                            Color(0xFF21293A),
                            Color(0xFF39455E),
                            Color(0xFF21293A),
                            Color(0xFF0A0D14)
                        )
                    )
                )

                // Horizontal specular sheen across the rubber tire body
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.45f)
                        )
                    )
                )

                // Glowing LED side rails (like precision PC mouse scroll wheel)
                val railWidth = 3.5.dp.toPx()
                val railColorTop = VibrantCyanTop.copy(alpha = 0.75f * glowIntensity)
                val railColorBot = VibrantSkyBottom.copy(alpha = 0.65f * glowIntensity)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color.Transparent, railColorTop, railColorBot, Color.Transparent)),
                    topLeft = Offset(1.5.dp.toPx(), 4.dp.toPx()),
                    size = Size(railWidth, h - 8.dp.toPx()),
                    cornerRadius = CornerRadius(railWidth / 2f, railWidth / 2f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color.Transparent, railColorTop, railColorBot, Color.Transparent)),
                    topLeft = Offset(w - railWidth - 1.5.dp.toPx(), 4.dp.toPx()),
                    size = Size(railWidth, h - 8.dp.toPx()),
                    cornerRadius = CornerRadius(railWidth / 2f, railWidth / 2f)
                )

                // Cylindrical 3D Tread Notches with foreshortening
                val numNotches = 14
                val dTheta = (PI / numNotches).toFloat()
                val angleRaw = wheelOffset.value / radius.coerceAtLeast(1f)
                val phase = ((angleRaw % dTheta) + dTheta) % dTheta

                val ribInset = 8.dp.toPx()
                val ribWidth = (w - ribInset * 2f).coerceAtLeast(12f)

                var theta = -(PI.toFloat() / 2f) + phase
                while (theta <= (PI.toFloat() / 2f)) {
                    val y = centerY + radius * sin(theta)
                    val facing = cos(theta).coerceIn(0f, 1f)
                    if (facing > 0.08f) {
                        val notchHeight = (1.5.dp.toPx() + 3.2.dp.toPx() * facing)
                        val notchColor = lerp(
                            Color(0xFF141923),
                            if (facing > 0.78f) Color(0xFF7BE8F8) else Color(0xFF536380),
                            facing
                        ).copy(alpha = (0.35f + 0.65f * facing))

                        // Shadow groove beneath each rubberized ridge
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.65f * facing),
                            topLeft = Offset(ribInset, y - notchHeight / 2f + 1.8.dp.toPx()),
                            size = Size(ribWidth, notchHeight),
                            cornerRadius = CornerRadius(notchHeight / 2f, notchHeight / 2f)
                        )

                        // Raised 3D ridge
                        drawRoundRect(
                            color = notchColor,
                            topLeft = Offset(ribInset, y - notchHeight / 2f),
                            size = Size(ribWidth, notchHeight * 0.78f),
                            cornerRadius = CornerRadius(notchHeight / 2f, notchHeight / 2f)
                        )
                    }
                    theta += dTheta
                }

                // Directional glow indicator when actively scrolling up or down
                if (lastDirection > 0) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(VibrantCyanTop.copy(alpha = 0.35f), Color.Transparent),
                            startY = 0f,
                            endY = h * 0.35f
                        )
                    )
                } else if (lastDirection < 0) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, VibrantSkyTop.copy(alpha = 0.35f)),
                            startY = h * 0.65f,
                            endY = h
                        )
                    )
                }
            }
        }
    }
}

/**
 * Full-height vertical PC mouse wheel column (used alongside the Touchpad).
 */
@Composable
fun TallMouseScrollWheelPanel(
    onScrollStep: (Int) -> Unit,
    onWheelClick: () -> Unit,
    hapticsEnabled: Boolean,
    hapticTap: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.width(74.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Tactile3DKey(
            onClick = {
                hapticTap(false)
                onScrollStep(1)
            },
            topColor = VibrantCyanTop,
            bottomColor = VibrantCyanBottom,
            lipColor = Color(0xFF0E7490),
            shape = RoundedCornerShape(14.dp),
            depth = 3.dp,
            testTag = "touchpad_scroll_up_button",
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = "Scroll Up",
                tint = Color(0xFF031F26),
                modifier = Modifier.size(26.dp)
            )
        }

        MouseScrollWheelCylinder(
            onScrollStep = onScrollStep,
            onWheelClick = onWheelClick,
            hapticsEnabled = hapticsEnabled,
            testTag = "touchpad_mouse_wheel",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        Tactile3DKey(
            onClick = {
                hapticTap(false)
                onScrollStep(-1)
            },
            topColor = VibrantSkyTop,
            bottomColor = VibrantSkyBottom,
            lipColor = Color(0xFF1E3A8A),
            shape = RoundedCornerShape(14.dp),
            depth = 3.dp,
            testTag = "touchpad_scroll_down_button",
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Scroll Down",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

/**
 * Sleek PC Mouse Wheel Dock integrated into the main remote deck so users can
 * roll the wheel up/down or tap step arrows in any mode.
 */
@Composable
fun MouseWheelDeckBar(
    onScrollStep: (Int) -> Unit,
    onWheelClick: () -> Unit,
    hapticsEnabled: Boolean,
    hapticTap: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: @Composable (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    VibrantCyanTop.copy(alpha = 0.45f),
                    VibrantSkyTop.copy(alpha = 0.35f)
                )
            )
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Tactile3DKey(
                onClick = {
                    hapticTap(false)
                    onScrollStep(1)
                },
                topColor = VibrantCyanTop,
                bottomColor = VibrantCyanBottom,
                lipColor = Color(0xFF0E7490),
                shape = RoundedCornerShape(14.dp),
                depth = 3.dp,
                testTag = "scroll_up_button",
                modifier = Modifier.size(width = 52.dp, height = 74.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Scroll Up",
                        tint = Color(0xFF031F26),
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "UP",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF031F26)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MouseScrollWheelCylinder(
                    onScrollStep = onScrollStep,
                    onWheelClick = onWheelClick,
                    hapticsEnabled = hapticsEnabled,
                    testTag = "main_mouse_scroll_wheel",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                )
            }

            Tactile3DKey(
                onClick = {
                    hapticTap(false)
                    onScrollStep(-1)
                },
                topColor = VibrantSkyTop,
                bottomColor = VibrantSkyBottom,
                lipColor = Color(0xFF1E3A8A),
                shape = RoundedCornerShape(14.dp),
                depth = 3.dp,
                testTag = "scroll_down_button",
                modifier = Modifier.size(width = 52.dp, height = 74.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "DN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Scroll Down",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (trailingContent != null) {
                Spacer(Modifier.width(2.dp))
                trailingContent()
            }
        }
    }
}
