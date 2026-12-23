package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.theme.rememberBackdrop
import kotlin.test.Test
import kotlin.test.assertEquals
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class DesignControlsTest : ComposeUiTest() {
    @Test
    fun undoAndRedoStepThroughEditsAndAreOnlyEnabledWhenThereIsOne() =
        runComposeUiTest {
            val viewModel = showControls()
            onNodeWithContentDescription("Undo").assertIsNotEnabled()
            onNodeWithContentDescription("Redo").assertIsNotEnabled()

            runOnIdle { viewModel.onAction(EditorAction.DeleteLayer(SampleDesigns.baseboard)) }
            onNodeWithContentDescription("Undo").assertIsEnabled().performClick()
            waitForIdle()

            assertEquals(SampleDesigns.chairRailWall, viewModel.state.value.design)
            onNodeWithContentDescription("Undo").assertIsNotEnabled()
            onNodeWithContentDescription("Redo").assertIsEnabled().performClick()
            waitForIdle()

            assertEquals(
                listOf(SampleDesigns.chairRail),
                viewModel.state.value.design.layers
                    .map { it.id },
            )
            onNodeWithContentDescription("Redo").assertIsNotEnabled()
        }

    private fun Ui.showControls(): WallEditorViewModel {
        val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            DesignControls(state, viewModel::onAction, onAdd = {}, backdrop = rememberBackdrop())
        }
        waitForIdle()
        return viewModel
    }
}
