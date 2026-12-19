package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun BoxRowsSelector(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val layer = state.selectedLayer ?: return
    val frame = layer.spec as? PictureFrame ?: return
    Row(
        modifier.padding(contentPadding).fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for ((rows, label) in listOf(1 to "One row", 2 to "Two rows")) {
            FilterChip(
                selected = frame.rows == rows,
                onClick = { if (frame.rows != rows) onAction(EditorAction.SetBoxRows(layer.id, rows)) },
                label = { Text(label) },
            )
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun BoxRowsSelectorPreview() = TrimLabPreview {
    BoxRowsSelector(SampleDesigns.state(SampleDesigns.pictureFrameWall, selection = SampleDesigns.pictureFrames), onAction = {})
}
