package io.github.jacobpeterson.trimlab.ui.wallsize

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.compose.FractionKeypad
import io.github.jacobpeterson.tapeline.compose.UnitSwitch
import io.github.jacobpeterson.tapeline.compose.rememberMeasurementFieldState
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.editor.roundedFor
import io.github.jacobpeterson.trimlab.measure.WallGeometry
import io.github.jacobpeterson.trimlab.measure.WallMeasurement
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.ui.EditingScreen
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.WallCanvas
import io.github.jacobpeterson.trimlab.ui.canvas.toTapeline
import io.github.jacobpeterson.trimlab.ui.theme.NeutralKeys
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun MeasuredWallScreen(
    measured: WallMeasurement,
    state: EditorState,
    onUse: (WallMeasurement) -> Unit,
    onScanAgain: () -> Unit,
    onClose: () -> Unit,
    wallHeight: Dp,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val units = state.design.units
    val format = remember(units) { MeasurementFormat(system = units.toTapeline()) }
    var wall by remember(measured, units) { mutableStateOf(measured.roundedFor(units)) }
    val width = rememberMeasurementFieldState(wall.width, format)
    val height = rememberMeasurementFieldState(wall.height, format)
    var active by remember { mutableStateOf(width) }
    val preview = state.design.copy(wall = Wall(wall.width, wall.height))

    val system = active.format.system
    LaunchedEffect(system) {
        for (field in listOf(width, height)) if (field.format.system != system) field.switchTo(system)
    }

    EditingScreen(
        title = "Measured wall",
        onClose = onClose,
        wallHeight = wallHeight,
        wall = { WallCanvas(preview, it) },
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        Text(
            "Phone AR can be off by a little. Check with a tape before you cut.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(contentPadding),
        )
        Row(
            Modifier.padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val side = Modifier.weight(1f)
            WallSideField(width, { wall.width }, "Width", MEASURED_WIDTH, { active = width }, side) {
                wall = wall.copy(width = it)
            }
            WallSideField(height, { wall.height }, "Height", MEASURED_HEIGHT, { active = height }, side) {
                wall = wall.copy(height = it)
            }
            UnitSwitch(active)
        }
        Row(
            Modifier.padding(contentPadding).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
        ) {
            OutlinedButton(onClick = onScanAgain) { Text("Scan again") }
            Button(onClick = { onUse(wall) }) { Text("Use") }
        }
        NeutralKeys { FractionKeypad(active, contentPadding = contentPadding, unitSwitch = false) }
    }
}

internal const val MEASURED_WIDTH = "measured-width"
internal const val MEASURED_HEIGHT = "measured-height"

@Preview(widthDp = 400, heightDp = 800)
@Composable
private fun MeasuredWallScreenPreview() =
    TrimLabPreview {
        MeasuredWallScreen(
            WallMeasurement(WallGeometry.metres(3.6), WallGeometry.metres(2.44)),
            SampleDesigns.state(SampleDesigns.pictureFrameWall),
            onUse = {},
            onScanAgain = {},
            onClose = {},
            wallHeight = 240.dp,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }
