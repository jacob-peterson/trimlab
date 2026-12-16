package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Handle
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.Viewport
import kotlin.math.abs

/**
 * [state]'s wall, with its handles dragged by touch. A drag starts on a
 * handle's line across the wall and moves the handle as far as the finger
 * moves, sent as [onIntent] for the editor to snap. Landing on a guide draws
 * its line and gives a light haptic tick.
 */
@Composable
fun EditableWall(state: EditorState, onIntent: (EditorIntent) -> Unit, modifier: Modifier = Modifier) {
    val scene by rememberUpdatedState(state.scene)
    val send by rememberUpdatedState(onIntent)
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(state.activeGuide) {
        if (state.activeGuide != null) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    WallCanvas(
        scene = state.scene,
        units = state.design.units,
        modifier = modifier.pointerInput(Unit) { dragHandles({ scene }, { send(it) }) },
        guide = state.activeGuide,
    )
}

private suspend fun PointerInputScope.dragHandles(scene: () -> Scene, send: (EditorIntent) -> Unit) = awaitEachGesture {
    val down = awaitFirstDown()
    val current = scene()
    val viewport = fitViewport(current.bounds, size.width.toFloat(), size.height.toFloat(), WallPadding.toPx())
        ?: return@awaitEachGesture
    val reach = HandleReach.toPx()
    val handle = current.handles.firstOrNull { viewport.grabs(it, down.position, reach) } ?: return@awaitEachGesture
    val start = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() } ?: return@awaitEachGesture

    val pull = viewport.toWall(SnapPull.toPx())
    fun moveTo(position: Offset) {
        val moved = viewport.toWall(handle.axis.along(position - down.position))
        send(EditorIntent.DragTo(handle.id, handle.value + moved, pull))
    }

    send(EditorIntent.BeginDrag(handle.id))
    try {
        moveTo(start.position)
        drag(start.id) { change ->
            change.consume()
            moveTo(change.position)
        }
    } finally {
        send(EditorIntent.EndDrag)
    }
}

/** Whether [position] is within [reach] of [handle]'s line across the wall. */
private fun Viewport.grabs(handle: Handle, position: Offset, reach: Float): Boolean {
    val at = toScreen(handle.at)
    val wall = toScreen(bounds)
    return when (handle.axis) {
        Axis.VERTICAL -> abs(position.y - at.y) <= reach && position.x in wall.left - reach..wall.right + reach
        Axis.HORIZONTAL -> abs(position.x - at.x) <= reach && position.y in wall.top - reach..wall.bottom + reach
    }
}

private fun Axis.along(offset: Offset): Float = when (this) {
    Axis.VERTICAL -> -offset.y
    Axis.HORIZONTAL -> offset.x
}

private val HandleReach = 24.dp
private val SnapPull = 8.dp
