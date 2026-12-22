package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.unit.toSize

internal actual fun Modifier.reservedFromBackGesture(margin: Float): Modifier =
    systemGestureExclusion {
        it.size
            .toSize()
            .toRect()
            .inflate(margin)
    }
