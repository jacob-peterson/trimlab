package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.model.validate
import io.github.jacobpeterson.trimlab.scene.Guide
import io.github.jacobpeterson.trimlab.scene.HandleId
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Not thread-safe: call it only from the main thread. */
class WallEditor(initial: WallDesign, private val sceneBuilder: SceneBuilder = SceneBuilder()) {
    private var history = UndoStack(initial)
    private var drag: Drag? = null
    private val design: WallDesign get() = drag?.design ?: history.present
    private var selection: LayerId? = null

    private val _state = MutableStateFlow(snapshot())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    fun select(layer: LayerId?) {
        if (layer != null && design.layers.none { it.id == layer }) return
        selection = layer
        publish()
    }

    fun addLayer(spec: TrimSpec, color: Rgb = TrimLayer.DefaultColor) {
        val layer = TrimLayer(freshId(spec), spec, color)
        selection = layer.id
        edit(design.copy(layers = design.layers + layer))
    }

    fun deleteLayer(layer: LayerId) {
        if (design.layers.none { it.id == layer }) return
        if (selection == layer) selection = null
        edit(design.copy(layers = design.layers.filterNot { it.id == layer }))
    }

    fun setWall(width: Length, height: Length) {
        edit(design.copy(wall = Wall(width, height)))
    }

    fun setMeasurement(layer: LayerId, measurement: Measurement, value: Length) {
        edit(design.withMeasurement(layer, measurement, value) ?: return)
    }

    fun beginDrag(handle: HandleId) {
        settleDrag()
        if (_state.value.scene.handles.none { it.id == handle }) return
        drag = Drag(handle, design, guide = null)
    }

    fun dragTo(handle: HandleId, value: Length, pull: Length) {
        val current = drag?.takeIf { it.handle == handle } ?: return
        val snapped = _state.value.scene.handles.firstOrNull { it.id == handle }?.snap(value, pull) ?: return
        drag = current.copy(design = design.moved(handle, snapped.value), guide = snapped.guide)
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

    private fun edit(next: WallDesign) {
        settleDrag()
        history = history.record(next)
        publish()
    }

    private fun move(step: UndoStack<WallDesign>.() -> UndoStack<WallDesign>) {
        settleDrag()
        history = history.step()
        if (design.layers.none { it.id == selection }) selection = null
        publish()
    }

    private fun settleDrag() {
        drag?.let { history = history.record(it.design) }
        drag = null
    }

    private fun freshId(spec: TrimSpec): LayerId {
        val base = when (spec) {
            is Baseboard -> "baseboard"
            is ChairRail -> "chair-rail"
        }
        val taken = design.layers.mapTo(mutableSetOf()) { it.id.value }
        val name = generateSequence(1) { it + 1 }
            .map { n -> if (n == 1) base else "$base-$n" }
            .first { it !in taken }
        return LayerId(name)
    }

    private fun publish() {
        _state.value = snapshot()
    }

    private fun snapshot() = EditorState(
        design = design,
        scene = sceneBuilder.build(design),
        problems = design.validate(),
        selection = selection,
        activeGuide = drag?.guide,
        canUndo = history.canUndo,
        canRedo = history.canRedo,
    )

    private data class Drag(val handle: HandleId, val design: WallDesign, val guide: Guide?)
}

private fun WallDesign.moved(handle: HandleId, value: Length): WallDesign = when (handle) {
    is HandleId.ChairRailHeight -> withMeasurement(handle.layer, Measurement.RAIL_CENTER_HEIGHT, value) ?: this
}

private fun WallDesign.withMeasurement(layer: LayerId, measurement: Measurement, value: Length): WallDesign? {
    val spec = layers.firstOrNull { it.id == layer }?.spec?.with(measurement, value) ?: return null
    return copy(layers = layers.map { if (it.id == layer) it.copy(spec = spec) else it })
}

private fun TrimSpec.with(measurement: Measurement, value: Length): TrimSpec? = when (this) {
    is Baseboard -> when (measurement) {
        Measurement.BASEBOARD_HEIGHT -> copy(height = value)
        else -> null
    }
    is ChairRail -> when (measurement) {
        Measurement.RAIL_CENTER_HEIGHT -> copy(centerHeight = value)
        Measurement.RAIL_HEIGHT -> copy(railHeight = value)
        else -> null
    }
}
