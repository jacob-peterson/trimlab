package io.github.jacobpeterson.trimlab.ui

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.scene.HandleId

sealed interface EditorIntent {
    data class Select(val layer: LayerId?) : EditorIntent

    data class AddLayer(val spec: TrimSpec, val color: Rgb = TrimLayer.DefaultColor) : EditorIntent

    data class SetWall(val width: Length, val height: Length) : EditorIntent

    data class BeginDrag(val handle: HandleId) : EditorIntent

    data class DragTo(val handle: HandleId, val value: Length, val pull: Length) : EditorIntent

    data object EndDrag : EditorIntent

    data object Undo : EditorIntent

    data object Redo : EditorIntent
}
