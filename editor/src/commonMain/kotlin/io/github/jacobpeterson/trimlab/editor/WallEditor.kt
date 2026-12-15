package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.layout
import io.github.jacobpeterson.trimlab.model.LayerId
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
import io.github.jacobpeterson.trimlab.scene.snapGrid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Owns one [WallDesign] while it is edited. The UI sends intents and renders
 * [state]. Every intent that changes the design is one undo entry, and so is
 * a whole drag from [beginDrag] to [endDrag]; selecting is not. Intents are
 * expected on the main thread, one at a time.
 */
class WallEditor(initial: WallDesign, private val sceneBuilder: SceneBuilder = SceneBuilder()) {
    private var history = UndoStack(initial)
    private var drag: Drag? = null
    private val design: WallDesign get() = drag?.design ?: history.present
    private var selection: LayerId? = null

    private val _state = MutableStateFlow(snapshot())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    /** Selects [layer], or clears the selection when it is null. A layer the design does not have is ignored. */
    fun select(layer: LayerId?) {
        if (layer != null && design.layers.none { it.id == layer }) return
        selection = layer
        publish()
    }

    /** Adds a layer of [spec] on top of the others and selects it. */
    fun addLayer(spec: TrimSpec, color: Rgb = TrimWhite) {
        val layer = TrimLayer(freshId(spec), spec, color)
        selection = layer.id
        edit(design.copy(layers = design.layers + layer))
    }

    fun setWall(width: Length, height: Length) {
        edit(design.copy(wall = Wall(width, height)))
    }

    /** Starts dragging [handle]. A handle the scene does not have is ignored. Any drag already under way ends first. */
    fun beginDrag(handle: HandleId) {
        settleDrag()
        if (_state.value.scene.handles.none { it.id == handle }) return
        drag = Drag(handle, design, guide = null)
    }

    /**
     * Moves the dragged [handle] to [value], snapped by the handle's rules with
     * guides reaching [pull] and held within its range. Does nothing unless
     * [handle] is the one being dragged.
     */
    fun dragTo(handle: HandleId, value: Length, pull: Length) {
        val current = drag?.takeIf { it.handle == handle } ?: return
        val snapped = _state.value.scene.handles.firstOrNull { it.id == handle }?.snap(value, pull) ?: return
        drag = current.copy(design = design.moved(handle, snapped.value), guide = snapped.guide)
        publish()
    }

    /** Ends the drag, recording wherever it got to as one undo entry. */
    fun endDrag() {
        if (drag == null) return
        settleDrag()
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
        scene = sceneBuilder.build(design.layout(), design.units.snapGrid),
        problems = design.validate(),
        selection = selection,
        activeGuide = drag?.guide,
        canUndo = history.canUndo,
        canRedo = history.canRedo,
    )

    private data class Drag(val handle: HandleId, val design: WallDesign, val guide: Guide?)

    companion object {
        val TrimWhite = Rgb(0xFAF8F4)
    }
}

private fun WallDesign.moved(handle: HandleId, value: Length): WallDesign = when (handle) {
    is HandleId.ChairRailHeight -> copy(
        layers = layers.map { layer ->
            val spec = layer.spec
            if (layer.id == handle.layer && spec is ChairRail) layer.copy(spec = spec.copy(centerHeight = value)) else layer
        },
    )
}
