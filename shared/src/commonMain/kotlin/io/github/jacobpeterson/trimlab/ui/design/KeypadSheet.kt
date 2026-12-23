package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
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
import io.github.jacobpeterson.trimlab.model.measurementsOf
import io.github.jacobpeterson.trimlab.model.rangeOf
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.bottomInsetPadding
import io.github.jacobpeterson.trimlab.ui.canvas.toTapeline
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.displayName
import io.github.jacobpeterson.trimlab.ui.layers.selectedLayer
import io.github.jacobpeterson.trimlab.ui.theme.NeutralKeys
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun KeypadSheet(
    state: EditorState,
    measurement: Measurement,
    onAction: (EditorAction) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val layer = state.selectedLayer ?: return
    val current = state.design.measurementsOf(layer)[measurement] ?: return
    key(layer.id, measurement) {
        val original = remember { current }
        var accepted by remember { mutableStateOf(true) }
        val design by rememberUpdatedState(state.design)
        val send by rememberUpdatedState(onAction)
        val close by rememberUpdatedState(onClose)
        val format = remember(state.design.units) { MeasurementFormat(system = state.design.units.toTapeline()) }
        val field = rememberMeasurementFieldState(original, format)
        val tallest = state.design.rangeOf(layer.id, measurement)?.endInclusive

        DisposableEffect(Unit) {
            send(EditorAction.BeginScrub(layer.id, measurement))
            onDispose { send(EditorAction.CancelScrub) }
        }
        LaunchedEffect(field) {
            snapshotFlow { field.value }.collect { typed -> if (typed != null) send(EditorAction.ScrubTo(typed)) }
        }

        Column(
            modifier
                .verticalScroll(rememberScrollState())
                .bottomInsetPadding()
                .padding(vertical = 12.dp)
                .testTag(KEYPAD_SHEET),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.padding(contentPadding).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    measurement.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    send(EditorAction.CancelScrub)
                    close()
                }) { Text("Cancel") }
            }
            Row(
                Modifier.padding(contentPadding),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MeasurementField(
                    state = field,
                    modifier = Modifier.weight(1f).testTag(MEASUREMENT_FIELD),
                    label = { Text(if (tallest == null) "Size" else "Up to ${tallest.format(format)}") },
                    onCommit = { committed ->
                        accepted = committed != null && design.allows(layer.id, measurement, committed)
                        if (accepted && committed != null) {
                            send(EditorAction.ScrubTo(committed))
                        } else {
                            send(EditorAction.ScrubTo(original))
                            field.setValue(original)
                        }
                    },
                )
                UnitSwitch(field)
            }
            NeutralKeys {
                FractionKeypad(
                    field,
                    contentPadding = contentPadding,
                    unitSwitch = false,
                    onDone = {
                        if (accepted) {
                            send(EditorAction.EndScrub)
                            close()
                        }
                    },
                )
            }
        }
    }
}

internal const val MEASUREMENT_FIELD = "measurement"
internal const val KEYPAD_SHEET = "keypad-sheet"

@Preview(widthDp = 400, heightDp = 480)
@Composable
private fun KeypadSheetPreview() =
    TrimLabPreview {
        KeypadSheet(
            SampleDesigns.state(selection = SampleDesigns.baseboard),
            Measurement.BASEBOARD_HEIGHT,
            onAction = {},
            onClose = {},
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }
