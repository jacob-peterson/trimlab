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
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Owns one [WallDesign] while it is edited. The UI sends intents and renders
 * [state]. Every intent that changes the design is one undo entry; selecting
 * is not. Intents are expected on the main thread, one at a time.
 */
class WallEditor(initial: WallDesign, private val sceneBuilder: SceneBuilder = SceneBuilder()) {
    private var history = UndoStack(initial)
    private val design: WallDesign get() = history.present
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

    fun undo() = move(history.undo())

    fun redo() = move(history.redo())

    private fun edit(next: WallDesign) {
        history = history.record(next)
        publish()
    }

    private fun move(to: UndoStack<WallDesign>) {
        history = to
        if (design.layers.none { it.id == selection }) selection = null
        publish()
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
        scene = sceneBuilder.build(design.layout()),
        problems = design.validate(),
        selection = selection,
        canUndo = history.canUndo,
        canRedo = history.canRedo,
    )

    companion object {
        val TrimWhite = Rgb(0xFAF8F4)
    }
}
