package io.github.jacobpeterson.trimlab.ui.wallsize

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.compose.FractionKeypad
import io.github.jacobpeterson.tapeline.compose.MeasurementField
import io.github.jacobpeterson.tapeline.compose.MeasurementFieldState
import io.github.jacobpeterson.tapeline.compose.UnitSwitch
import io.github.jacobpeterson.tapeline.compose.rememberMeasurementFieldState
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.measure.ScanFailure
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.ui.EditingScreen
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.WallCanvas
import io.github.jacobpeterson.trimlab.ui.canvas.toTapeline
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.design.displayName
import io.github.jacobpeterson.trimlab.ui.displayName
import io.github.jacobpeterson.trimlab.ui.theme.NeutralKeys
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun WallSetupScreen(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onClose: () -> Unit,
    wallHeight: Dp,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    initialFocus: Dimension? = null,
    onMeasure: (() -> Unit)? = null,
    scanProblem: ScanFailure? = null,
    onOpenSettings: (() -> Unit)? = null,
) {
    val wall by rememberUpdatedState(state.design.wall)
    val send by rememberUpdatedState(onAction)
    val units = state.design.units
    val format = remember(units) { MeasurementFormat(system = units.toTapeline()) }
    val width = rememberMeasurementFieldState(wall.width, format)
    val height = rememberMeasurementFieldState(wall.height, format)
    var active by remember { mutableStateOf(if (initialFocus == Dimension.WallHeight) height else width) }
    val widthFocus = remember { FocusRequester() }
    val heightFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        when (initialFocus) {
            Dimension.WallWidth -> {
                widthFocus.requestFocus()
            }

            Dimension.WallHeight -> {
                heightFocus.requestFocus()
            }

            else -> {}
        }
    }

    val system = active.format.system
    LaunchedEffect(system) {
        for (field in listOf(width, height)) if (field.format.system != system) field.switchTo(system)
    }

    EditingScreen(
        title = "Wall size",
        onClose = onClose,
        wallHeight = wallHeight,
        wall = { WallCanvas(scene = state.scene, units = units, modifier = it) },
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        Row(
            Modifier.padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WallSideField(width, {
                wall.width
            }, "Width", WIDTH_FIELD, onFocus = { active = width }, Modifier.weight(1f).focusRequester(widthFocus)) {
                send(EditorAction.SetWall(it, wall.height))
            }
            WallSideField(height, {
                wall.height
            }, "Height", HEIGHT_FIELD, onFocus = { active = height }, Modifier.weight(1f).focusRequester(heightFocus)) {
                send(EditorAction.SetWall(wall.width, it))
            }
            UnitSwitch(active)
        }
        if (onMeasure != null) {
            OutlinedButton(onClick = onMeasure, modifier = Modifier.padding(contentPadding)) {
                Text("Measure with the camera")
            }
        }
        scanProblem?.let {
            Text(
                it.displayName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(contentPadding).testTag(SCAN_PROBLEM),
            )
            if (it == ScanFailure.CAMERA_BLOCKED && onOpenSettings != null) {
                TextButton(onClick = onOpenSettings, modifier = Modifier.padding(contentPadding)) {
                    Text("Open settings")
                }
            }
        }
        NeutralKeys { FractionKeypad(active, contentPadding = contentPadding, unitSwitch = false) }
    }
}

@Composable
internal fun WallSideField(
    state: MeasurementFieldState,
    current: () -> Length,
    label: String,
    tag: String,
    onFocus: () -> Unit,
    modifier: Modifier,
    onCommit: (Length) -> Unit,
) {
    MeasurementField(
        state = state,
        modifier = modifier.testTag(tag).onFocusChanged { if (it.isFocused) onFocus() },
        label = { Text(label) },
        onCommit = { committed ->
            if (committed != null && committed > Length.Zero) onCommit(committed) else state.setValue(current())
        },
    )
}

internal const val WIDTH_FIELD = "wall-width"
internal const val HEIGHT_FIELD = "wall-height"
internal const val SCAN_PROBLEM = "scan-problem"

@Preview(widthDp = 400, heightDp = 800)
@Composable
private fun WallSetupScreenPreview() =
    TrimLabPreview {
        WallSetupScreen(
            SampleDesigns.state(),
            onAction = {},
            onClose = {},
            wallHeight = 240.dp,
            onMeasure = {},
            scanProblem = ScanFailure.NO_WALL,
        )
    }
