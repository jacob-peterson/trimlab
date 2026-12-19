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
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabTheme

@Composable
fun App() {
    val viewModel = viewModel { WallEditorViewModel(SampleDesigns.chairRailWall) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var settingUpWall by rememberSaveable { mutableStateOf(false) }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = settingUpWall || state.selection != null,
        onBackCompleted = {
            if (settingUpWall) settingUpWall = false else viewModel.onAction(EditorAction.Select(null))
        },
    )

    TrimLabTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(top = 8.dp)) {
                val wallHeight = maxHeight * WallShare
                if (settingUpWall) {
                    WallSetupScreen(
                        state = state,
                        onAction = viewModel::onAction,
                        onClose = { settingUpWall = false },
                        wallHeight = wallHeight,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = ScreenPadding),
                    )
                } else {
                    Column(Modifier.fillMaxSize()) {
                        EditableWall(
                            state = state,
                            onAction = viewModel::onAction,
                            modifier = Modifier.fillMaxWidth().height(wallHeight).padding(horizontal = ScreenPadding).testTag(WALL),
                        )
                        Column(
                            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            LayerPanel(
                                state = state,
                                onAction = viewModel::onAction,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 8.dp),
                            )
                            StockSizeSelector(
                                state = state,
                                onAction = viewModel::onAction,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                contentPadding = PaddingValues(horizontal = ScreenPadding),
                            )
                            OutlinedButton(onClick = { settingUpWall = true }, Modifier.padding(bottom = 8.dp)) {
                                Text("Wall size")
                            }
                        }
                    }
                }
            }
        }
    }
}

internal const val WALL = "wall"

private val ScreenPadding = 16.dp
private const val WallShare = 0.4f
