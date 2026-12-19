package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.compose.FractionKeypad
import io.github.jacobpeterson.tapeline.compose.MeasurementField
import io.github.jacobpeterson.tapeline.compose.rememberMeasurementFieldState
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.allows
import io.github.jacobpeterson.trimlab.model.rangeOf
import io.github.jacobpeterson.trimlab.model.trim.Standard

@Composable
fun StockSizeSelector(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val layer = state.selection?.let(state.design::layer) ?: return
    val stock = layer.spec.standards.firstNotNullOfOrNull { it as? Standard.StockSizes } ?: return
    key(layer.id, stock.measurement) {
        StockSizes(state.design, layer, stock, onAction, modifier, contentPadding)
    }
}

@Composable
private fun StockSizes(
    design: WallDesign,
    layer: TrimLayer,
    stock: Standard.StockSizes,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier,
    contentPadding: PaddingValues,
) {
    val current = layer.spec.measurements.getValue(stock.measurement)
    val latest by rememberUpdatedState(current)
    val send by rememberUpdatedState(onAction)
    val latestDesign by rememberUpdatedState(design)
    val format = remember(design.units) { MeasurementFormat(system = design.units.toTapeline()) }
    val tallest = design.rangeOf(layer.id, stock.measurement)?.endInclusive
    val field = rememberMeasurementFieldState(current, format)
    var typing by rememberSaveable { mutableStateOf(false) }
    val custom = typing || current !in stock.sizes

    val keypad = remember { BringIntoViewRequester() }

    LaunchedEffect(current) { field.setValue(current) }
    LaunchedEffect(typing) {
        if (typing) {
            withFrameNanos {}
            keypad.bringIntoView()
        }
    }

    fun fits(size: Length) = latestDesign.allows(layer.id, stock.measurement, size)

    fun pick(size: Length) {
        if (size != latest && fits(size)) send(EditorAction.SetMeasurement(layer.id, stock.measurement, size))
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            Modifier.padding(contentPadding).fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (size in stock.sizes) {
                FilterChip(
                    selected = !custom && size == current,
                    onClick = {
                        typing = false
                        pick(size)
                    },
                    label = { Text(size.format(format)) },
                    enabled = fits(size),
                )
            }
            FilterChip(selected = custom, onClick = { typing = true }, label = { Text("Custom") })
        }
        if (custom) {
            Column(Modifier.bringIntoViewRequester(keypad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MeasurementField(
                    state = field,
                    modifier = Modifier.padding(contentPadding).fillMaxWidth().testTag(CUSTOM_SIZE_FIELD),
                    label = { Text(if (tallest == null) "Size" else "Size, up to ${tallest.format(format)}") },
                    onCommit = { committed ->
                        if (committed != null && fits(committed)) pick(committed) else field.setValue(latest)
                    },
                )
                FractionKeypad(field, contentPadding = contentPadding)
            }
        }
    }
}

internal const val CUSTOM_SIZE_FIELD = "custom-size"
