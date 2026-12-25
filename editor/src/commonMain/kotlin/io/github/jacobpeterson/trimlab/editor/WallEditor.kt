package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.cutlist.Surface
import io.github.jacobpeterson.trimlab.cutlist.cutList
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.PhotoLight
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.allows
import io.github.jacobpeterson.trimlab.model.arranged
import io.github.jacobpeterson.trimlab.model.ceiling
import io.github.jacobpeterson.trimlab.model.measurementsOf
import io.github.jacobpeterson.trimlab.model.newOpening
import io.github.jacobpeterson.trimlab.model.repainted
import io.github.jacobpeterson.trimlab.model.spanOf
import io.github.jacobpeterson.trimlab.model.trim.Balance
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.DeviceSpec
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.MoldingSpec
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.model.trim.WainscotSpec
import io.github.jacobpeterson.trimlab.model.validate
import io.github.jacobpeterson.trimlab.model.withTrim
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.handles.snapGrid
import io.github.jacobpeterson.trimlab.scene.handles.withRoomFor
import io.github.jacobpeterson.trimlab.scene.view.WallHole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class WallEditor(
    initial: WallDesign,
    private val sceneBuilder: SceneBuilder = SceneBuilder(),
) {
    private var history = UndoStack(Version(initial))
    private var photoVersions = 0
    private var drag: Drag? = null
    private val design: WallDesign get() = drag?.design ?: history.present.design
    private var selection: LayerId? = null
    private var selectedOpening: OpeningId? = null

    private val _state = MutableStateFlow(snapshot())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    fun open(design: WallDesign) {
        drag = null
        history = UndoStack(Version(design))
        photoVersions = 0
        selection = null
        selectedOpening = null
        publish()
    }

    fun select(layer: LayerId?) {
        if (layer != null && design.layer(layer) == null) return
        selection = layer
        selectedOpening = null
        publish()
    }

    fun selectOpening(opening: OpeningId?) {
        if (opening != null && design.opening(opening) == null) return
        selectedOpening = opening
        selection = null
        publish()
    }

    fun addLayer(
        spec: TrimSpec,
        finish: Finish = spec.kind.usualFinish ?: Finish.Painted(TrimLayer.DefaultColor),
    ) {
        val layer = TrimLayer(design.freshLayerId(spec), spec, finish)
        selection = layer.id
        selectedOpening = null
        edit(design.withTrim(layer))
    }

    fun addOpening(
        kind: OpeningKind,
        color: Rgb = kind.defaultColor,
    ) {
        val opening = design.newOpening(kind, color)
        selection = null
        selectedOpening = opening.id
        edit(design.copy(openings = design.openings + opening))
    }

    fun addOpeningsAt(holes: List<WallHole>) {
        val next = design.withOpeningsAt(holes)
        if (next != design) edit(next)
    }

    fun deleteOpening(opening: OpeningId) {
        if (design.opening(opening) == null) return
        if (selectedOpening == opening) selectedOpening = null
        edit(design.copy(openings = design.openings.filterNot { it.id == opening }))
    }

    fun deleteLayer(layer: LayerId) {
        if (design.layer(layer) == null) return
        if (selection == layer) selection = null
        edit(design.copy(layers = design.layers.filterNot { it.id == layer }))
    }

    fun clear(evenIfBlank: Boolean = false) {
        selection = null
        selectedOpening = null
        settleDrag()
        val cleared = design.cleared()
        if (evenIfBlank || cleared != design) {
            history = history.record(Version(cleared, ++photoVersions))
        }
        publish()
    }

    fun changePhoto(wall: Wall? = null) {
        settleDrag()
        history = history.record(Version(wall?.let(design::stretchedTo) ?: design, ++photoVersions))
        publish()
    }

    fun setWall(
        width: Length,
        height: Length,
        openingsStretch: Boolean = false,
    ) {
        val wall = Wall(width, height)
        edit(if (openingsStretch) design.stretchedTo(wall) else design.copy(wall = wall))
    }

    fun setColor(
        surface: Surface,
        color: Rgb,
    ) {
        val next =
            when (surface) {
                Surface.Wall -> design.copy(wallColor = color)
                Surface.LowerWall -> design.withLowerWall(color = color)
                is Surface.Layer -> design.withLayer(surface.id) { it.copy(finish = it.finish.repainted(color)) }
                is Surface.Opening -> design.withOpening(surface.id) { it.copy(color = color) }
            } ?: return
        edit(next)
    }

    fun setOverPhoto(
        surface: Surface,
        shown: Boolean,
    ) {
        val next =
            when (surface) {
                Surface.Wall, Surface.LowerWall -> design.copy(wallOverPhoto = shown)
                is Surface.Layer -> design.withLayer(surface.id) { it.copy(overPhoto = shown) }
                is Surface.Opening -> design.withOpening(surface.id) { it.copy(overPhoto = shown) }
            } ?: return
        edit(next)
    }

    fun setMeasurement(
        layer: LayerId,
        measurement: Measurement,
        value: Length,
    ) {
        if (!design.allows(layer, measurement, value)) return
        edit(design.withMeasurement(layer, measurement, value) ?: return)
    }

    fun setRegion(
        layer: LayerId,
        region: Region,
    ) {
        edit(design.withSpec(layer) { (it as? PanelSpec)?.withRegion(region) } ?: return)
    }

    fun setBalance(
        layer: LayerId,
        balance: Balance,
    ) {
        edit(design.withSpec(layer) { (it as? Shiplap)?.copy(balance = balance) } ?: return)
    }

    fun setProfile(
        layer: LayerId,
        profile: Profile,
    ) {
        edit(design.withSpec(layer) { (it as? MoldingSpec)?.withProfile(profile) } ?: return)
    }

    fun setBoxRows(
        layer: LayerId,
        rows: Int,
    ) {
        val frame = design.layer(layer)?.spec as? PictureFrame ?: return
        val span = design.spanOf(frame.region) ?: return
        val height = span.endInclusive - span.start
        if (rows > frame.rows && rows > frame.mostRowsIn(height)) return
        val stacked = frame.withRows(rows, height)
        val next = stacked.copy(upperRowHeights = stacked.upperRowHeights.map { it.roundTo(design.units.snapGrid) })
        if (next == frame) return
        edit(design.withSpec(layer) { next } ?: return)
    }

    fun beginDrag(handle: HandleId) {
        settleDrag()
        val grabbed =
            _state.value.scene.handles
                .firstOrNull { it.id == handle } ?: return
        drag = Drag(handle, start = design, from = grabbed.value, design = design, guide = null, scrub = null)
        if (design.wall.bounds.withRoomFor(handle) != design.wall.bounds) publish()
    }

    fun dragTo(
        handle: HandleId,
        value: Length,
        pull: Length,
        across: Length? = null,
    ) {
        val current = drag?.takeIf { it.handle != null && it.handle == handle } ?: return
        val handles = _state.value.scene.handles
        val grabbed = handles.firstOrNull { it.id == handle } ?: return
        val snapped = grabbed.snap(value, pull)
        val along = current.start.moved(handle, current.from, snapped.value)
        val crossing = across?.let { handles.firstOrNull { it.id == grabbed.crossing } }
        val crossed = crossing?.snap(across, pull)
        val moved = if (crossed == null) along else along.moved(crossing.id, crossing.value, crossed.value)
        drag =
            current.copy(
                design = moved.withRowsRefittedFrom(current.start),
                guide = snapped.guide,
                crossingGuide = crossed?.guide,
            )
        publish()
    }

    fun setHandle(
        handle: HandleId,
        to: Length,
    ) {
        val grabbed =
            _state.value.scene.handles
                .firstOrNull { it.id == handle } ?: return
        val next = design.moved(handle, grabbed.value, to.coerceIn(grabbed.range))
        if (next != design) edit(next)
    }

    fun stepHandle(
        handle: HandleId,
        steps: Int,
    ) {
        val grabbed =
            _state.value.scene.handles
                .firstOrNull { it.id == handle } ?: return
        val to =
            if (handle is HandleId.BoxCount) {
                val frame = design.layer(handle.layer)?.spec as? PictureFrame ?: return
                grabbed.value + frame.boxWidthIn(design.wall.width) * steps
            } else {
                grabbed.snap(grabbed.value + grabbed.rules.step * steps, Length.Zero).value
            }
        val next = design.moved(handle, grabbed.value, to)
        if (next != design) edit(next)
    }

    fun beginScrub(
        layer: LayerId,
        measurement: Measurement,
    ) {
        settleDrag()
        if (design.layer(layer)?.let { measurement in design.measurementsOf(it) } != true) {
            return
        }
        drag =
            Drag(
                handle = null,
                start = design,
                from = Length.Zero,
                design = design,
                guide = null,
                scrub = Scrub(layer, measurement),
            )
        publish()
    }

    fun scrubTo(value: Length) {
        val current = drag ?: return
        val scrub = current.scrub ?: return
        if (!current.start.allows(scrub.layer, scrub.measurement, value)) return
        val moved = current.start.withMeasurement(scrub.layer, scrub.measurement, value) ?: return
        drag = current.copy(design = moved.withRowsRefittedFrom(current.start))
        publish()
    }

    fun endDrag() {
        if (drag == null) return
        settleDrag()
        publish()
    }

    fun cancelDrag() {
        if (drag == null) return
        drag = null
        publish()
    }

    fun undo() = move { undo() }

    fun redo() = move { redo() }

    internal fun edit(next: WallDesign) {
        settleDrag()
        history = history.record(history.present.copy(design = next.withRowsRefittedFrom(design)))
        publish()
    }

    private fun move(step: UndoStack<Version>.() -> UndoStack<Version>) {
        settleDrag()
        history = history.step()
        if (selection?.let(design::layer) == null) selection = null
        if (selectedOpening?.let(design::opening) == null) selectedOpening = null
        publish()
    }

    private fun settleDrag() {
        drag?.let { history = history.record(history.present.copy(design = it.design)) }
        drag = null
    }

    private fun publish() {
        _state.value = snapshot()
    }

    private fun snapshot() =
        EditorState(
            design = design,
            scene = sceneBuilder.build(design),
            cutList = design.cutList(),
            problems = design.validate(),
            selection = selection,
            selectedOpening = selectedOpening,
            activeGuide = drag?.guide,
            crossingGuide = drag?.crossingGuide,
            dragging = drag?.handle,
            scrubbing = drag?.scrub?.measurement,
            frame =
                drag?.let {
                    it.start.wall.bounds
                        .withRoomFor(it.handle)
                } ?: design.wall.bounds,
            canUndo = history.canUndo,
            canRedo = history.canRedo,
            photoVersion = history.present.photo,
        )

    private data class Version(
        val design: WallDesign,
        val photo: Int = 0,
    )

    private data class Drag(
        val handle: HandleId?,
        val start: WallDesign,
        val from: Length,
        val design: WallDesign,
        val guide: Guide?,
        val scrub: Scrub?,
        val crossingGuide: Guide? = null,
    )

    private data class Scrub(
        val layer: LayerId,
        val measurement: Measurement,
    )
}

fun WallEditor.setUnits(units: UnitSystem) {
    val design = state.value.design
    edit(design.copy(units = units))
}

fun WallEditor.setFinish(
    layer: LayerId,
    finish: Finish,
) {
    edit(state.value.design.withLayer(layer) { it.copy(finish = finish) } ?: return)
}

fun WallEditor.setWallFinish(finish: WallFinish) = edit(state.value.design.copy(wallFinish = finish))

fun WallEditor.setBorderFinish(
    opening: OpeningId,
    finish: WallFinish?,
) {
    edit(state.value.design.withOpening(opening) { it.copy(borderFinish = finish) } ?: return)
}

fun WallEditor.setLowerWallFinish(finish: WallFinish) = edit(state.value.design.withLowerWall(finish = finish))

private fun WallDesign.withLowerWall(
    color: Rgb = lowerWallColor ?: wallColor,
    finish: WallFinish = if (lowerWallColor == null) wallFinish else lowerWallFinish,
) = copy(lowerWallColor = color, lowerWallFinish = finish)

fun WallEditor.setMantelStyle(
    layer: LayerId,
    style: MantelStyle,
) {
    val design = state.value.design
    edit(design.withSpec(layer) { (it as? Mantel)?.let { mantel -> Mantel.of(style, mantel.profile) } } ?: return)
}

fun WallEditor.setShelfCount(
    layer: LayerId,
    count: Int,
) {
    val design = state.value.design
    val next =
        design.withShelves(layer) { it.withCount(count, design.wall) }
            ?: design.withBuiltIn(layer) { it.withShelves(count) }
            ?: return
    if (next != design) edit(next)
}

fun WallEditor.setBuiltInStyle(
    layer: LayerId,
    style: BuiltInStyle,
) {
    val design = state.value.design
    val next = design.withBuiltIn(layer) { it.withStyle(style) } ?: return
    if (next != design) edit(next)
}

fun WallEditor.setBayCount(
    layer: LayerId,
    count: Int,
) {
    val design = state.value.design
    val next = design.withBuiltIn(layer) { it.withBays(count) } ?: return
    if (next != design) edit(next)
}

fun WallEditor.setSpeakerStyle(
    layer: LayerId,
    style: SpeakerStyle,
) {
    val design = state.value.design
    val next =
        design.withSpec(layer) { (it as? Speakers)?.let { speakers -> design.arranged(speakers.copy(style = style)) } }
    if (next != null && next != design) edit(next)
}

fun WallEditor.setPhotoLight(light: PhotoLight) = edit(state.value.design.copy(photoLight = light))

fun WallEditor.endScrub() {
    if (state.value.scrubbing != null) endDrag()
}

fun WallEditor.cancelScrub() {
    if (state.value.scrubbing != null) cancelDrag()
}

private fun WallDesign.moved(
    handle: HandleId,
    from: Length,
    to: Length,
): WallDesign =
    when (handle) {
        HandleId.WallWidth -> copy(wall = wall.copy(width = to))
        HandleId.WallHeight -> copy(wall = wall.copy(height = to))
        is HandleId.TopMargin -> withFrame(handle.layer) { it.copy(topMargin = it.topMargin - (to - from)) }
        is HandleId.BottomMargin -> withMeasurement(handle.layer, Measurement.BOTTOM_MARGIN, to)
        is HandleId.BaseboardHeight -> withMeasurement(handle.layer, Measurement.BASEBOARD_HEIGHT, to)
        is HandleId.ChairRailHeight -> withMeasurement(handle.layer, Measurement.RAIL_CENTER_HEIGHT, to)
        is HandleId.CrownDrop -> withMeasurement(handle.layer, Measurement.CROWN_DROP, wall.height - to)
        is HandleId.SideMargin -> withMeasurement(handle.layer, Measurement.SIDE_MARGIN, to)
        is HandleId.BoxGap -> withMeasurement(handle.layer, Measurement.BOX_GAP, to)
        is HandleId.PanelTop -> withMeasurement(handle.layer, Measurement.PANEL_HEIGHT, to)
        is HandleId.BattenSpacing -> withMeasurement(handle.layer, Measurement.BATTEN_SPACING, to)
        is HandleId.RowSpacing -> withMeasurement(handle.layer, Measurement.ROW_SPACING, to)
        is HandleId.SlatGap -> withMeasurement(handle.layer, Measurement.SLAT_GAP, to)
        is HandleId.BoardFace -> withMeasurement(handle.layer, Measurement.BOARD_FACE, to)
        is HandleId.BeadSpacing -> withMeasurement(handle.layer, Measurement.BEAD_SPACING, to)
        is HandleId.MantelShelf -> withSpec(handle.layer) { (it as? Mantel)?.run { copy(rise = rise + (to - from)) } }
        is HandleId.ShelvesPosition -> withShelves(handle.layer) { it.copy(left = to - it.width / 2) }
        is HandleId.ShelvesHeight -> withShelves(handle.layer) { it.copy(bottom = to) }
        is HandleId.ShelfWidth -> withShelves(handle.layer) { it.copy(width = to - it.left) }
        is HandleId.ShelfGap -> withShelves(handle.layer) { it.withLowestAt(to).evenlySpaced(units.snapGrid) }
        is HandleId.BuiltInPosition -> withBuiltIn(handle.layer) { it.copy(left = to - it.width / 2) }
        is HandleId.BuiltInWidth -> withBuiltIn(handle.layer) { it.withWidth(to - it.left) }
        is HandleId.BuiltInHeight -> withBuiltIn(handle.layer) { it.copy(height = to) }
        is HandleId.CabinetHeight -> withBuiltIn(handle.layer) { it.copy(cabinetHeight = to) }
        is HandleId.DevicePosition -> withDevice(handle.layer) { it.movedTo(left = it.left + (to - from)) }
        is HandleId.DeviceHeight -> withDevice(handle.layer) { it.movedTo(bottom = to) }
        is HandleId.DeviceWidth -> withDevice(handle.layer) { it.widenedTo((to - it.centre) * 2) }
        is HandleId.BoxCount -> withFrame(handle.layer) { it.widenedBy(to - from, wall.width) }
        is HandleId.RowSplit -> withFrame(handle.layer) { it.withSplitMoved(handle.split, to - from) }
        is HandleId.OpeningPosition -> withOpening(handle.opening) { it.copy(left = to - it.width / 2) }
        is HandleId.OpeningSill -> withOpening(handle.opening) { it.copy(bottom = to) }
        is HandleId.OpeningWidth -> withOpening(handle.opening) { it.copy(width = to - it.left) }
        is HandleId.OpeningHeight -> withOpening(handle.opening) { it.copy(height = to - it.bottom) }
        is HandleId.TileWidth -> withOpening(handle.opening) { it.copy(tileWidth = to - it.left) }
    } ?: this

private fun WallDesign.withBuiltIn(
    id: LayerId,
    change: (BuiltIn) -> BuiltIn,
): WallDesign? = withSpec(id) { (it as? BuiltIn)?.let(change) }

private fun WallDesign.withDevice(
    id: LayerId,
    change: (DeviceSpec) -> DeviceSpec,
): WallDesign? = withSpec(id) { (it as? DeviceSpec)?.let(change) }

private fun WallDesign.withShelves(
    id: LayerId,
    change: (Shelves) -> Shelves,
): WallDesign? = withSpec(id) { (it as? Shelves)?.let(change) }

private fun Shelves.evenlySpaced(grid: Precision): Shelves = copy(gap = gap.roundTo(grid))

private fun WallDesign.freshLayerId(spec: TrimSpec): LayerId {
    val base = spec.kind.slug
    val taken = layers.mapTo(mutableSetOf()) { it.id.value }
    val name =
        generateSequence(1) { it + 1 }
            .map { n -> if (n == 1) base else "$base-$n" }
            .first { it !in taken }
    return LayerId(name)
}

private fun WallDesign.withLayer(
    id: LayerId,
    change: (TrimLayer) -> TrimLayer,
): WallDesign? {
    if (layer(id) == null) return null
    return copy(layers = layers.map { if (it.id == id) change(it) else it })
}

private fun WallDesign.withOpening(
    id: OpeningId,
    change: (Opening) -> Opening,
): WallDesign? {
    if (opening(id) == null) return null
    return copy(openings = openings.map { if (it.id == id) change(it) else it })
}

private fun WallDesign.withFrame(
    layer: LayerId,
    change: (PictureFrame) -> PictureFrame?,
): WallDesign? = withSpec(layer) { (it as? PictureFrame)?.let(change) }

private fun WallDesign.withRowsRefittedFrom(before: WallDesign): WallDesign =
    copy(
        layers =
            layers.map { layer ->
                val frame = layer.spec as? PictureFrame ?: return@map layer
                val region = (before.layer(layer.id)?.spec as? PanelSpec)?.region ?: frame.region
                val from = before.spanOf(region) ?: return@map layer
                val to = spanOf(frame.region) ?: return@map layer
                val refitted =
                    frame.withRowsRefitted(
                        from.endInclusive - from.start,
                        to.endInclusive - to.start,
                        units.snapGrid,
                    )
                layer.copy(spec = refitted)
            },
    )

private fun WallDesign.withMeasurement(
    layer: LayerId,
    measurement: Measurement,
    value: Length,
): WallDesign? =
    withSpec(layer) {
        val fillsTheWall = measurement == Measurement.PANEL_HEIGHT && value >= ceiling()
        if (fillsTheWall && it is WainscotSpec) it.withTop(null) else it.withMeasurement(measurement, value)
    }

private fun WallDesign.withSpec(
    layer: LayerId,
    change: (TrimSpec) -> TrimSpec?,
): WallDesign? {
    val spec = layer(layer)?.spec?.let(change) ?: return null
    return copy(layers = layers.map { if (it.id == layer) it.copy(spec = spec) else it })
}

private val Wall.bounds: Rect get() = Rect(Length.Zero, Length.Zero, width, height)
