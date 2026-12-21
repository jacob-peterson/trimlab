package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.handles.Handle

val Scene.layerHandles: List<Handle> get() = handles.filter { it.id.layer != null }
