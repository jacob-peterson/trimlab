package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.compose.ui.tooling.preview.Preview
import io.github.jacobpeterson.trimlab.editor.EditorState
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
    val sizable = state.selectedLayer?.stockSizes != null
    val showing = if (screen == Screen.CUSTOM_SIZE && !sizable) Screen.DESIGN else screen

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
                    )
                    Screen.CUSTOM_SIZE -> CustomSizeScreen(
                        state = state,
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
                        )
                        Column(
                            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            LayerPanel(
                                state = state,
                                onAction = onAction,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 8.dp),
                            )
                            StockSizeSelector(
                                state = state,
                                onAction = onAction,
                                onCustom = { screen = Screen.CUSTOM_SIZE },
                                modifier = Modifier.padding(bottom = 8.dp),
                                contentPadding = sides,
                            )
                            OutlinedButton(onClick = { screen = Screen.WALL_SIZE }, Modifier.padding(bottom = 8.dp)) {
                                Text("Wall size")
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
    CUSTOM_SIZE,
}

internal const val WALL = "wall"

private val ScreenPadding = 16.dp
private val EditingControlsHeight = 440.dp
private val MinWallHeight = 160.dp
private const val MaxWallShare = 0.45f
