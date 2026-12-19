package io.github.jacobpeterson.trimlab.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun LayerPanel(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    onEditMeasurement: (LayerId, Measurement) -> Unit = { _, _ -> },
) {
    val layers = state.design.layers
    val format = remember(state.design.units) { MeasurementFormat(system = state.design.units.toTapeline()) }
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
            key(layer.id) {
                val selected = layer.id == state.selection
                val delete = { onAction(EditorAction.DeleteLayer(layer.id)) }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent, RoundedCornerShape(12.dp)),
                ) {
                    LayerRow(
                        layer = layer,
                        name = layers.nameOf(layer),
                        summary = layer.summary(state, format),
                        selected = selected,
                        onClick = { onAction(EditorAction.Select(if (selected) null else layer.id)) },
                    )
                    AnimatedVisibility(visible = selected) {
                        LayerSettings(state, layer, onAction, onEditMeasurement, delete, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LayerRow(layer: TrimLayer, name: String, summary: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val turn by animateFloatAsState(if (selected) 180f else 0f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(24.dp)
                .background(layer.color.toColor(), RoundedCornerShape(4.dp))
                .border(1.dp, colors.outline, RoundedCornerShape(4.dp)),
        )
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, color = if (selected) colors.onSecondaryContainer else colors.onSurface)
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AppIcon(AppIcon.EXPAND, contentDescription = null, modifier = Modifier.rotate(turn))
    }
}

internal fun TrimLayer.summary(state: EditorState, format: MeasurementFormat): String {
    val pieces = state.scene.pieces.count { it.layer == id }
    return when (val spec = spec) {
        is Baseboard -> "${spec.height.format(format)} tall"
        is ChairRail -> "${spec.railHeight.format(format)} rail at ${spec.centerHeight.format(format)}"
        is Crown -> "${spec.drop.format(format)} drop"
        is PictureFrame -> {
            val rows = if (spec.rows > 1) " in ${spec.rows} rows" else ""
            "${count(spec.boxCount, "box", "boxes")}$rows · ${spec.region.displayName}"
        }
        is BoardAndBatten -> "${count(spec.battenCountIn(state.design.wall.width), "batten", "battens")} · ${spec.region.displayName}"
        is Shiplap -> "${count(pieces, "board", "boards")} · ${spec.region.displayName}"
        is BeadBoard -> "${count(pieces - 1, "board", "boards")} · ${spec.region.displayName}"
    }
}

private fun count(n: Int, one: String, many: String): String = if (n == 1) "1 $one" else "$n $many"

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
