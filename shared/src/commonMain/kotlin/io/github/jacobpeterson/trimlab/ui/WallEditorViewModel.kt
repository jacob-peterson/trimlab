package io.github.jacobpeterson.trimlab.ui

import androidx.lifecycle.ViewModel
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.editor.WallEditor
import io.github.jacobpeterson.trimlab.model.WallDesign
import kotlinx.coroutines.flow.StateFlow

class WallEditorViewModel(initial: WallDesign) : ViewModel() {
    private val editor = WallEditor(initial)

    val state: StateFlow<EditorState> = editor.state

    fun onIntent(intent: EditorIntent) {
        when (intent) {
            is EditorIntent.Select -> editor.select(intent.layer)
            is EditorIntent.AddLayer -> editor.addLayer(intent.spec, intent.color)
            is EditorIntent.SetWall -> editor.setWall(intent.width, intent.height)
            is EditorIntent.BeginDrag -> editor.beginDrag(intent.handle)
            is EditorIntent.DragTo -> editor.dragTo(intent.handle, intent.value, intent.pull)
            EditorIntent.EndDrag -> editor.endDrag()
            EditorIntent.Undo -> editor.undo()
            EditorIntent.Redo -> editor.redo()
        }
    }
}
