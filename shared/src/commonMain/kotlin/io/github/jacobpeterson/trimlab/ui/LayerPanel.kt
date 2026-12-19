package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import androidx.compose.ui.tooling.preview.Preview
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun LayerPanel(state: EditorState, onAction: (EditorAction) -> Unit, modifier: Modifier = Modifier) {
    val layers = state.design.layers
    Column(modifier.selectableGroup()) {
        if (layers.isEmpty()) {
            Text(
                "No trim yet",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
            )
        }
        layers.asReversed().forEach { layer ->
            val selected = layer.id == state.selection
            LayerRow(
                layer = layer,
                name = layers.nameOf(layer),
                selected = selected,
                onClick = { onAction(EditorAction.Select(if (selected) null else layer.id)) },
                onDelete = { onAction(EditorAction.DeleteLayer(layer.id)) },
            )
        }
    }
}

@Composable
private fun LayerRow(layer: TrimLayer, name: String, selected: Boolean, onClick: () -> Unit, onDelete: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(if (selected) colors.secondaryContainer else Color.Transparent, RoundedCornerShape(8.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(20.dp)
                .background(layer.color.toColor(), RoundedCornerShape(4.dp))
                .border(1.dp, colors.outline, RoundedCornerShape(4.dp)),
        )
        Text(
            name,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) colors.onSecondaryContainer else colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (selected) TextButton(onClick = onDelete) { Text("Delete") }
    }
}

private fun List<TrimLayer>.nameOf(layer: TrimLayer): String {
    val sameKind = filter { it.spec.kind == layer.spec.kind }
    val kind = layer.spec.kind.displayName
    return if (sameKind.size == 1) kind else "$kind ${sameKind.indexOf(layer) + 1}"
}

private val TrimKind.displayName: String
    get() = when (this) {
        TrimKind.BASEBOARD -> "Baseboard"
        TrimKind.CHAIR_RAIL -> "Chair rail"
    }

@Preview(widthDp = 360)
@Composable
private fun LayerPanelPreview() = TrimLabPreview {
    LayerPanel(SampleDesigns.state(selection = SampleDesigns.baseboard), onAction = {})
}

@Preview(widthDp = 360)
@Composable
private fun EmptyLayerPanelPreview() = TrimLabPreview {
    LayerPanel(SampleDesigns.state(SampleDesigns.emptyWall), onAction = {})
}
