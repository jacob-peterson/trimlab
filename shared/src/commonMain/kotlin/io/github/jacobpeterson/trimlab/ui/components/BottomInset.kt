package io.github.jacobpeterson.trimlab.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val bottomInset: Dp
    @Composable get() = with(LocalDensity.current) { WindowInsets.safeDrawing.getBottom(this).toDp() }

internal val bottomControlsLift: Dp
    @Composable get() {
        val buttons = with(LocalDensity.current) { WindowInsets.tappableElement.getBottom(this).toDp() }
        return maxOf(buttons, minOf(bottomInset, 8.dp))
    }

@Composable
internal fun Modifier.bottomInsetPadding(): Modifier =
    windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
