package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.allows
import io.github.jacobpeterson.trimlab.model.trim.Standard
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun StockSizeSelector(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onCustom: (LayerId, Measurement) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val layer = state.selectedLayer ?: return
    val stock = layer.stockSizes ?: return
    val design = state.design
    val current = layer.spec.measurements.getValue(stock.measurement)
    val format = remember(design.units) { MeasurementFormat(system = design.units.toTapeline()) }

    FlowRow(
        modifier.padding(contentPadding).fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (size in stock.sizes) {
            FilterChip(
                selected = size == current,
                onClick = { if (size != current) onAction(EditorAction.SetMeasurement(layer.id, stock.measurement, size)) },
                label = { Text(size.format(format)) },
                enabled = design.allows(layer.id, stock.measurement, size),
            )
        }
        FilterChip(selected = current !in stock.sizes, onClick = { onCustom(layer.id, stock.measurement) }, label = { Text("Custom") })
    }
}

internal val EditorState.selectedLayer: TrimLayer? get() = selection?.let(design::layer)

internal val TrimLayer.stockSizes: Standard.StockSizes?
    get() = spec.standards.firstNotNullOfOrNull { it as? Standard.StockSizes }

@Preview(widthDp = 360)
@Composable
private fun StockSizeSelectorPreview() = TrimLabPreview {
    StockSizeSelector(SampleDesigns.state(selection = SampleDesigns.baseboard), onAction = {}, onCustom = { _, _ -> })
}
