package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.trimlab.cutlist.CutList
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.DesignProblem
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.HandleId

data class EditorState(
    val design: WallDesign,
    val scene: Scene,
    val cutList: CutList,
    val problems: List<DesignProblem>,
    val selection: LayerId?,
    val selectedOpening: OpeningId?,
    val activeGuide: Guide?,
    val crossingGuide: Guide?,
    val dragging: HandleId?,
    val scrubbing: Measurement?,
    val frame: Rect,
    val canUndo: Boolean,
    val canRedo: Boolean,
    val photoVersion: Int,
)
