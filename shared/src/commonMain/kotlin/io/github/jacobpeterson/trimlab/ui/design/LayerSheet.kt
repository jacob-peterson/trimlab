package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.components.bottomControlsLift
import io.github.jacobpeterson.trimlab.ui.layers.LayerPanel
import io.github.jacobpeterson.trimlab.ui.layers.WallSection
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun LayerSheet(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onCustom: (LayerId, Measurement) -> Unit,
    onDeleted: (String) -> Unit,
    wallOpen: Boolean,
    onToggleWall: () -> Unit,
    onTouchSetting: (Dimension?) -> Unit,
    onDimension: (Dimension) -> Unit,
    scroll: ScrollState,
    inRoom: Boolean,
    contentPadding: PaddingValues,
    handle: AnchoredDraggableState<SheetStop>?,
    photoLayer: @Composable () -> Unit,
) {
    val clearOfTheControls = ClearOfTheControls + bottomControlsLift
    Column(Modifier.fillMaxSize().testTag(LAYER_SHEET)) {
        if (handle != null) SheetHandle(handle)
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .then(if (handle == null) Modifier else Modifier.tuckedBelow(handle, clearOfTheControls))
                .verticalScroll(scroll)
                .padding(top = if (handle == null) 16.dp else 0.dp, bottom = clearOfTheControls),
        ) {
            LayerPanel(
                state = state,
                onAction = onAction,
                modifier = Modifier.fillMaxWidth(),
                onEditMeasurement = onCustom,
                onDeleted = onDeleted,
                inRoom = inRoom,
                contentPadding = contentPadding,
                onTouchSetting = { measurement ->
                    onTouchSetting(measurement?.let { m -> state.selection?.let { Dimension.Of(it, m) } })
                },
            )
            WallSection(
                state = state,
                open = wallOpen,
                onToggle = onToggleWall,
                onAction = onAction,
                modifier = Modifier.padding(vertical = 2.dp),
                contentPadding = contentPadding,
                onDimension = onDimension,
                onTouchSetting = onTouchSetting,
                inRoom = inRoom,
            )
            photoLayer()
        }
    }
}

internal const val LAYER_SHEET = "layer-sheet"

internal val ClearOfTheControls = 96.dp

@Preview(widthDp = 400, heightDp = 640)
@Composable
private fun LayerSheetPreview() =
    TrimLabPreview {
        LayerSheet(
            state = SampleDesigns.state(selection = SampleDesigns.baseboard),
            onAction = {},
            onCustom = { _, _ -> },
            onDeleted = {},
            wallOpen = false,
            onToggleWall = {},
            onTouchSetting = {},
            onDimension = {},
            scroll = rememberScrollState(),
            inRoom = false,
            contentPadding = PaddingValues(horizontal = 16.dp),
            handle = null,
            photoLayer = {},
        )
    }
