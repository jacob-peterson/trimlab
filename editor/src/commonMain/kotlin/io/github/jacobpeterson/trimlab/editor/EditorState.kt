package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.trimlab.model.DesignProblem
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.scene.Scene

/** Everything the UI draws for one moment of editing, derived from [design] in one go so the parts never disagree. */
data class EditorState(
    val design: WallDesign,
    val scene: Scene,
    val problems: List<DesignProblem>,
    val selection: LayerId?,
    val canUndo: Boolean,
    val canRedo: Boolean,
)
