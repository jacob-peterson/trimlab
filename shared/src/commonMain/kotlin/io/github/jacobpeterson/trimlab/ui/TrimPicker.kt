package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun TrimPicker(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val present = state.design.layers.mapTo(mutableSetOf()) { it.spec.kind }
    FlowRow(
        modifier.padding(contentPadding).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (kind in Pickable) {
            AssistChip(
                onClick = { onAction(EditorAction.AddLayer(kind.forWall(state.design.wall), TrimLayer.DefaultColor)) },
                label = { Text("+ ${kind.displayName}") },
                enabled = kind !in present,
                modifier = Modifier.semantics { contentDescription = "Add ${kind.displayName.lowercase()}" },
            )
        }
    }
}

private val Pickable = listOf(
    TrimKind.BASEBOARD,
    TrimKind.CHAIR_RAIL,
    TrimKind.CROWN,
    TrimKind.PICTURE_FRAME,
    TrimKind.BOARD_AND_BATTEN,
    TrimKind.SHIPLAP,
    TrimKind.BEAD_BOARD,
)

@Preview(widthDp = 360)
@Composable
private fun TrimPickerPreview() = TrimLabPreview {
    TrimPicker(SampleDesigns.state(SampleDesigns.emptyWall), onAction = {})
}
