package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.handles.withRoomFor
import io.github.jacobpeterson.trimlab.scene.view.between
import io.github.jacobpeterson.trimlab.scene.view.covers
import io.github.jacobpeterson.trimlab.scene.view.croppedAround
import io.github.jacobpeterson.trimlab.scene.view.focusedOn
import io.github.jacobpeterson.trimlab.scene.view.keptInside
import io.github.jacobpeterson.trimlab.scene.view.shiftedBy
import io.github.jacobpeterson.trimlab.scene.view.zoomedBy
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.Tweened
import io.github.jacobpeterson.trimlab.ui.canvas.WallCanvas
import io.github.jacobpeterson.trimlab.ui.canvas.WallPadding
import io.github.jacobpeterson.trimlab.ui.canvas.rememberTweened
import io.github.jacobpeterson.trimlab.ui.canvas.wallViewport
import io.github.jacobpeterson.trimlab.ui.layers.selectedLayer
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlin.math.roundToLong

@Composable
fun EditableWall(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    wallHandles: Boolean = false,
    highlight: Dimension? = null,
    onDimension: (Dimension) -> Unit = {},
) {
    val latest by rememberUpdatedState(state)
    val density = LocalDensity.current
    var size by remember { mutableStateOf(IntSize.Zero) }
    var pinched by remember { mutableStateOf<Rect?>(null) }
    LaunchedEffect(state.selection, state.selectedOpening) { if (state.still) pinched = null }

    val bounds = state.scene.bounds
    val area = state.selectedArea
    val focus =
        rememberFraming(
            subject = listOf(state.selection, state.selectedOpening, state.design.wall, size, density),
            still = state.still,
            shows = { area == null || (it.bottom <= area.bottom && it.top >= area.top) },
        ) { density.focusFrame(state, size) ?: density.croppedFrame(state, size) }
    val target =
        if (state.dragging?.resizesWall == true) {
            state.frame
        } else {
            pinched?.keptInside(bounds) ?: focus
        }
    val frame =
        rememberTweened(target, state.still && pinched == null) { a, b, t -> a.between(b, t) }.let {
            it.from.between(it.to, it.progress)
        }
    val change = rememberTweenedScene(state)
    val tweened = change.from.between(change.to, change.progress)
    val drawn = tweened ?: change.to
    val shown by rememberUpdatedState(frame)

    fun viewOf(
        frame: Rect,
        space: IntSize,
    ) = with(density) { wallViewport(frame, space.width.toFloat(), space.height.toFloat()) }

    WallControls(
        state = state,
        onAction = onAction,
        view = { viewOf(frame, it) },
        modifier =
            modifier
                .clipToBounds()
                .onSizeChanged { size = it }
                .pointerInput(Unit) { pinchToZoom({ shown }, { latest.scene.bounds }) { pinched = it } },
        viewWhileDragging = { handle, space ->
            viewOf(if (handle.resizesWall) state.scene.bounds.withRoomFor(handle) else frame, space)
        },
        handles = drawn.handles,
        wallHandles = wallHandles,
        highlight = highlight,
        onDimension = onDimension,
    ) {
        if (tweened == null && change.progress < 1f) {
            WallCanvas(
                modifier = Modifier.fillMaxSize().clearAndSetSemantics {},
                scene = change.from,
                units = state.design.units,
                frame = frame,
            )
        }
        WallCanvas(
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (tweened == null) change.progress else 1f },
            scene = drawn,
            units = state.design.units,
            frame = frame,
            guided = state.guidedHandles,
            selection = state.selection,
            warnings = state.layersWithProblems,
        )
    }
}

@Composable
internal fun rememberTweenedScene(state: EditorState): Tweened<Scene> =
    rememberTweened(state.scene, state.still) { a, b, t -> a.between(b, t) ?: if (t < 0.5f) a else b }

private val HandleId.resizesWall: Boolean get() = this == HandleId.WallWidth || this == HandleId.WallHeight

internal val EditorState.still: Boolean get() = dragging == null && scrubbing == null

internal val EditorState.draggedHandle: Handle? get() = scene.handles.firstOrNull { it.id == dragging }

internal val EditorState.guidedHandles: List<Handle>
    get() {
        val dragged = draggedHandle ?: return emptyList()
        return listOfNotNull(
            dragged.takeIf { activeGuide != null },
            scene.crossing(dragged)?.takeIf { crossingGuide != null },
        )
    }

internal val EditorState.layersWithProblems: Set<LayerId> get() = problems.mapNotNullTo(mutableSetOf()) { it.layerId }

private suspend fun PointerInputScope.pinchToZoom(
    frame: () -> Rect,
    wall: () -> Rect,
    onFrame: (Rect) -> Unit,
) {
    var current = frame()
    pinches(onStart = { current = frame() }) { zoom, pan, around ->
        val viewport = wallViewport(current, size.width.toFloat(), size.height.toFloat()) ?: return@pinches
        val zoomed =
            current
                .zoomedBy(zoom.toDouble(), viewport.toWall(around.toScreenPoint()))
                .shiftedBy(-viewport.toWall(pan.x), viewport.toWall(pan.y))
        val bounds = wall()
        if (zoomed.width >= SmallestFrame || zoomed.height >= SmallestFrame) {
            current = if (zoomed.covers(bounds)) bounds else zoomed.keptInside(bounds)
            onFrame(current)
        }
    }
}

private fun Density.focusFrame(
    state: EditorState,
    size: IntSize,
): Rect? {
    val layer = state.selectedLayer ?: return null
    if (layer.spec !is Baseboard && layer.spec !is Crown) return null
    val target =
        state.scene.pieces
            .firstOrNull { it.layer == layer.id }
            ?.rect ?: return null
    val room = WallPadding.toPx() * 2
    if (size.width <= room || size.height <= room) return null
    val ticksPerPixel = Length.inches(1).ticks / InchOnScreen.toPx()

    fun across(pixels: Float) = Length(((pixels - room) * ticksPerPixel).roundToLong())
    return state.scene.bounds.focusedOn(target, across(size.width.toFloat()), across(size.height.toFloat()))
}

private fun Density.croppedFrame(
    state: EditorState,
    size: IntSize,
): Rect {
    val bounds = state.scene.bounds
    val area = state.selectedArea ?: return bounds
    val room = WallPadding.toPx() * 2
    if (size.width <= room || size.height <= room) return bounds
    return bounds.croppedAround(area, (size.width - room).toDouble() / (size.height - room))
}

private val InchOnScreen = 20.dp
private val SmallestFrame = Length.inches(4)

@Preview
@Composable
private fun EditableWallPreview() =
    TrimLabPreview {
        EditableWall(SampleDesigns.state(selection = SampleDesigns.chairRail), onAction = {
        }, modifier = Modifier.size(400.dp, 300.dp))
    }

@Preview
@Composable
private fun WallHandlesPreview() =
    TrimLabPreview {
        EditableWall(SampleDesigns.state(), onAction = {}, modifier = Modifier.size(400.dp, 300.dp), wallHandles = true)
    }

@Preview
@Composable
private fun SelectedWindowPreview() =
    TrimLabPreview {
        EditableWall(
            SampleDesigns.state(SampleDesigns.casingWall, opening = OpeningId("window")),
            onAction = {},
            modifier = Modifier.size(400.dp, 300.dp),
        )
    }

@Preview
@Composable
private fun SelectedOutletPreview() =
    TrimLabPreview {
        EditableWall(
            SampleDesigns.state(SampleDesigns.outletWall, opening = OpeningId("outlet")),
            onAction = {},
            modifier = Modifier.size(400.dp, 300.dp),
        )
    }

@Preview
@Composable
private fun SelectedFramesPreview() =
    TrimLabPreview {
        EditableWall(
            SampleDesigns.state(SampleDesigns.pictureFrameWall, selection = SampleDesigns.pictureFrames),
            onAction = {},
            modifier = Modifier.size(400.dp, 300.dp),
        )
    }

@Preview
@Composable
private fun DraggingFrameMarginPreview() =
    TrimLabPreview {
        EditableWall(
            SampleDesigns.dragging(
                SampleDesigns.pictureFrameWall,
                HandleId.Of(SampleDesigns.pictureFrames, Measurement.SIDE_MARGIN),
                Length.inches(6),
            ),
            onAction = {},
            modifier = Modifier.size(400.dp, 300.dp),
        )
    }

@Preview
@Composable
private fun HighlightedGripPreview() =
    TrimLabPreview {
        EditableWall(
            SampleDesigns.state(SampleDesigns.pictureFrameWall, selection = SampleDesigns.pictureFrames),
            onAction = {},
            modifier = Modifier.size(400.dp, 300.dp),
            highlight = Dimension.Of(SampleDesigns.pictureFrames, Measurement.BOX_GAP),
        )
    }

@Preview
@Composable
private fun ZoomedBaseboardPreview() =
    TrimLabPreview {
        EditableWall(SampleDesigns.state(selection = SampleDesigns.baseboard), onAction = {
        }, modifier = Modifier.size(400.dp, 300.dp))
    }
