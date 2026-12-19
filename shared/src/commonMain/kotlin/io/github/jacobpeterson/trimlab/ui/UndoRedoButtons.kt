package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun UndoRedoButtons(state: EditorState, onAction: (EditorAction) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier) {
        TextButton(onClick = { onAction(EditorAction.Undo) }, enabled = state.canUndo) { Text("Undo") }
        TextButton(onClick = { onAction(EditorAction.Redo) }, enabled = state.canRedo) { Text("Redo") }
    }
}

@Preview
@Composable
private fun UndoRedoButtonsPreview() = TrimLabPreview {
    val edited = WallEditorViewModel(SampleDesigns.chairRailWall).apply { onAction(EditorAction.DeleteLayer(SampleDesigns.baseboard)) }
    UndoRedoButtons(edited.state.value, onAction = {})
}
