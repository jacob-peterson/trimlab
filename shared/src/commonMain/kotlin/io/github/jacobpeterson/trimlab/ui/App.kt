package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
fun App(
    hints: HintStore = rememberSavedHints(),
    savedColors: SavedColorStore = rememberSavedColors(),
) {
    val viewModel = viewModel { WallEditorViewModel(SampleDesigns.chairRailWall) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    TrimLabApp(state, viewModel::onAction, hints, savedColors)
}

@Composable
fun TrimLabApp(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    hints: HintStore = remember { InMemoryHints() },
    savedColors: SavedColorStore = remember { SavedColors() },
) {
    var screen by rememberSaveable { mutableStateOf(Screen.DESIGN) }
    var measurement by rememberSaveable { mutableStateOf<Measurement?>(null) }
    var wallFocus by remember { mutableStateOf<Dimension?>(null) }
    val editing =
        measurement?.takeIf {
            state.selectedLayer
                ?.spec
                ?.measurements
                ?.containsKey(it) == true
        }
    LaunchedEffect(editing) { if (editing == null) measurement = null }
    val openWallSize = { focus: Dimension? ->
        wallFocus = focus
        screen = Screen.WALL_SIZE
    }
    val openMeasurement = { layer: LayerId, edited: Measurement ->
        if (state.selection != layer) onAction(EditorAction.Select(layer))
        measurement = edited
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = screen != Screen.DESIGN || editing != null || state.selection != null,
        onBackCompleted = {
            when {
                screen != Screen.DESIGN -> screen = Screen.DESIGN
                editing != null -> measurement = null
                else -> onAction(EditorAction.Select(null))
            }
        },
    )

    TrimLabTheme {
        CompositionLocalProvider(LocalSavedColors provides savedColors) {
            Surface(modifier = Modifier.fillMaxSize()) {
                BoxWithConstraints(
                    Modifier
                        .windowInsetsPadding(
                            if (screen ==
                                Screen.DESIGN
                            ) {
                                WindowInsets.safeDrawing.only(TopAndSides)
                            } else {
                                WindowInsets.safeDrawing
                            },
                        ).padding(top = 8.dp),
                ) {
                    val wallHeight =
                        minOf(
                            maxOf(maxHeight - EditingControlsHeight, MinWallHeight),
                            maxHeight * MAX_WALL_SHARE,
                        )
                    val close = { screen = Screen.DESIGN }
                    val sides = PaddingValues(horizontal = ScreenPadding)
                    when (screen) {
                        Screen.WALL_SIZE -> {
                            WallSetupScreen(
                                state = state,
                                onAction = onAction,
                                onClose = close,
                                wallHeight = wallHeight,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = sides,
                                initialFocus = wallFocus,
                            )
                        }

                        Screen.CUT_LIST -> {
                            CutListScreen(
                                state = state,
                                onClose = close,
                                wallHeight = wallHeight,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = sides,
                            )
                        }

                        Screen.LICENCES -> {
                            LicencesScreen(
                                onClose = close,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = sides,
                            )
                        }

                        Screen.DESIGN -> {
                            DesignScreen(
                                state = state,
                                onAction = onAction,
                                wallHeight = maxHeight * DESIGN_WALL_SHARE,
                                onWallSize = { openWallSize(null) },
                                onCutList = { screen = Screen.CUT_LIST },
                                onDimension = { dimension ->
                                    when (dimension) {
                                        Dimension.WallWidth, Dimension.WallHeight -> openWallSize(dimension)
                                        is Dimension.Of -> openMeasurement(dimension.layer, dimension.measurement)
                                    }
                                },
                                onCustom = { layer, edited -> openMeasurement(layer, edited) },
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = sides,
                                keypad = editing,
                                onCloseKeypad = { measurement = null },
                                onLicences = { screen = Screen.LICENCES },
                                hints = hints,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun TrimLabAppPreview() = TrimLabApp(SampleDesigns.state(selection = SampleDesigns.baseboard), onAction = {})

private enum class Screen {
    DESIGN,
    WALL_SIZE,
    CUT_LIST,
    LICENCES,
}

internal const val WALL = "wall"

private val ScreenPadding = 16.dp
private val TopAndSides = WindowInsetsSides.Top + WindowInsetsSides.Horizontal

private val EditingControlsHeight = 440.dp
private val MinWallHeight = 160.dp
private const val MAX_WALL_SHARE = 0.45f
private const val DESIGN_WALL_SHARE = 0.6f
