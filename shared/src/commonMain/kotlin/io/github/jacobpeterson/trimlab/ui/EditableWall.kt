package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.Handle
import io.github.jacobpeterson.trimlab.scene.HandleId
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.SceneElement.Label
import io.github.jacobpeterson.trimlab.scene.ScreenPoint
import io.github.jacobpeterson.trimlab.scene.Viewport
import io.github.jacobpeterson.trimlab.scene.withRoomFor
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun EditableWall(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    onDimension: (Dimension) -> Unit = {},
) {
    val scene by rememberUpdatedState(state.scene)
    val send by rememberUpdatedState(onAction)
    val openDimension by rememberUpdatedState(onDimension)
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(state.activeGuide) {
        if (state.activeGuide != null) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    val format = remember(state.design.units) { MeasurementFormat(system = state.design.units.toTapeline()) }
    val dragged = state.scene.handles.firstOrNull { it.id == state.dragging }
    val warnings = state.problems.map { it.message(state.design, format) }
    val grips = state.scene.handles.filter { it.id.layer == state.selection }

    Layout(
        modifier = modifier
            .pointerInput(Unit) { selectOrDrag({ scene }, { send(it) }, { openDimension(it) }) }
            .semantics {
                customActions = state.scene.elements.filterIsInstance<Label>().map { label ->
                    CustomAccessibilityAction("Edit ${label.dimension.displayName.lowercase()}") {
                        openDimension(label.dimension)
                        true
                    }
                }
            },
        content = {
            WallCanvas(
                modifier = Modifier.fillMaxSize().layoutId(CanvasSlot),
                scene = state.scene,
                units = state.design.units,
                frame = state.frame,
                guided = dragged?.takeIf { state.activeGuide != null },
                selection = state.selection,
                warnings = state.problems.mapNotNullTo(mutableSetOf()) { it.layerId },
            )
            grips.forEach { HandleGrip(it.axis, it.id == state.dragging, it.id.displayName, Modifier.layoutId(it.id)) }
            if (dragged != null) DimensionBubble(dragged.bubbleText(state, format), Modifier.layoutId(BubbleSlot))
            if (warnings.isNotEmpty()) Warnings(warnings, Modifier.layoutId(WarningsSlot))
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val canvas = measurables.first { it.layoutId == CanvasSlot }.measure(constraints)
        val bubble = measurables.firstOrNull { it.layoutId == BubbleSlot }?.measure(loose)
        val notes = measurables.firstOrNull { it.layoutId == WarningsSlot }?.measure(loose)
        val placedGrips = grips.mapNotNull { handle -> measurables.firstOrNull { it.layoutId == handle.id }?.measure(loose)?.let { handle to it } }
        layout(canvas.width, canvas.height) {
            canvas.place(0, 0)
            val viewport = wallViewport(state.frame, canvas.width.toFloat(), canvas.height.toFloat())
            if (viewport != null) {
                placedGrips.forEach { (handle, grip) ->
                    val at = viewport.toScreen(handle.at)
                    grip.place((at.x - grip.width / 2f).roundToInt(), (at.y - grip.height / 2f).roundToInt())
                }
            }
            notes?.place((canvas.width - notes.width) / 2, 0)
            if (bubble != null && dragged != null && viewport != null) {
                val at = viewport.toScreen(dragged.at)
                val x = (at.x - bubble.width / 2f).roundToInt().coerceIn(0, maxOf(0, canvas.width - bubble.width))
                val y = (at.y - BubbleLift.toPx() - bubble.height).roundToInt().coerceIn(0, maxOf(0, canvas.height - bubble.height))
                bubble.place(x, y)
            }
        }
    }
}

@Composable
private fun Warnings(messages: List<String>, modifier: Modifier) {
    Column(modifier.testTag(WARNINGS), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (message in messages) {
            Text(
                message,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun DimensionBubble(text: String, modifier: Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier
            .testTag(DIMENSION_BUBBLE)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

private fun Handle.bubbleText(state: EditorState, format: MeasurementFormat): String {
    val layer = id.layer
    val spec = layer?.let { state.design.layer(it)?.spec }
    val frame = spec as? PictureFrame
    val shown = when (val handle = id) {
        is HandleId.BoxCount -> frame?.let { boxes(it.boxCount) }
        is HandleId.TopMargin -> frame?.topMargin?.format(format)
        is HandleId.RowSplit -> frame?.upperRowHeights?.getOrNull(handle.split)?.format(format)
        else -> null
    } ?: value.format(format)
    val dragged = listOfNotNull(shown, state.activeGuide?.displayName).joinToString(" · ")
    return listOfNotNull(dragged, layer?.let { spec?.liveNumbers(it, state, format) }).joinToString("\n")
}

private fun TrimSpec.liveNumbers(layer: LayerId, state: EditorState, format: MeasurementFormat): String? = when (this) {
    is PictureFrame -> {
        val rows = state.scene.pieces.filter { it.layer == layer }.map { it.rect }.chunked(boxCount).map { it.first() }
        rows.firstOrNull()?.let { lower ->
            val heights = rows.asReversed().joinToString(" over ") { it.height.format(format) }
            "Boxes ${lower.width.format(format)} × $heights"
        }
    }
    is BoardAndBatten -> {
        val width = state.design.wall.width
        val count = battenCountIn(width)
        if (count < 2) null else "$count battens ${((width - battenWidth * count) / (count - 1)).format(format)} apart"
    }
    is BeadBoard -> boards(state.scene.pieces.count { it.layer == layer } - 1)
    is Shiplap -> boards(state.scene.pieces.count { it.layer == layer })
    is Baseboard, is ChairRail, is Crown -> null
}

private fun boards(count: Int): String = if (count == 1) "1 board" else "$count boards"

private fun boxes(count: Int): String = if (count == 1) "1 box" else "$count boxes"

private suspend fun PointerInputScope.selectOrDrag(
    scene: () -> Scene,
    send: (EditorAction) -> Unit,
    openDimension: (Dimension) -> Unit,
) = awaitEachGesture {
    val down = awaitFirstDown()
    val current = scene()
    val viewport = wallViewport(current.bounds, size.width.toFloat(), size.height.toFloat()) ?: return@awaitEachGesture
    val reach = TouchReach.toPx()
    val handle = current.handles
        .filter { viewport.grabs(it, down.position, reach) }
        .minByOrNull { abs(it.axis.along(down.position - viewport.toScreen(it.at).toOffset())) }
    val start = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
    val held = handle?.let { wallViewport(current.bounds.withRoomFor(it.id), size.width.toFloat(), size.height.toFloat()) } ?: viewport
    if (start == null) {
        if (currentEvent.changes.any { it.id == down.id && it.changedToUpIgnoreConsumed() }) {
            val dimension = dimensionAt(current, viewport, down.position)
            if (dimension != null) {
                openDimension(dimension)
            } else {
                val at = viewport.toWall(ScreenPoint(down.position.x, down.position.y))
                send(EditorAction.Select(current.layerAt(at, viewport.toWall(reach))))
            }
        }
        return@awaitEachGesture
    }
    if (handle == null) return@awaitEachGesture

    val pull = held.toWall(SnapPull.toPx())
    fun moveTo(position: Offset) {
        val moved = held.toWall(handle.axis.along(position - down.position))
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
    return when (handle.axis) {
        Axis.VERTICAL -> {
            val span = handle.span ?: bounds.left..bounds.right
            val from = toScreen(Point(span.start, handle.at.y)).x
            val to = toScreen(Point(span.endInclusive, handle.at.y)).x
            abs(position.y - at.y) <= reach && position.x in from - reach..to + reach
        }
        Axis.HORIZONTAL -> {
            val span = handle.span ?: bounds.bottom..bounds.top
            val top = toScreen(Point(handle.at.x, span.endInclusive)).y
            val bottom = toScreen(Point(handle.at.x, span.start)).y
            abs(position.x - at.x) <= reach && position.y in top - reach..bottom + reach
        }
    }
}

private fun Axis.along(offset: Offset): Float = when (this) {
    Axis.VERTICAL -> -offset.y
    Axis.HORIZONTAL -> offset.x
}

internal const val DIMENSION_BUBBLE = "dimension-bubble"
internal const val WARNINGS = "warnings"

private const val CanvasSlot = "canvas"
private const val BubbleSlot = "bubble"
private const val WarningsSlot = "warnings"

private val BubbleLift = 16.dp
private val TouchReach = 24.dp
private val SnapPull = 8.dp

@Preview
@Composable
private fun EditableWallPreview() = TrimLabPreview {
    EditableWall(SampleDesigns.state(selection = SampleDesigns.chairRail), onAction = {}, modifier = Modifier.size(400.dp, 300.dp))
}

@Preview
@Composable
private fun SelectedFramesPreview() = TrimLabPreview {
    EditableWall(
        SampleDesigns.state(SampleDesigns.pictureFrameWall, selection = SampleDesigns.pictureFrames),
        onAction = {},
        modifier = Modifier.size(400.dp, 300.dp),
    )
}

@Preview
@Composable
private fun DraggingFrameMarginPreview() = TrimLabPreview {
    EditableWall(
        SampleDesigns.dragging(SampleDesigns.pictureFrameWall, HandleId.SideMargin(SampleDesigns.pictureFrames), Length.inches(6)),
        onAction = {},
        modifier = Modifier.size(400.dp, 300.dp),
    )
}
