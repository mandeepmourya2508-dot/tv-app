package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Tactile 3D extruded keycap with realistic top specular rim, bottom 3D lip,
 * colorful gradient surface, and spring press-down animation.
 */
@Composable
fun Tactile3DKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    topColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    bottomColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    lipColor: Color = Color.Black.copy(alpha = 0.55f),
    rimColor: Color = Color.White.copy(alpha = 0.22f),
    shape: Shape = RoundedCornerShape(16.dp),
    depth: Dp = 4.dp,
    testTag: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val pressOffset by animateDpAsState(
        targetValue = if (pressed) depth else 0.dp,
        animationSpec = spring(stiffness = 900f),
        label = "keyPressOffset"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = 900f),
        label = "keyPressScale"
    )

    val taggedModifier = if (testTag != null) modifier.testTag(testTag) else modifier

    Box(
        modifier = taggedModifier
            .scale(scale)
            .padding(bottom = depth)
    ) {
        // 3D Extruded Bottom Lip / Shadow Base
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = depth)
                .shadow(elevation = if (pressed) 2.dp else 8.dp, shape = shape)
                .clip(shape)
                .background(lipColor)
        )

        // Elevated Interactive Keycap Face
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = pressOffset)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(topColor, bottomColor)
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(rimColor, Color.Black.copy(alpha = 0.25f))
                    ),
                    shape = shape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}
