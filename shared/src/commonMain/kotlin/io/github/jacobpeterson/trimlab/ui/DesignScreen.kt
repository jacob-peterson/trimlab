package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignScreen(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    wallHeight: Dp,
    onWallSize: () -> Unit,
    onCutList: () -> Unit,
    onDimension: (Dimension) -> Unit,
    onCustom: (LayerId, Measurement) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val scaffold = rememberBottomSheetScaffoldState()
    val scope = rememberCoroutineScope()
    BoxWithConstraints(modifier) {
        val belowBar = maxHeight - TopAppBarDefaults.TopAppBarExpandedHeight
        val wallArea = minOf(wallHeight, state.design.wall.heightToFill(maxWidth))
        val peek = maxOf(belowBar - wallArea, MinPeek)
        BottomSheetScaffold(
            scaffoldState = scaffold,
            topBar = { DesignTopBar(state, onAction, onWallSize, onCutList) },
            sheetPeekHeight = peek,
            sheetContent = {
                LayerSheet(
                    state = state,
                    onAction = onAction,
                    onCustom = onCustom,
                    onDeleted = { name ->
                        scope.launch {
                            val result = scaffold.snackbarHostState.showSnackbar("$name deleted", actionLabel = "Undo", duration = SnackbarDuration.Short)
                            if (result == SnackbarResult.ActionPerformed) onAction(EditorAction.Undo)
                        }
                    },
                    contentPadding = contentPadding,
                    modifier = Modifier.heightIn(max = belowBar - DragHandleHeight),
                )
            },
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                EditableWall(
                    state = state,
                    onAction = onAction,
                    modifier = Modifier.fillMaxWidth().height(wallArea).testTag(WALL),
                    onDimension = onDimension,
                )
                if (state.design.layers.isEmpty()) {
                    EmptyWallInvite(
                        onAddTrim = { scope.launch { scaffold.bottomSheetState.expand() } },
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = wallArea / 4).padding(contentPadding),
                    )
                }
            }
        }
    }
}

private fun Wall.heightToFill(width: Dp): Dp =
    if (this.width <= Length.Zero) Dp.Infinity else (width - WallPadding * 2) * (height.ticks.toFloat() / this.width.ticks) + WallPadding * 2

@Composable
private fun LayerSheet(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onCustom: (LayerId, Measurement) -> Unit,
    onDeleted: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier,
) {
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp).testTag(LAYER_SHEET)) {
        LayerPanel(
            state = state,
            onAction = onAction,
            modifier = Modifier.fillMaxWidth().padding(contentPadding).padding(bottom = 8.dp),
            onEditMeasurement = onCustom,
            onDeleted = onDeleted,
        )
        if (state.selection == null) WallColorPicker(state, onAction, Modifier.padding(bottom = 8.dp), contentPadding)
        TrimPicker(state, onAction, Modifier.padding(bottom = 8.dp), contentPadding)
    }
}

internal const val LAYER_SHEET = "layer-sheet"

private val MinPeek = 120.dp
private val DragHandleHeight = 48.dp

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun DesignScreenPreview() = DesignScreenPreview(SampleDesigns.state(selection = SampleDesigns.baseboard))

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun EmptyDesignScreenPreview() = DesignScreenPreview(SampleDesigns.state(SampleDesigns.emptyWall))

@Composable
private fun DesignScreenPreview(state: EditorState) = TrimLabPreview {
    DesignScreen(
        state = state,
        onAction = {},
        wallHeight = 360.dp,
        onWallSize = {},
        onCutList = {},
        onDimension = {},
        onCustom = { _, _ -> },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp),
    )
}
