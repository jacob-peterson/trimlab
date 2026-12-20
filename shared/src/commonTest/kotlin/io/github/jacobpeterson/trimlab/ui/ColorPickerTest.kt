package io.github.jacobpeterson.trimlab.ui

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class ColorPickerTest : ComposeUiTest() {
    @Test
    fun theWallPickerPaintsTheWall() =
        runComposeUiTest {
            val viewModel = showPickers()

            onNodeWithText("Wall color").assertExists()
            onNodeWithContentDescription("Greige").assertIsSelected()
            onNodeWithContentDescription("Sage").performScrollTo().performClick()
            waitForIdle()

            val state = viewModel.state.value
            assertEquals(Rgb(0xB7C4A8), state.design.wallColor)
            assertEquals(Fill(state.scene.bounds, Rgb(0xB7C4A8)), state.scene.elements.first())
            onNodeWithContentDescription("Sage").assertIsSelected()
            assertTrue(state.canUndo)
        }

    @Test
    fun aSelectedLayersSettingsPaintThatLayer() =
        runComposeUiTest {
            val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
            viewModel.onAction(EditorAction.Select(SampleDesigns.chairRail))
            setContent {
                val state by viewModel.state.collectAsStateWithLifecycle()
                LayerPanel(state, viewModel::onAction)
            }
            waitForIdle()

            onNodeWithText("Color").assertExists()
            onNodeWithContentDescription("Navy").performScrollTo().performClick()
            waitForIdle()

            val layers = viewModel.state.value.design.layers
            assertEquals(Rgb(0x2C3A4F), layers.single { it.id == SampleDesigns.chairRail }.color)
            assertEquals(TrimLayer.DefaultColor, layers.single { it.id == SampleDesigns.baseboard }.color)
            assertEquals(WallDesign.DefaultWallColor, viewModel.state.value.design.wallColor)
        }

    @Test
    fun withARailTheWallIsPaintedAboveAndBelowItApart() =
        runComposeUiTest {
            val viewModel = showPickers(SampleDesigns.chairRailWall)

            onNodeWithText("Wall color").assertDoesNotExist()
            onNodeWithText("Wall above rail").assertExists()
            onNodeWithText("Wall below rail").assertExists()
            onAllNodesWithContentDescription("Navy")[1].performScrollTo().performClick()
            waitForIdle()

            val design = viewModel.state.value.design
            assertEquals(Rgb(0x2C3A4F), design.lowerWallColor)
            assertEquals(WallDesign.DefaultWallColor, design.wallColor)
            onAllNodesWithContentDescription("Navy")[1].assertIsSelected()
            onAllNodesWithContentDescription("Navy")[0].assertIsNotSelected()
        }

    private fun Ui.showPickers(design: WallDesign = SampleDesigns.emptyWall): WallEditorViewModel {
        val viewModel = WallEditorViewModel(design)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            WallColorPicker(state, viewModel::onAction)
        }
        waitForIdle()
        return viewModel
    }
}
