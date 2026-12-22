package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.licences.licences
import kotlin.test.Test
import kotlin.test.assertEquals
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class DesignTopBarTest : ComposeUiTest() {
    private val opened = mutableListOf<String>()

    @Test
    fun undoAndRedoStepThroughEditsAndAreOnlyEnabledWhenThereIsOne() =
        runComposeUiTest {
            val viewModel = showBar()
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

    @Test
    fun theMenuOpensTheDesignsWallSizeTheCutListAndTheLicences() =
        runComposeUiTest {
            showBar()

            onNodeWithContentDescription("More").performClick()
            onNodeWithText("Designs").performClick()
            onNodeWithContentDescription("More").performClick()
            onNodeWithText("Wall size").performClick()
            onNodeWithText("Wall size").assertDoesNotExist()
            onNodeWithContentDescription("More").performClick()
            onNodeWithText("Cut list").performClick()
            onNodeWithContentDescription("More").performClick()
            onNodeWithText("Open-source licences").performClick()

            assertEquals(listOf("designs", "wall size", "cut list", "licences"), opened)
        }

    @Test
    fun theMenuSwitchesUnits() =
        runComposeUiTest {
            val viewModel = showBar()

            onNodeWithContentDescription("More").performClick()
            onNodeWithText("Millimetres").performClick()
            waitForIdle()

            assertEquals(UnitSystem.METRIC, viewModel.state.value.design.units)
        }

    private fun Ui.showBar(): WallEditorViewModel {
        val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            DesignTopBar(
                state,
                viewModel::onAction,
                onWallSize = { opened += "wall size" },
                onCutList = { opened += "cut list" },
                onLicences = { opened += "licences" },
                onDesigns = { opened += "designs" },
            )
        }
        waitForIdle()
        return viewModel
    }
}
