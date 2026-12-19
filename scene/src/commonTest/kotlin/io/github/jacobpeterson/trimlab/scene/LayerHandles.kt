package io.github.jacobpeterson.trimlab.scene

val Scene.layerHandles: List<Handle> get() = handles.filter { it.id.layer != null }
