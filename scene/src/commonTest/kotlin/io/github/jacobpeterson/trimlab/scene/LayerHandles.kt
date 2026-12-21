package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.trimlab.scene.handles.Handle

val Scene.layerHandles: List<Handle> get() = handles.filter { it.id.layer != null }

val Scene.overTheWall: List<SceneElement> get() =
    elements
        .dropWhile {
            it !is SceneElement.Light
        }.drop(1)
        .dropLast(ROOM_ELEMENTS)

private const val ROOM_ELEMENTS = 2
