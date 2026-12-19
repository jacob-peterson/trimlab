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
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Handle
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.ScreenPoint
import io.github.jacobpeterson.trimlab.scene.Viewport
import kotlin.math.abs
import androidx.compose.ui.tooling.preview.Preview
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import androidx.compose.foundation.layout.size

@Composable
fun EditableWall(state: EditorState, onAction: (EditorAction) -> Unit, modifier: Modifier = Modifier) {
    val scene by rememberUpdatedState(state.scene)
    val send by rememberUpdatedState(onAction)
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(state.activeGuide) {
        if (state.activeGuide != null) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    WallCanvas(
        scene = state.scene,
        units = state.design.units,
        modifier = modifier.pointerInput(Unit) { selectOrDrag({ scene }, { send(it) }) },
        guide = state.activeGuide,
        selection = state.selection,
    )
}

private suspend fun PointerInputScope.selectOrDrag(scene: () -> Scene, send: (EditorAction) -> Unit) = awaitEachGesture {
    val down = awaitFirstDown()
    val current = scene()
    val viewport = wallViewport(current.bounds, size.width.toFloat(), size.height.toFloat()) ?: return@awaitEachGesture
    val reach = TouchReach.toPx()
    val handle = current.handles.firstOrNull { viewport.grabs(it, down.position, reach) }
    val start = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
    if (start == null) {
        if (currentEvent.changes.any { it.id == down.id && it.changedToUpIgnoreConsumed() }) {
            val at = viewport.toWall(ScreenPoint(down.position.x, down.position.y))
            send(EditorAction.Select(current.layerAt(at, viewport.toWall(reach))))
        }
        return@awaitEachGesture
    }
    if (handle == null) return@awaitEachGesture

    val pull = viewport.toWall(SnapPull.toPx())
    fun moveTo(position: Offset) {
        val moved = viewport.toWall(handle.axis.along(position - down.position))
        send(EditorAction.DragTo(handle.id, handle.value + moved, pull))
    }

    send(EditorAction.BeginDrag(handle.id))
    var lifted = false
    try {
        moveTo(start.position)
        lifted = drag(start.id) { change ->
            change.consume()
            moveTo(change.position)
        }
    } finally {
        send(if (lifted) EditorAction.EndDrag else EditorAction.CancelDrag)
    }
}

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

private val TouchReach = 24.dp
private val SnapPull = 8.dp

@Preview
@Composable
private fun EditableWallPreview() = TrimLabPreview {
    EditableWall(SampleDesigns.state(selection = SampleDesigns.chairRail), onAction = {}, modifier = Modifier.size(400.dp, 300.dp))
}
