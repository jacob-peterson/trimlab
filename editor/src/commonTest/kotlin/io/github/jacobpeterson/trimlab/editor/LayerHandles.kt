package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.trimlab.scene.Handle
import io.github.jacobpeterson.trimlab.scene.Scene

val Scene.layerHandles: List<Handle> get() = handles.filter { it.id.layer != null }
