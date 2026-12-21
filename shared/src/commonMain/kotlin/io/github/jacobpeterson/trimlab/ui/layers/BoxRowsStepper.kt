package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.spanOf
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun BoxRowsStepper(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val layer = state.selectedLayer ?: return
    val frame = layer.spec as? PictureFrame ?: return
    val span = state.design.spanOf(frame.region) ?: return
    val most = frame.mostRowsIn(span.endInclusive - span.start)
    val rows = frame.rows
    Row(
        modifier.padding(contentPadding).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Rows", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        OutlinedButton(
            onClick = { onAction(EditorAction.SetBoxRows(layer.id, rows - 1)) },
            enabled = rows > 1,
            modifier = Modifier.semantics { contentDescription = "Fewer rows" },
        ) { Text("−") }
        Text("$rows", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(
            onClick = { onAction(EditorAction.SetBoxRows(layer.id, rows + 1)) },
            enabled = rows < most,
            modifier = Modifier.semantics { contentDescription = "More rows" },
        ) { Text("+") }
    }
}

@Preview(widthDp = 360)
@Composable
private fun BoxRowsStepperPreview() =
    TrimLabPreview {
        BoxRowsStepper(
            SampleDesigns.state(
                SampleDesigns.fullHeightFrameWall,
                selection = SampleDesigns.pictureFrames,
            ),
            onAction = {
            },
        )
    }

@Preview(widthDp = 360)
@Composable
private fun FullBoxRowsStepperPreview() =
    TrimLabPreview {
        BoxRowsStepper(
            SampleDesigns.state(
                SampleDesigns.stackedFrameWall,
                selection = SampleDesigns.pictureFrames,
            ),
            onAction = {
            },
        )
    }
