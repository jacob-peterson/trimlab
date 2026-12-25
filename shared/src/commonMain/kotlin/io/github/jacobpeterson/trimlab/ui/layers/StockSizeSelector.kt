package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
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
import io.github.jacobpeterson.trimlab.ui.inInches
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlin.math.roundToInt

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

    val scroll = rememberScrollState()
    val shownFirst = scroll.shownFirst()

    Row(
        modifier
            .fillMaxWidth()
            .testTag(stockSizesTag(stock.measurement))
            .horizontalScroll(scroll)
            .padding(contentPadding)
            .selectableGroup(),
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
                modifier = if (size == current) shownFirst else Modifier,
            )
        }
        FilterChip(
            selected = current !in stock.sizes,
            onClick = { onCustom(layer.id, stock.measurement) },
            label = { Text("Custom") },
            modifier = if (current !in stock.sizes) shownFirst else Modifier,
        )
    }
}

@Composable
internal fun ScrollState.shownFirst(vararg keys: Any?): Modifier {
    val lead = with(LocalDensity.current) { ChipLead.roundToPx() }
    var selectedEnd by remember(*keys) { mutableStateOf<Int?>(null) }
    LaunchedEffect(selectedEnd) { selectedEnd?.let { scrollTo(it + lead - viewportSize) } }
    return Modifier.onPlaced {
        if (selectedEnd == null) selectedEnd = it.positionInParent().x.roundToInt() + it.size.width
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
    if (measurement == Measurement.SCREEN_SIZE) return size.inInches
    val lumber = Lumber.withFace(size)?.takeIf { measurement in BoughtAsLumber }
    return if (lumber == null) size.format(format) else "${lumber.nominal} · ${size.format(format)}"
}

internal fun stockSizesTag(measurement: Measurement): String = "stock-sizes-${measurement.name}"

private val ChipLead = 32.dp

private val BoughtAsLumber =
    setOf(
        Measurement.BATTEN_WIDTH,
        Measurement.TOP_RAIL_HEIGHT,
        Measurement.CAP_HEIGHT,
        Measurement.SLAT_WIDTH,
    )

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
