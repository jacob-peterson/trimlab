package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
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
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.view.WallView
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.WallCanvas
import io.github.jacobpeterson.trimlab.ui.canvas.toOffset
import io.github.jacobpeterson.trimlab.ui.canvas.toTapeline
import io.github.jacobpeterson.trimlab.ui.canvas.wallViewport
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.displayName
import io.github.jacobpeterson.trimlab.ui.message
import io.github.jacobpeterson.trimlab.ui.sizeName
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
internal fun WallControls(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    view: (IntSize) -> WallView?,
    modifier: Modifier = Modifier,
    viewWhileDragging: (HandleId, IntSize) -> WallView? = { _, space -> view(space) },
    handles: List<Handle> = state.scene.handles,
    wallHandles: Boolean = false,
    highlight: Dimension? = null,
    onDimension: (Dimension) -> Unit = {},
    canvas: @Composable BoxScope.() -> Unit,
) {
    val latest by rememberUpdatedState(state)
    val latestView by rememberUpdatedState(view)
    val latestDragView by rememberUpdatedState(viewWhileDragging)
    val grabsWall by rememberUpdatedState(wallHandles)
    val send by rememberUpdatedState(onAction)
    val openDimension by rememberUpdatedState(onDimension)
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    LaunchedEffect(state.activeGuide) {
        if (state.activeGuide != null) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }
    LaunchedEffect(state.crossingGuide) {
        if (state.crossingGuide != null) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    val placed = handles.associate { it.id to it.at }
    val format = remember(state.design.units) { MeasurementFormat(system = state.design.units.toTapeline()) }
    val warnings = state.problems.map { it.message(state.design, format) }
    val grips =
        state.scene.handles.filter {
            when (val id = it.id) {
                HandleId.WallWidth, HandleId.WallHeight -> wallHandles
                else -> it.gripped && state.selects(id)
            }
        }
    val valued = (grips + listOfNotNull(state.draggedHandle)).distinctBy { it.id }
    val lit =
        highlight
            ?: state.scrubbing?.let { measurement -> state.selection?.let { Dimension.Of(it, measurement) } }

    Layout(
        modifier =
            modifier.pointerInput(Unit) {
                selectOrDrag(
                    { latest },
                    { latestView(size) },
                    { latestDragView(it, size) },
                    { it.gripped && it.id.grabbable(latest.selection, latest.selectedOpening, grabsWall) },
                ) { send(it) }
            },
        content = {
            Box(Modifier.fillMaxSize().layoutId(CANVAS_SLOT), content = canvas)
            grips.forEach { handle ->
                HandleGrip(
                    handle.gripAxes,
                    handle.id == state.dragging,
                    handle.id.displayName,
                    Modifier
                        .layoutId(handle.id)
                        .reservedFromBackGesture(with(density) { TouchReach.toPx() })
                        .adjustable(handle, handle.shownValue(state) { it.spoken(format) }, send),
                    highlighted = lit != null && state.dimensionOf(handle.id) == lit,
                )
            }
            valued.forEach { handle ->
                val dimension = state.dimensionOf(handle.id)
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
            canvas.place(0, 0)
            val wall = view(IntSize(canvas.width, canvas.height))
            if (wall != null) {
                fun Handle.drawnAt() = placed[id] ?: at

                fun onCanvas(handle: Handle) =
                    wall.toScreen(handle.drawnAt()).let {
                        it.x in
                            0f..canvas.width.toFloat() &&
                            it.y in 0f..canvas.height.toFloat()
                    }
                placedGrips.filter { (handle, _) -> onCanvas(handle) }.forEach { (handle, grip) ->
                    val at = gripCentre(wall, handle, handle.drawnAt(), IntSize(canvas.width, canvas.height))
                    grip.place((at.x - grip.width / 2f).roundToInt(), (at.y - grip.height / 2f).roundToInt())
                }
                pills.filter { (handle, _) -> onCanvas(handle) }.forEach { (handle, pill) ->
                    val at = gripCentre(wall, handle, handle.drawnAt(), IntSize(canvas.width, canvas.height))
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
    return when (val handle = id) {
        is HandleId.CrownDrop -> {
            (spec as? Crown)?.drop?.let(written)
        }

        is HandleId.BoxCount, is HandleId.TopMargin, is HandleId.RowSplit -> {
            (spec as? PictureFrame)?.shownAt(handle, written)
        }

        is HandleId.ShelvesPosition, is HandleId.ShelfWidth, is HandleId.ShelfGap -> {
            (spec as? Shelves)?.shownAt(handle, moving = state.dragging == handle, written)
        }

        is HandleId.BuiltInPosition, is HandleId.BuiltInWidth -> {
            (spec as? BuiltIn)?.placeAt(handle)?.let(written)
        }

        is HandleId.FurnishingPosition, is HandleId.FurnishingWidth -> {
            (spec as? FurnishingSpec)?.shownAt(handle, moving = state.dragging == handle, written)
        }

        is HandleId.MantelShelf -> {
            (spec as? Mantel)?.rise?.let(written)
        }

        is HandleId.OpeningPosition -> {
            state.design
                .opening(handle.opening)
                ?.let {
                    val across = written(it.left)
                    if (crossing == null) across else "$across across, ${written(it.bottom)} up"
                }
        }

        is HandleId.OpeningWidth, is HandleId.OpeningHeight, is HandleId.TileWidth -> {
            state.design
                .opening(handle.opening)
                ?.sizeAt(handle)
                ?.let(written)
        }

        else -> {
            null
        }
    } ?: written(value)
}

private fun PictureFrame.shownAt(
    handle: HandleId,
    written: (Length) -> String,
): String? =
    when (handle) {
        is HandleId.BoxCount -> boxes(boxCount)
        is HandleId.TopMargin -> written(topMargin)
        is HandleId.RowSplit -> upperRowHeights.getOrNull(handle.split)?.let(written)
        else -> null
    }

private fun FurnishingSpec.shownAt(
    handle: HandleId,
    moving: Boolean,
    written: (Length) -> String,
): String =
    when {
        handle is HandleId.FurnishingPosition && standsOnFloor -> written(left)
        handle is HandleId.FurnishingPosition && moving -> "${written(left)} across, ${written(bottom)} up"
        handle is HandleId.FurnishingPosition -> written(bottom)
        this is Television -> sizeName
        this is Speakers && isPair -> written(gap)
        else -> written(width)
    }

private fun BuiltIn.placeAt(handle: HandleId): Length = if (handle is HandleId.BuiltInWidth) width else left

private fun Shelves.shownAt(
    handle: HandleId,
    moving: Boolean,
    written: (Length) -> String,
): String? =
    when (handle) {
        is HandleId.ShelfWidth -> written(width)
        is HandleId.ShelfGap -> written(gap)
        is HandleId.ShelvesPosition if moving -> "${written(left)} across, ${written(bottom)} up"
        is HandleId.ShelvesPosition -> written(bottom)
        else -> null
    }

private fun Opening.sizeAt(handle: HandleId.OfOpening): Length =
    when (handle) {
        is HandleId.OpeningPosition -> left
        is HandleId.OpeningSill -> bottom
        is HandleId.OpeningWidth -> width
        is HandleId.OpeningHeight -> height
        is HandleId.TileWidth -> tileBorder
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

internal fun Scene.crossing(handle: Handle): Handle? = handles.firstOrNull { it.id == handle.crossing }

private val Handle.gripHalfHeight: Dp get() = if (crossing == null) GripHalf else FreeGripHalf

private val Handle.gripAxes: Set<Axis> get() = if (crossing == null) setOf(axis) else setOf(axis, axis.crossing)

private val Length.inches: Float get() = (ticks.toDouble() / Length.TICKS_PER_INCH).toFloat()

private fun EditorState.dimensionOf(handle: HandleId): Dimension? {
    val layer = handle.layer?.let(design::layer) ?: return handle.dimension
    val furnishing = layer.spec as? FurnishingSpec ?: return handle.dimension
    val measurement =
        when {
            handle !is HandleId.FurnishingWidth && furnishing.standsOnFloor -> Measurement.FURNISHING_FROM_LEFT
            handle !is HandleId.FurnishingWidth -> Measurement.FURNISHING_FROM_FLOOR
            furnishing is Television -> Measurement.SCREEN_SIZE
            furnishing is Speakers && furnishing.isPair -> Measurement.FURNISHING_GAP
            else -> Measurement.FURNISHING_WIDTH
        }
    return Dimension.Of(layer.id, measurement)
}

internal val HandleId.dimension: Dimension?
    get() =
        when (this) {
            HandleId.WallWidth -> {
                Dimension.WallWidth
            }

            HandleId.WallHeight -> {
                Dimension.WallHeight
            }

            is HandleId.BaseboardHeight -> {
                Dimension.Of(layer, Measurement.BASEBOARD_HEIGHT)
            }

            is HandleId.ChairRailHeight -> {
                Dimension.Of(layer, Measurement.RAIL_CENTER_HEIGHT)
            }

            is HandleId.CrownDrop -> {
                Dimension.Of(layer, Measurement.CROWN_DROP)
            }

            is HandleId.SideMargin -> {
                Dimension.Of(layer, Measurement.SIDE_MARGIN)
            }

            is HandleId.BoxGap -> {
                Dimension.Of(layer, Measurement.BOX_GAP)
            }

            is HandleId.TopMargin -> {
                Dimension.Of(layer, Measurement.TOP_MARGIN)
            }

            is HandleId.BottomMargin -> {
                Dimension.Of(layer, Measurement.BOTTOM_MARGIN)
            }

            is HandleId.PanelTop -> {
                Dimension.Of(layer, Measurement.PANEL_HEIGHT)
            }

            is HandleId.BattenSpacing -> {
                Dimension.Of(layer, Measurement.BATTEN_SPACING)
            }

            is HandleId.RowSpacing -> {
                Dimension.Of(layer, Measurement.ROW_SPACING)
            }

            is HandleId.SlatGap -> {
                Dimension.Of(layer, Measurement.SLAT_GAP)
            }

            is HandleId.BoardFace -> {
                Dimension.Of(layer, Measurement.BOARD_FACE)
            }

            is HandleId.ShelvesPosition, is HandleId.ShelvesHeight -> {
                layer?.let { Dimension.Of(it, Measurement.SHELVES_FROM_FLOOR) }
            }

            is HandleId.ShelfWidth -> {
                Dimension.Of(layer, Measurement.SHELF_WIDTH)
            }

            is HandleId.ShelfGap -> {
                Dimension.Of(layer, Measurement.SHELF_GAP)
            }

            is HandleId.BuiltInPosition -> {
                Dimension.Of(layer, Measurement.BUILT_IN_FROM_LEFT)
            }

            is HandleId.BuiltInWidth -> {
                Dimension.Of(layer, Measurement.BUILT_IN_WIDTH)
            }

            is HandleId.BuiltInHeight -> {
                Dimension.Of(layer, Measurement.BUILT_IN_HEIGHT)
            }

            is HandleId.CabinetHeight -> {
                Dimension.Of(layer, Measurement.CABINET_HEIGHT)
            }

            is HandleId.MantelShelf -> {
                Dimension.Of(layer, Measurement.MANTEL_RISE)
            }

            is HandleId.BeadSpacing -> {
                Dimension.Of(layer, Measurement.BEAD_SPACING)
            }

            is HandleId.FurnishingPosition, is HandleId.FurnishingHeight, is HandleId.FurnishingWidth,
            is HandleId.BoxCount, is HandleId.RowSplit, is HandleId.OfOpening,
            -> {
                null
            }
        }

private data class PillSlot(
    val handle: HandleId,
)

private fun boxes(count: Int): String = if (count == 1) "1 box" else "$count boxes"

internal fun Density.gripCentre(
    view: WallView,
    handle: Handle,
    at: Point,
    canvas: IntSize,
): Offset {
    val centre = view.toScreen(at).toOffset()
    val clearance = handle.gripClearance ?: return keptOn(canvas, handle, centre)
    val half = FreeGripHalf.toPx()
    val aside = Offset(view.toScreen(at.copy(x = at.x + clearance)).x - centre.x + SideGripGap.toPx() + half, 0f)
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

internal fun EditorState.selects(handle: HandleId): Boolean =
    when (handle) {
        is HandleId.OfOpening -> handle.opening == selectedOpening
        else -> handle.layer != null && handle.layer == selection
    }

private val Axis.crossing: Axis
    get() =
        when (this) {
            Axis.VERTICAL -> Axis.HORIZONTAL
            Axis.HORIZONTAL -> Axis.VERTICAL
        }

internal const val WARNINGS = "warnings"

private const val CANVAS_SLOT = "canvas"
private const val WARNINGS_SLOT = "warnings"

private val PillGap = 4.dp
private val EdgeGap = 5.dp
private val GripHalf = 8.dp
internal val FreeGripHalf = 14.dp
private val SideGripGap = 4.dp
internal val TouchReach = 24.dp

@Preview
@Composable
private fun WallControlsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(selection = SampleDesigns.chairRail)
        val density = LocalDensity.current
        WallControls(
            state,
            onAction = {},
            view = {
                with(density) { wallViewport(state.scene.bounds, it.width.toFloat(), it.height.toFloat()) }
            },
            modifier = Modifier.size(400.dp, 300.dp),
        ) { WallCanvas(state.scene, state.design.units, Modifier.fillMaxSize()) }
    }

@Preview
@Composable
private fun WarningsPreview() = TrimLabPreview { Warnings(listOf("The boxes don't fit"), Modifier) }
