package io.github.jacobpeterson.trimlab.ui.canvas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

internal data class Tweened<T>(
    val from: T,
    val to: T,
    val progress: Float,
)

@Composable
internal fun <T> rememberTweened(
    target: T,
    animate: Boolean,
    blend: (T, T, Float) -> T,
): Tweened<T> {
    var from by remember { mutableStateOf(target) }
    var to by remember { mutableStateOf(target) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(target, animate) {
        if (!animate || target == to) {
            from = target
            to = target
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        from = blend(from, to, progress.value)
        to = target
        progress.snapTo(0f)
        progress.animateTo(1f, tween(LAYOUT_CHANGE_MILLIS))
    }
    return if (animate) Tweened(from, to, progress.value) else Tweened(target, target, 1f)
}

private const val LAYOUT_CHANGE_MILLIS = 250
