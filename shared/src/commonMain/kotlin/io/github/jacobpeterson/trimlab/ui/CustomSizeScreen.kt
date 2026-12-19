package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.compose.FractionKeypad
import io.github.jacobpeterson.tapeline.compose.MeasurementField
import io.github.jacobpeterson.tapeline.compose.UnitSwitch
import io.github.jacobpeterson.tapeline.compose.rememberMeasurementFieldState
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.allows
import io.github.jacobpeterson.trimlab.model.rangeOf
import androidx.compose.ui.tooling.preview.Preview
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun CustomSizeScreen(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onClose: () -> Unit,
    wallHeight: Dp,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val layer = state.selectedLayer ?: return
    val measurement = layer.stockSizes?.measurement ?: return
    key(layer.id, measurement) {
        val design by rememberUpdatedState(state.design)
        val send by rememberUpdatedState(onAction)
        val current = layer.spec.measurements.getValue(measurement)
        val latest by rememberUpdatedState(current)
        val format = remember(state.design.units) { MeasurementFormat(system = state.design.units.toTapeline()) }
        val field = rememberMeasurementFieldState(current, format)
        val tallest = state.design.rangeOf(layer.id, measurement)?.endInclusive

        LaunchedEffect(current) { field.setValue(current) }

        EditingScreen(
            title = measurement.displayName,
            onClose = onClose,
            wallHeight = wallHeight,
            wall = { WallCanvas(scene = state.scene, units = state.design.units, modifier = it, selection = layer.id) },
            modifier = modifier,
            contentPadding = contentPadding,
        ) {
            Row(
                Modifier.padding(contentPadding),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MeasurementField(
                    state = field,
                    modifier = Modifier.weight(1f).testTag(CUSTOM_SIZE_FIELD),
                    label = { Text(if (tallest == null) "Size" else "Up to ${tallest.format(format)}") },
                    onCommit = { committed ->
                        if (committed != null && committed != latest && design.allows(layer.id, measurement, committed)) {
                            send(EditorAction.SetMeasurement(layer.id, measurement, committed))
                        } else {
                            field.setValue(latest)
                        }
                    },
                )
                UnitSwitch(field)
            }
            FractionKeypad(field, contentPadding = contentPadding, unitSwitch = false)
        }
    }
}

private val Measurement.displayName: String
    get() = when (this) {
        Measurement.BASEBOARD_HEIGHT -> "Baseboard height"
        Measurement.RAIL_CENTER_HEIGHT -> "Chair rail height"
        Measurement.RAIL_HEIGHT -> "Chair rail size"
    }

internal const val CUSTOM_SIZE_FIELD = "custom-size"

@Preview(widthDp = 400, heightDp = 800)
@Composable
private fun CustomSizeScreenPreview() = TrimLabPreview {
    CustomSizeScreen(SampleDesigns.state(selection = SampleDesigns.baseboard), onAction = {}, onClose = {}, wallHeight = 240.dp)
}
