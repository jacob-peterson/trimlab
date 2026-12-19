package io.github.jacobpeterson.trimlab.ui

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class UndoRedoButtonsTest : ComposeUiTest() {
    @Test
    fun undoAndRedoStepThroughEditsAndAreOnlyEnabledWhenThereIsOne() = runComposeUiTest {
        val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            UndoRedoButtons(state, viewModel::onAction)
        }
        onNodeWithText("Undo").assertIsNotEnabled()
        onNodeWithText("Redo").assertIsNotEnabled()

        runOnIdle { viewModel.onAction(EditorAction.DeleteLayer(SampleDesigns.baseboard)) }
        onNodeWithText("Undo").assertIsEnabled().performClick()
        waitForIdle()

        assertEquals(SampleDesigns.chairRailWall, viewModel.state.value.design)
        onNodeWithText("Undo").assertIsNotEnabled()
        onNodeWithText("Redo").assertIsEnabled().performClick()
        waitForIdle()

        assertEquals(listOf(SampleDesigns.chairRail), viewModel.state.value.design.layers.map { it.id })
        onNodeWithText("Redo").assertIsNotEnabled()
    }
}
