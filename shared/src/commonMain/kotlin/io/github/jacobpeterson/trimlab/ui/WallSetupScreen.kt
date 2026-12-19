package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.compose.FractionKeypad
import io.github.jacobpeterson.tapeline.compose.MeasurementField
import io.github.jacobpeterson.tapeline.compose.MeasurementFieldState
import io.github.jacobpeterson.tapeline.compose.rememberMeasurementFieldState
import io.github.jacobpeterson.trimlab.editor.EditorState

@Composable
fun WallSetupScreen(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val wall by rememberUpdatedState(state.design.wall)
    val send by rememberUpdatedState(onAction)
    val format = MeasurementFormat(system = state.design.units.toTapeline())
    val width = rememberMeasurementFieldState(wall.width, format)
    val height = rememberMeasurementFieldState(wall.height, format)
    var active by remember { mutableStateOf(width) }

    val system = active.format.system
    LaunchedEffect(system) {
        for (field in listOf(width, height)) if (field.format.system != system) field.switchTo(system)
    }

    val sides = Modifier.padding(contentPadding)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(sides.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Wall size", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = onClose) { Text("Back to design") }
        }
        WallCanvas(scene = state.scene, units = state.design.units, modifier = sides.fillMaxWidth().weight(1f))
        Row(sides, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WallSideField(width, "Width", WIDTH_FIELD, onFocus = { active = width }, Modifier.weight(1f)) { committed ->
                if (committed == null) width.setValue(wall.width) else send(EditorAction.SetWall(committed, wall.height))
            }
            WallSideField(height, "Height", HEIGHT_FIELD, onFocus = { active = height }, Modifier.weight(1f)) { committed ->
                if (committed == null) height.setValue(wall.height) else send(EditorAction.SetWall(wall.width, committed))
            }
        }
        FractionKeypad(active, contentPadding = contentPadding)
    }
}

@Composable
private fun WallSideField(
    state: MeasurementFieldState,
    label: String,
    tag: String,
    onFocus: () -> Unit,
    modifier: Modifier,
    onCommit: (Length?) -> Unit,
) {
    MeasurementField(
        state = state,
        modifier = modifier.testTag(tag).onFocusChanged { if (it.isFocused) onFocus() },
        label = { Text(label) },
        onCommit = { onCommit(it?.takeIf { length -> length > Length.Zero }) },
    )
}

internal const val WIDTH_FIELD = "wall-width"
internal const val HEIGHT_FIELD = "wall-height"
