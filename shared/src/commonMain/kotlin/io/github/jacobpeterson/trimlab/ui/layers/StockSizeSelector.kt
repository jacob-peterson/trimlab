package io.github.jacobpeterson.trimlab.ui.layers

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.allows
import io.github.jacobpeterson.trimlab.model.measurementsOf
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.Lumber
import io.github.jacobpeterson.trimlab.model.trim.Standard
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.toTapeline
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun StockSizeSelector(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onCustom: (LayerId, Measurement) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    stock: Standard.StockSizes? = null,
) {
    val layer = state.selectedLayer ?: return
    val stock = stock ?: layer.stockSizes.firstOrNull() ?: return
    if (stock !in layer.stockSizes) return
    val design = state.design
    val current = layer.spec.measurements.getValue(stock.measurement)
    val format = remember(design.units) { MeasurementFormat(system = design.units.toTapeline()) }

    FlowRow(
        modifier
            .padding(contentPadding)
            .fillMaxWidth()
            .selectableGroup()
            .testTag(stockSizesTag(stock.measurement)),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (size in stock.sizes) {
            FilterChip(
                selected = size == current,
                onClick = {
                    if (size != current) onAction(EditorAction.SetMeasurement(layer.id, stock.measurement, size))
                },
                label = { Text(stock.labelFor(size, format)) },
                enabled = design.allows(layer.id, stock.measurement, size),
            )
        }
        FilterChip(
            selected = current !in stock.sizes,
            onClick = { onCustom(layer.id, stock.measurement) },
            label = { Text("Custom") },
        )
    }
}

internal val EditorState.selectedLayer: TrimLayer? get() = selection?.let(design::layer)

internal fun EditorState.measuresSelected(measurement: Measurement): Boolean =
    selectedLayer?.let { measurement in design.measurementsOf(it) } == true

internal val TrimLayer.stockSizes: List<Standard.StockSizes>
    get() = spec.standards.filterIsInstance<Standard.StockSizes>()

private fun Standard.StockSizes.labelFor(
    size: Length,
    format: MeasurementFormat,
): String {
    val lumber = Lumber.withFace(size)?.takeIf { measurement in BoughtAsLumber }
    return if (lumber == null) size.format(format) else "${lumber.nominal} · ${size.format(format)}"
}

internal fun stockSizesTag(measurement: Measurement): String = "stock-sizes-${measurement.name}"

private val BoughtAsLumber = setOf(Measurement.BATTEN_WIDTH, Measurement.TOP_RAIL_HEIGHT, Measurement.CAP_HEIGHT)

@Preview(widthDp = 360)
@Composable
private fun StockSizeSelectorPreview() =
    TrimLabPreview {
        StockSizeSelector(SampleDesigns.state(selection = SampleDesigns.baseboard), onAction = {}, onCustom = {
            _,
            _,
            ->
        })
    }

@Preview(widthDp = 360)
@Composable
private fun LumberChipsPreview() =
    TrimLabPreview {
        StockSizeSelector(
            SampleDesigns.state(SampleDesigns.boardAndBattenWall, selection = SampleDesigns.boardAndBatten),
            onAction = {},
            onCustom = { _, _ -> },
            stock = BoardAndBatten.StockTopRails,
        )
    }
