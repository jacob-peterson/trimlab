package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.tapeline.spoken
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.handles.withRoomFor
import io.github.jacobpeterson.trimlab.scene.view.ScreenPoint
import io.github.jacobpeterson.trimlab.scene.view.Viewport
import io.github.jacobpeterson.trimlab.scene.view.between
import io.github.jacobpeterson.trimlab.scene.view.covers
import io.github.jacobpeterson.trimlab.scene.view.focusedOn
import io.github.jacobpeterson.trimlab.scene.view.keptInside
import io.github.jacobpeterson.trimlab.scene.view.shiftedBy
import io.github.jacobpeterson.trimlab.scene.view.zoomedBy
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.WallCanvas
import io.github.jacobpeterson.trimlab.ui.canvas.WallPadding
import io.github.jacobpeterson.trimlab.ui.canvas.rememberTweened
import io.github.jacobpeterson.trimlab.ui.canvas.toOffset
import io.github.jacobpeterson.trimlab.ui.canvas.toTapeline
import io.github.jacobpeterson.trimlab.ui.canvas.wallViewport
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.displayName
import io.github.jacobpeterson.trimlab.ui.layers.selectedLayer
import io.github.jacobpeterson.trimlab.ui.message
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlin.math.abs
import kotlin.math.roundToInt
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
    val grabsWall by rememberUpdatedState(wallHandles)
    val send by rememberUpdatedState(onAction)
    val openDimension by rememberUpdatedState(onDimension)
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    var size by remember { mutableStateOf(IntSize.Zero) }
    var pinched by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(state.activeGuide) {
        if (state.activeGuide != null) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }
    LaunchedEffect(state.crossingGuide) {
        if (state.crossingGuide != null) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }
    LaunchedEffect(state.selection) { pinched = null }

    val bounds = state.scene.bounds
    val focus = remember(state.selection, state.design.wall, size, density) { density.focusFrame(state, size) }
    val target =
        if (state.dragging != null &&
            state.dragging?.layer == null
        ) {
            state.frame
        } else {
            pinched?.keptInside(bounds) ?: focus ?: state.frame
        }
    val still = state.dragging == null && state.scrubbing == null
    val frame =
        rememberTweened(target, still && pinched == null) { a, b, t -> a.between(b, t) }.let {
            it.from.between(it.to, it.progress)
        }
    val change = rememberTweened(state.scene, still) { a, b, t -> a.between(b, t) ?: if (t < 0.5f) a else b }
    val tweened = change.from.between(change.to, change.progress)
    val drawn = tweened ?: change.to
    val placed = drawn.handles.associate { it.id to it.at }
    val shown by rememberUpdatedState(frame)

    val format = remember(state.design.units) { MeasurementFormat(system = state.design.units.toTapeline()) }
    val dragged = state.scene.handles.firstOrNull { it.id == state.dragging }
    val crossed = dragged?.let(state.scene::crossing)
    val warnings = state.problems.map { it.message(state.design, format) }
    val grips =
        state.scene.handles.filter {
            when (val id = it.id) {
                HandleId.WallWidth, HandleId.WallHeight -> wallHandles
                else -> it.gripped && state.selects(id)
            }
        }
    val valued = (grips + listOfNotNull(dragged)).distinctBy { it.id }

    Layout(
        modifier =
            modifier
                .clipToBounds()
                .onSizeChanged { size = it }
                .pointerInput(Unit) { pinchToZoom({ shown }, { latest.scene.bounds }) { pinched = it } }
                .pointerInput(Unit) {
                    selectOrDrag(
                        { latest },
                        { shown },
                        { it.gripped && it.id.grabbable(latest.selection, latest.selectedOpening, grabsWall) },
                    ) {
                        send(it)
                    }
                },
        content = {
            if (tweened == null && change.progress < 1f) {
                WallCanvas(
                    modifier = Modifier.fillMaxSize().layoutId(FADING_SLOT).clearAndSetSemantics {},
                    scene = change.from,
                    units = state.design.units,
                    frame = frame,
                )
            }
            WallCanvas(
                modifier =
                    Modifier.fillMaxSize().layoutId(CANVAS_SLOT).graphicsLayer {
                        alpha =
                            if (tweened == null) change.progress else 1f
                    },
                scene = drawn,
                units = state.design.units,
                frame = frame,
                guided =
                    listOfNotNull(
                        dragged?.takeIf { state.activeGuide != null },
                        crossed?.takeIf { state.crossingGuide != null },
                    ),
                selection = state.selection,
                warnings = state.problems.mapNotNullTo(mutableSetOf()) { it.layerId },
            )
            val lit =
                highlight
                    ?: state.scrubbing?.let { measurement -> state.selection?.let { Dimension.Of(it, measurement) } }
            grips.forEach { handle ->
                HandleGrip(
                    handle.gripAxes,
                    handle.id == state.dragging,
                    handle.id.displayName,
                    Modifier
                        .layoutId(handle.id)
                        .reservedFromBackGesture(with(density) { TouchReach.toPx() })
                        .adjustable(handle, handle.shownValue(state) { it.spoken(format) }, send),
                    highlighted = lit != null && handle.id.dimension == lit,
                )
            }
            valued.forEach { handle ->
                val dimension = handle.id.dimension
                ValuePill(
                    text = handle.shownValue(state) { it.format(format) },
                    description = handle.id.displayName,
                    onClick = dimension?.let { { openDimension(it) } },
                    modifier = Modifier.layoutId(PillSlot(handle.id)),
                )
            }
            if (warnings.isNotEmpty()) Warnings(warnings, Modifier.layoutId(WARNINGS_SLOT))
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val canvas = measurables.first { it.layoutId == CANVAS_SLOT }.measure(constraints)
        val fading = measurables.firstOrNull { it.layoutId == FADING_SLOT }?.measure(constraints)
        val notes = measurables.firstOrNull { it.layoutId == WARNINGS_SLOT }?.measure(loose)
        val placedGrips =
            grips.mapNotNull { handle ->
                measurables.firstOrNull { it.layoutId == handle.id }?.measure(loose)?.let {
                    handle to
                        it
                }
            }
        val pills =
            valued.mapNotNull { handle ->
                measurables.firstOrNull { it.layoutId == PillSlot(handle.id) }?.measure(loose)?.let {
                    handle to
                        it
                }
            }
        layout(canvas.width, canvas.height) {
            fading?.place(0, 0)
            canvas.place(0, 0)
            val viewport = wallViewport(frame, canvas.width.toFloat(), canvas.height.toFloat())
            if (viewport != null) {
                fun Handle.drawnAt() = placed[id] ?: at

                fun onCanvas(handle: Handle) =
                    viewport.toScreen(handle.drawnAt()).let {
                        it.x in
                            0f..canvas.width.toFloat() &&
                            it.y in 0f..canvas.height.toFloat()
                    }
                placedGrips.filter { (handle, _) -> onCanvas(handle) }.forEach { (handle, grip) ->
                    val at = gripCentre(viewport, handle, handle.drawnAt(), IntSize(canvas.width, canvas.height))
                    grip.place((at.x - grip.width / 2f).roundToInt(), (at.y - grip.height / 2f).roundToInt())
                }
                pills.filter { (handle, _) -> onCanvas(handle) }.forEach { (handle, pill) ->
                    val at = gripCentre(viewport, handle, handle.drawnAt(), IntSize(canvas.width, canvas.height))
                    val gap = PillGap.toPx()
                    val gripHalf = handle.gripHalfHeight.toPx()
                    val (x, y) =
                        when (handle.axis) {
                            Axis.HORIZONTAL -> {
                                at.x - pill.width / 2f to
                                    at.y - gripHalf - gap - pill.height
                            }

                            Axis.VERTICAL -> {
                                at.x + GripHalf.toPx() + gap to at.y - pill.height / 2f
                            }
                        }
                    pill.place(
                        x.keptWithin(canvas.width - pill.width, EdgeGap.toPx()).roundToInt(),
                        y.keptWithin(canvas.height - pill.height, EdgeGap.toPx()).roundToInt(),
                    )
                }
            }
            notes?.place((canvas.width - notes.width) / 2, 0)
        }
    }
}

@Composable
private fun Warnings(
    messages: List<String>,
    modifier: Modifier,
) {
    Column(modifier.testTag(WARNINGS), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (message in messages) {
            Text(
                message,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier =
                    Modifier
                        .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

private fun Handle.shownValue(
    state: EditorState,
    written: (Length) -> String,
): String {
    val spec = id.layer?.let { state.design.layer(it)?.spec }
    val frame = spec as? PictureFrame
    return when (val handle = id) {
        is HandleId.CrownDrop -> {
            (spec as? Crown)?.drop?.let(written)
        }

        is HandleId.BoxCount -> {
            frame?.let { boxes(it.boxCount) }
        }

        is HandleId.TopMargin -> {
            frame?.topMargin?.let(written)
        }

        is HandleId.RowSplit -> {
            frame?.upperRowHeights?.getOrNull(handle.split)?.let(written)
        }

        is HandleId.OpeningPosition -> {
            state.design
                .opening(handle.opening)
                ?.let {
                    val across = written(it.left)
                    if (crossing == null) across else "$across across, ${written(it.bottom)} up"
                }
        }

        is HandleId.OpeningWidth -> {
            state.design
                .opening(handle.opening)
                ?.width
                ?.let(written)
        }

        is HandleId.OpeningHeight -> {
            state.design
                .opening(handle.opening)
                ?.height
                ?.let(written)
        }

        else -> {
            null
        }
    } ?: written(value)
}

private fun Modifier.adjustable(
    handle: Handle,
    value: String,
    send: (EditorAction) -> Unit,
): Modifier =
    semantics {
        stateDescription = value
        progressBarRangeInfo =
            ProgressBarRangeInfo(handle.value.inches, handle.range.start.inches..handle.range.endInclusive.inches)
        setProgress { target ->
            send(EditorAction.BeginDrag(handle.id))
            send(
                EditorAction.DragTo(
                    handle.id,
                    Length((target.toDouble() * Length.TICKS_PER_INCH).roundToLong()),
                    Length.Zero,
                ),
            )
            send(EditorAction.EndDrag)
            true
        }
        customActions =
            stepActions(handle.id, handle.axis, send) +
            handle.crossing?.let { stepActions(it, handle.axis.crossing, send) }.orEmpty()
    }

private fun stepActions(
    handle: HandleId,
    axis: Axis,
    send: (EditorAction) -> Unit,
): List<CustomAccessibilityAction> {
    val (forward, back) =
        when (axis) {
            Axis.VERTICAL -> "Move up" to "Move down"
            Axis.HORIZONTAL -> "Move right" to "Move left"
        }
    return listOf(forward to 1, back to -1).map { (label, steps) ->
        CustomAccessibilityAction(label) {
            send(EditorAction.StepHandle(handle, steps))
            true
        }
    }
}

private fun Scene.crossing(handle: Handle): Handle? = handles.firstOrNull { it.id == handle.crossing }

private val Handle.gripHalfHeight: Dp get() = if (crossing == null) GripHalf else FreeGripHalf

private val Handle.gripAxes: Set<Axis> get() = if (crossing == null) setOf(axis) else setOf(axis, axis.crossing)

private val Length.inches: Float get() = (ticks.toDouble() / Length.TICKS_PER_INCH).toFloat()

internal val HandleId.dimension: Dimension?
    get() =
        when (this) {
            HandleId.WallWidth -> Dimension.WallWidth
            HandleId.WallHeight -> Dimension.WallHeight
            is HandleId.BaseboardHeight -> Dimension.Of(layer, Measurement.BASEBOARD_HEIGHT)
            is HandleId.ChairRailHeight -> Dimension.Of(layer, Measurement.RAIL_CENTER_HEIGHT)
            is HandleId.CrownDrop -> Dimension.Of(layer, Measurement.CROWN_DROP)
            is HandleId.SideMargin -> Dimension.Of(layer, Measurement.SIDE_MARGIN)
            is HandleId.BoxGap -> Dimension.Of(layer, Measurement.BOX_GAP)
            is HandleId.TopMargin -> Dimension.Of(layer, Measurement.TOP_MARGIN)
            is HandleId.BottomMargin -> Dimension.Of(layer, Measurement.BOTTOM_MARGIN)
            is HandleId.BattenSpacing -> Dimension.Of(layer, Measurement.BATTEN_SPACING)
            is HandleId.BoardFace -> Dimension.Of(layer, Measurement.BOARD_FACE)
            is HandleId.BeadSpacing -> Dimension.Of(layer, Measurement.BEAD_SPACING)
            is HandleId.BoxCount, is HandleId.RowSplit, is HandleId.OfOpening -> null
        }

private data class PillSlot(
    val handle: HandleId,
)

private fun boxes(count: Int): String = if (count == 1) "1 box" else "$count boxes"

private suspend fun PointerInputScope.selectOrDrag(
    state: () -> EditorState,
    frame: () -> Rect,
    grabbable: (Handle) -> Boolean,
    send: (EditorAction) -> Unit,
) = awaitEachGesture {
    val down = awaitFirstDown()
    val editing = state()
    val current = editing.scene
    val viewport = wallViewport(frame(), size.width.toFloat(), size.height.toFloat()) ?: return@awaitEachGesture
    val reach = TouchReach.toPx()
    val handle =
        selectedGripAt(viewport, editing, down.position, TouchReach)
            ?: viewport.nearestHandle(current.handles.filter(grabbable), editing, down.position, reach)
    val start = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
    if (start == null) {
        val lifted = currentEvent.changes.any { it.id == down.id && it.changedToUp() }
        if (lifted && selectedGripAt(viewport, editing, down.position, FreeGripHalf) == null) {
            val at = viewport.toWall(ScreenPoint(down.position.x, down.position.y))
            send(editing.tapAt(at, viewport.toWall(reach)))
        }
        return@awaitEachGesture
    }
    if (handle == null) return@awaitEachGesture
    val held =
        handle
            .takeIf {
                it.id.layer == null
            }?.let { wallViewport(current.bounds.withRoomFor(it.id), size.width.toFloat(), size.height.toFloat()) }
            ?: viewport

    val pull = held.toWall(SnapPull.toPx())
    val crossing = current.crossing(handle)

    fun Handle.movedTo(position: Offset) = value + held.toWall(axis.along(position - down.position))

    fun moveTo(position: Offset) {
        send(EditorAction.DragTo(handle.id, handle.movedTo(position), pull, crossing?.movedTo(position)))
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

private fun Density.gripCentre(
    viewport: Viewport,
    handle: Handle,
    at: Point,
    canvas: IntSize,
): Offset {
    val centre = viewport.toScreen(at).toOffset()
    val clearance = handle.gripClearance ?: return keptOn(canvas, handle, centre)
    val half = FreeGripHalf.toPx()
    val aside = Offset(viewport.toScreen(clearance) + SideGripGap.toPx() + half, 0f)
    val beside = if (centre.x + aside.x + half <= canvas.width) centre + aside else centre - aside
    return keptOn(canvas, handle, beside)
}

private fun Density.keptOn(
    canvas: IntSize,
    handle: Handle,
    centre: Offset,
): Offset {
    val grip = handle.gripAxes.gripSize.toSize()
    return Offset(
        centre.x.keptWithin(canvas.width, EdgeGap.toPx() + grip.width / 2),
        centre.y.keptWithin(canvas.height, EdgeGap.toPx() + grip.height / 2),
    )
}

private fun Float.keptWithin(
    end: Int,
    gap: Float,
): Float = coerceIn(gap, maxOf(gap, end - gap))

private fun PointerInputScope.selectedGripAt(
    viewport: Viewport,
    state: EditorState,
    position: Offset,
    reach: Dp,
): Handle? {
    fun distanceTo(handle: Handle) = (position - gripCentre(viewport, handle, handle.at, size)).getDistance()

    return state.scene.handles
        .filter { it.gripped && state.selects(it.id) && distanceTo(it) <= reach.toPx() }
        .minByOrNull(::distanceTo)
}

private fun EditorState.selects(handle: HandleId): Boolean =
    when (handle) {
        is HandleId.OfOpening -> handle.opening == selectedOpening
        else -> handle.layer != null && handle.layer == selection
    }

private fun Viewport.nearestHandle(
    handles: List<Handle>,
    state: EditorState,
    position: Offset,
    reach: Float,
): Handle? {
    val pressed = state.scene.openingAt(toWall(ScreenPoint(position.x, position.y)))
    val slides = { id: HandleId -> id is HandleId.OpeningPosition && id.opening == pressed }
    return handles
        .filter { slides(it.id) || grabs(it, position, reach) }
        .minWithOrNull(
            compareBy<Handle> { it.id.layer != state.selection }
                .thenBy { !slides(it.id) }
                .thenBy { abs(it.axis.along(position - toScreen(it.at).toOffset())) },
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

private fun HandleId.grabbable(
    selected: LayerId?,
    selectedOpening: OpeningId?,
    grabsWall: Boolean,
): Boolean =
    when (this) {
        HandleId.WallWidth, HandleId.WallHeight -> grabsWall
        is HandleId.OpeningPosition -> true
        is HandleId.OfOpening -> opening == selectedOpening
        is HandleId.BaseboardHeight, is HandleId.CrownDrop -> layer == selected
        else -> true
    }

private suspend fun PointerInputScope.pinchToZoom(
    frame: () -> Rect,
    wall: () -> Rect,
    onFrame: (Rect) -> Unit,
) = awaitEachGesture {
    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    var current = frame()
    do {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        val viewport = wallViewport(current, size.width.toFloat(), size.height.toFloat())
        if (viewport != null && event.changes.count { it.pressed } >= 2) {
            val centroid = event.calculateCentroid()
            val pan = event.calculatePan()
            val about = viewport.toWall(ScreenPoint(centroid.x, centroid.y))
            val zoomed =
                current
                    .zoomedBy(
                        event.calculateZoom().toDouble(),
                        about,
                    ).shiftedBy(-viewport.toWall(pan.x), viewport.toWall(pan.y))
            val bounds = wall()
            if (zoomed.width >= SmallestFrame || zoomed.height >= SmallestFrame) {
                current = if (zoomed.covers(bounds)) bounds else zoomed.keptInside(bounds)
                onFrame(current)
            }
            event.changes.forEach { it.consume() }
        }
    } while (event.changes.any { it.pressed })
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

private fun Viewport.grabs(
    handle: Handle,
    position: Offset,
    reach: Float,
): Boolean {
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

private fun Axis.along(offset: Offset): Float =
    when (this) {
        Axis.VERTICAL -> -offset.y
        Axis.HORIZONTAL -> offset.x
    }

private val Axis.crossing: Axis
    get() =
        when (this) {
            Axis.VERTICAL -> Axis.HORIZONTAL
            Axis.HORIZONTAL -> Axis.VERTICAL
        }

internal const val WARNINGS = "warnings"

private const val CANVAS_SLOT = "canvas"
private const val FADING_SLOT = "fading"
private const val WARNINGS_SLOT = "warnings"

private val PillGap = 4.dp
private val EdgeGap = 5.dp
private val GripHalf = 8.dp
private val FreeGripHalf = 14.dp
private val SideGripGap = 4.dp
private val TouchReach = 24.dp
private val SnapPull = 8.dp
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
                HandleId.SideMargin(SampleDesigns.pictureFrames),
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
