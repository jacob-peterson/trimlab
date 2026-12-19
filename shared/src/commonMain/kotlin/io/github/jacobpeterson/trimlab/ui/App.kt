package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabTheme

@Composable
fun App() {
    val viewModel = viewModel { WallEditorViewModel(SampleDesigns.chairRailWall) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    TrimLabApp(state, viewModel::onAction)
}

@Composable
fun TrimLabApp(state: EditorState, onAction: (EditorAction) -> Unit) {
    var screen by rememberSaveable { mutableStateOf(Screen.DESIGN) }
    var measurement by rememberSaveable { mutableStateOf<Measurement?>(null) }
    var wallFocus by remember { mutableStateOf<Dimension?>(null) }
    val editing = measurement?.takeIf { state.selectedLayer?.spec?.measurements?.containsKey(it) == true }
    val showing = if (screen == Screen.MEASUREMENT && editing == null) Screen.DESIGN else screen
    val openWallSize = { focus: Dimension? ->
        wallFocus = focus
        screen = Screen.WALL_SIZE
    }
    val openMeasurement = { layer: LayerId, edited: Measurement ->
        if (state.selection != layer) onAction(EditorAction.Select(layer))
        measurement = edited
        screen = Screen.MEASUREMENT
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = showing != Screen.DESIGN || state.selection != null,
        onBackCompleted = {
            if (showing != Screen.DESIGN) screen = Screen.DESIGN else onAction(EditorAction.Select(null))
        },
    )

    TrimLabTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(top = 8.dp)) {
                val wallHeight = minOf(maxOf(maxHeight - EditingControlsHeight, MinWallHeight), maxHeight * MaxWallShare)
                val close = { screen = Screen.DESIGN }
                val sides = PaddingValues(horizontal = ScreenPadding)
                when (showing) {
                    Screen.WALL_SIZE -> WallSetupScreen(
                        state = state,
                        onAction = onAction,
                        onClose = close,
                        wallHeight = wallHeight,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = sides,
                        initialFocus = wallFocus,
                    )
                    Screen.CUT_LIST -> CutListScreen(
                        state = state,
                        onClose = close,
                        wallHeight = wallHeight,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = sides,
                    )
                    Screen.MEASUREMENT -> MeasurementScreen(
                        state = state,
                        measurement = editing ?: return@BoxWithConstraints,
                        onAction = onAction,
                        onClose = close,
                        wallHeight = wallHeight,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = sides,
                    )
                    Screen.DESIGN -> Column(Modifier.fillMaxSize()) {
                        EditableWall(
                            state = state,
                            onAction = onAction,
                            modifier = Modifier.fillMaxWidth().height(wallHeight).padding(sides).testTag(WALL),
                            onDimension = { dimension ->
                                when (dimension) {
                                    Dimension.WallWidth, Dimension.WallHeight -> openWallSize(dimension)
                                    is Dimension.Of -> openMeasurement(dimension.layer, dimension.measurement)
                                }
                            },
                        )
                        Column(
                            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            UndoRedoButtons(
                                state = state,
                                onAction = onAction,
                                modifier = Modifier.align(Alignment.End).padding(horizontal = 4.dp),
                            )
                            LayerPanel(
                                state = state,
                                onAction = onAction,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).padding(bottom = 8.dp),
                            )
                            ColorPickers(
                                state = state,
                                onAction = onAction,
                                modifier = Modifier.padding(bottom = 8.dp),
                                contentPadding = sides,
                            )
                            StockSizeSelector(
                                state = state,
                                onAction = onAction,
                                onCustom = { layer, edited -> openMeasurement(layer, edited) },
                                modifier = Modifier.padding(bottom = 8.dp),
                                contentPadding = sides,
                            )
                            BoxRowsStepper(
                                state = state,
                                onAction = onAction,
                                modifier = Modifier.padding(bottom = 8.dp),
                                contentPadding = sides,
                            )
                            TrimPicker(
                                state = state,
                                onAction = onAction,
                                modifier = Modifier.padding(bottom = 8.dp),
                                contentPadding = sides,
                            )
                            Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { openWallSize(null) }) { Text("Wall size") }
                                OutlinedButton(onClick = { screen = Screen.CUT_LIST }) { Text("Cut list") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun TrimLabAppPreview() = TrimLabApp(SampleDesigns.state(selection = SampleDesigns.baseboard)) {}

private enum class Screen {
    DESIGN,
    WALL_SIZE,
    MEASUREMENT,
    CUT_LIST,
}

internal const val WALL = "wall"

private val ScreenPadding = 16.dp
private val EditingControlsHeight = 440.dp
private val MinWallHeight = 160.dp
private const val MaxWallShare = 0.45f
