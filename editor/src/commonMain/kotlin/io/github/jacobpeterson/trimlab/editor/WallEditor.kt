package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.cutlist.cutList
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.layout.layout
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.allows
import io.github.jacobpeterson.trimlab.model.freshLayerId
import io.github.jacobpeterson.trimlab.model.measurementsOf
import io.github.jacobpeterson.trimlab.model.newOpening
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.model.validate
import io.github.jacobpeterson.trimlab.model.withTrim
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.handles.withRoomFor
import io.github.jacobpeterson.trimlab.scene.keepingTexturesOf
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

    val reachablePhotos: Set<Int> get() = history.all.mapTo(mutableSetOf()) { it.photo }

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

    fun beginDrag(handle: HandleId) {
        settleDrag()
        val grabbed =
            _state.value.scene.handles
                .firstOrNull { it.id == handle } ?: return
        drag =
            Drag(
                handle,
                start = design,
                from = grabbed.value,
                design = design,
                guide = null,
                scrub = null,
                crossingFrom =
                    _state.value.scene.handles
                        .firstOrNull { it.id == grabbed.crossing }
                        ?.value,
            )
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
        val moved =
            if (crossed ==
                null
            ) {
                along
            } else {
                along.moved(crossing.id, current.crossingFrom ?: crossing.value, crossed.value)
            }
        drag =
            current.copy(
                design = moved.withFramesRefittedFrom(current.start),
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
        drag = current.copy(design = moved.withFramesRefittedFrom(current.start))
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

    fun endScrub() {
        if (drag?.scrub != null) endDrag()
    }

    fun cancelScrub() {
        if (drag?.scrub != null) cancelDrag()
    }

    fun undo() = move { undo() }

    fun redo() = move { redo() }

    internal fun edit(next: WallDesign) {
        settleDrag()
        history = history.record(history.present.copy(design = next.withFramesRefittedFrom(design)))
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
        _state.value = snapshot(_state.value.scene)
    }

    private fun snapshot(before: Scene? = null): EditorState {
        val layout = design.layout()
        val scene = sceneBuilder.build(design, layout)
        return EditorState(
            design = design,
            scene = before?.let(scene::keepingTexturesOf) ?: scene,
            cutList = design.cutList(layout),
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
    }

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
        val crossingFrom: Length? = null,
    )

    private data class Scrub(
        val layer: LayerId,
        val measurement: Measurement,
    )
}

private val Wall.bounds: Rect get() = Rect(Length.Zero, Length.Zero, width, height)
