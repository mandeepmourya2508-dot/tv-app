package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

@Composable
fun rememberRemoteHaptic(enabled: Boolean): (Boolean) -> Unit {
    val haptic = LocalHapticFeedback.current
    return { heavy ->
        if (enabled) {
            haptic.performHapticFeedback(
                if (heavy) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
        }
    }
}
