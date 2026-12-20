package io.github.jacobpeterson.trimlab.ui

import androidx.lifecycle.ViewModel
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.editor.WallEditor
import io.github.jacobpeterson.trimlab.model.WallDesign
import kotlinx.coroutines.flow.StateFlow

class WallEditorViewModel(
    initial: WallDesign,
) : ViewModel() {
    private val editor = WallEditor(initial)

    val state: StateFlow<EditorState> = editor.state

    fun onAction(action: EditorAction) {
        when (action) {
            is EditorAction.Select -> editor.select(action.layer)
            is EditorAction.AddLayer -> editor.addLayer(action.spec, action.color)
            is EditorAction.AddOpening -> editor.addOpening(action.kind)
            is EditorAction.DeleteLayer -> editor.deleteLayer(action.layer)
            is EditorAction.SetWall -> editor.setWall(action.width, action.height)
            is EditorAction.ApplyMeasurement -> editor.applyMeasurement(action.measurement)
            is EditorAction.SetUnits -> editor.setUnits(action.units)
            is EditorAction.SetWallColor -> editor.setWallColor(action.color)
            is EditorAction.SetLowerWallColor -> editor.setLowerWallColor(action.color)
            is EditorAction.SetLayerColor -> editor.setLayerColor(action.layer, action.color)
            is EditorAction.SetMeasurement -> editor.setMeasurement(action.layer, action.measurement, action.value)
            is EditorAction.SetRegion -> editor.setRegion(action.layer, action.region)
            is EditorAction.SetBalance -> editor.setBalance(action.layer, action.balance)
            is EditorAction.SetProfile -> editor.setProfile(action.layer, action.profile)
            is EditorAction.SetBoxRows -> editor.setBoxRows(action.layer, action.rows)
            is EditorAction.BeginDrag -> editor.beginDrag(action.handle)
            is EditorAction.DragTo -> editor.dragTo(action.handle, action.value, action.pull)
            EditorAction.EndDrag -> editor.endDrag()
            is EditorAction.StepHandle -> editor.stepHandle(action.handle, action.steps)
            EditorAction.CancelDrag -> editor.cancelDrag()
            is EditorAction.BeginScrub -> editor.beginScrub(action.layer, action.measurement)
            is EditorAction.ScrubTo -> editor.scrubTo(action.value)
            EditorAction.EndScrub -> editor.endScrub()
            EditorAction.CancelScrub -> editor.cancelScrub()
            EditorAction.Undo -> editor.undo()
            EditorAction.Redo -> editor.redo()
        }
    }
}
