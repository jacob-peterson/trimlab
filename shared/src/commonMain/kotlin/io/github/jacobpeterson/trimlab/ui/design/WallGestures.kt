package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.view.ScreenPoint
import io.github.jacobpeterson.trimlab.scene.view.WallView
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.canvas.toOffset

internal suspend fun PointerInputScope.selectOrDrag(
    state: () -> EditorState,
    view: () -> WallView?,
    viewWhileDragging: (HandleId) -> WallView?,
    grabbable: (Handle) -> Boolean,
    send: (EditorAction) -> Unit,
) = awaitEachGesture {
    val down = awaitFirstDown()
    val editing = state()
    val current = editing.scene
    val wall = view() ?: return@awaitEachGesture
    val reach = TouchReach.toPx()
    val handle =
        selectedGripAt(wall, editing, down.position, TouchReach)
            ?: wall.nearestHandle(current.handles.filter(grabbable), editing, down.position, reach)
    val start = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
    if (start == null) {
        val lifted = currentEvent.changes.any { it.id == down.id && it.changedToUp() }
        if (lifted) tapped(wall, editing, down.position)?.let(send)
        return@awaitEachGesture
    }
    if (handle == null) return@awaitEachGesture
    val held = viewWhileDragging(handle.id) ?: return@awaitEachGesture
    val pull = held.toWall(SnapPull.toPx(), down.position.toScreenPoint())
    val crossing = current.crossing(handle)

    fun moveTo(position: Offset) {
        val moved = held.travel(down.position.toScreenPoint(), position.toScreenPoint()) ?: return

        fun Handle.moved() = value + if (axis == Axis.HORIZONTAL) moved.x else moved.y
        send(EditorAction.DragTo(handle.id, handle.moved(), pull, crossing?.moved()))
    }

    send(EditorAction.BeginDrag(handle.id))
    var lifted = false
    try {
        moveTo(start.position)
        lifted =
            drag(start.id) { change ->
                change.consume()
                moveTo(change.position)
            }
    } finally {
        send(if (lifted) EditorAction.EndDrag else EditorAction.CancelDrag)
    }
}

private fun PointerInputScope.tapped(
    wall: WallView,
    state: EditorState,
    position: Offset,
): EditorAction? {
    if (selectedGripAt(wall, state, position, FreeGripHalf) != null) return null
    val touched = position.toScreenPoint()
    return wall.toWall(touched)?.let { state.tapAt(it, wall.toWall(TouchReach.toPx(), touched)) }
}

private fun PointerInputScope.selectedGripAt(
    wall: WallView,
    state: EditorState,
    position: Offset,
    reach: Dp,
): Handle? {
    fun distanceTo(handle: Handle) = (position - gripCentre(wall, handle, handle.at, size)).getDistance()

    return state.scene.handles
        .filter { it.gripped && state.selects(it.id) && distanceTo(it) <= reach.toPx() }
        .minByOrNull(::distanceTo)
}

private fun WallView.nearestHandle(
    handles: List<Handle>,
    state: EditorState,
    position: Offset,
    reach: Float,
): Handle? {
    val pressed = toWall(position.toScreenPoint())?.let(state.scene::openingAt)
    val point = toWall(position.toScreenPoint())
    val slack = toWall(reach, position.toScreenPoint())
    val touches = { layer: LayerId -> point != null && state.scene.isNear(layer, point, slack) }
    val slides = { id: HandleId ->
        when (id) {
            is HandleId.OpeningPosition -> {
                id.opening == pressed
            }

            is HandleId.ShelvesPosition -> {
                touches(id.layer)
            }

            is HandleId.BuiltInPosition -> {
                touches(id.layer)
            }

            is HandleId.FurnishingPosition -> {
                touches(id.layer)
            }

            else -> {
                false
            }
        }
    }
    return handles
        .filter { slides(it.id) || distanceTo(it, state.scene.bounds, position) <= reach }
        .minWithOrNull(
            compareBy<Handle> { it.id.layer != state.selection }
                .thenBy { !slides(it.id) }
                .thenBy { distanceTo(it, state.scene.bounds, position) },
        )
}

private fun EditorState.tapAt(
    at: Point,
    reach: Length,
): EditorAction {
    val opening = scene.openingAt(at)
    if (opening != null) return EditorAction.SelectOpening(opening.takeIf { it != selectedOpening })
    return EditorAction.Select(scene.layerAt(at, reach).takeIf { it != selection })
}

internal fun HandleId.grabbable(
    selected: LayerId?,
    selectedOpening: OpeningId?,
    grabsWall: Boolean,
): Boolean =
    when (this) {
        HandleId.WallWidth, HandleId.WallHeight -> grabsWall
        is HandleId.OpeningPosition -> true
        is HandleId.OfOpening -> opening == selectedOpening
        is HandleId.CrownDrop, is HandleId.FrameCorner -> layer == selected
        is HandleId.Of -> layer == selected || measurement !in GrabbedOnceSelected
        else -> true
    }

private fun WallView.distanceTo(
    handle: Handle,
    bounds: Rect,
    position: Offset,
): Float {
    val at = handle.at
    val (from, to) =
        when (handle.axis) {
            Axis.VERTICAL -> {
                val span = handle.span ?: bounds.left..bounds.right
                Point(span.start, at.y) to Point(span.endInclusive, at.y)
            }

            Axis.HORIZONTAL -> {
                val span = handle.span ?: bounds.bottom..bounds.top
                Point(at.x, span.start) to Point(at.x, span.endInclusive)
            }
        }
    return position.distanceTo(toScreen(from).toOffset(), toScreen(to).toOffset())
}

private fun Offset.distanceTo(
    from: Offset,
    to: Offset,
): Float {
    val line = to - from
    val length = line.getDistanceSquared()
    val along = if (length == 0f) 0f else ((this - from).x * line.x + (this - from).y * line.y) / length
    return (this - (from + line * along.coerceIn(0f, 1f))).getDistance()
}

internal suspend fun PointerInputScope.pinches(
    onStart: () -> Unit = {},
    onPinch: (zoom: Float, pan: Offset, around: Offset) -> Unit,
) = awaitEachGesture {
    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    onStart()
    do {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        if (event.changes.count { it.pressed } >= 2) {
            onPinch(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
            event.changes.forEach { it.consume() }
        }
    } while (event.changes.any { it.pressed })
}

internal fun Offset.toScreenPoint() = ScreenPoint(x, y)

private val SnapPull = 8.dp
private val GrabbedOnceSelected =
    setOf(Measurement.BASEBOARD_HEIGHT, Measurement.PANEL_HEIGHT, Measurement.FRAMES_FROM_LEFT)
