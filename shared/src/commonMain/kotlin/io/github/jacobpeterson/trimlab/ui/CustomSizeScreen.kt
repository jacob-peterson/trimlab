package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.compose.FractionKeypad
import io.github.jacobpeterson.tapeline.compose.MeasurementField
import io.github.jacobpeterson.tapeline.compose.rememberMeasurementFieldState
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.allows
import io.github.jacobpeterson.trimlab.model.rangeOf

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
            MeasurementField(
                state = field,
                modifier = Modifier.padding(contentPadding).fillMaxWidth().testTag(CUSTOM_SIZE_FIELD),
                label = { Text(if (tallest == null) "Size" else "Up to ${tallest.format(format)}") },
                onCommit = { committed ->
                    if (committed != null && committed != latest && design.allows(layer.id, measurement, committed)) {
                        send(EditorAction.SetMeasurement(layer.id, measurement, committed))
                    } else {
                        field.setValue(latest)
                    }
                },
            )
            FractionKeypad(field, contentPadding = contentPadding)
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
