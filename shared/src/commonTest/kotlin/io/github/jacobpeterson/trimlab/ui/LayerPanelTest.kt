package io.github.jacobpeterson.trimlab.ui

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class LayerPanelTest : ComposeUiTest() {
    @Test
    fun listsTheLayersTopmostFirst() = runComposeUiTest {
        showPanel(SampleDesigns.chairRailWall)

        val rail = onNodeWithText("Chair rail").fetchSemanticsNode().boundsInRoot
        val baseboard = onNodeWithText("Baseboard").fetchSemanticsNode().boundsInRoot
        assertTrue(rail.bottom <= baseboard.top)
    }

    @Test
    fun tappingARowSelectsItsLayerAndTappingItAgainClearsIt() = runComposeUiTest {
        val viewModel = showPanel(SampleDesigns.chairRailWall)

        onNodeWithText("Baseboard").performClick()
        waitForIdle()
        assertEquals(LayerId("baseboard"), viewModel.state.value.selection)
        onNodeWithText("Baseboard").assertIsSelected()
        onNodeWithText("Chair rail").assertIsNotSelected()

        onNodeWithText("Baseboard").performClick()
        waitForIdle()
        assertNull(viewModel.state.value.selection)
        onNodeWithText("Baseboard").assertIsNotSelected()
    }

    @Test
    fun aSelectionMadeElsewhereShowsInThePanel() = runComposeUiTest {
        val viewModel = showPanel(SampleDesigns.chairRailWall)

        viewModel.onAction(EditorAction.Select(LayerId("chair-rail")))
        waitForIdle()

        onNodeWithText("Chair rail").assertIsSelected()
    }

    @Test
    fun layersOfOneKindAreNumberedInWallOrder() = runComposeUiTest {
        val viewModel = showPanel(SampleDesigns.chairRailWall)

        viewModel.onAction(EditorAction.AddLayer(ChairRail(Length.inches(60), Length.inches(2)), TrimLayer.DefaultColor))
        waitForIdle()

        onNodeWithText("Chair rail 1").assertIsNotSelected()
        onNodeWithText("Chair rail 2").assertIsSelected()
    }

    @Test
    fun onlyTheSelectedRowOffersDeleteAndItRemovesThatLayer() = runComposeUiTest {
        val viewModel = showPanel(SampleDesigns.chairRailWall)
        onNodeWithText("Delete").assertDoesNotExist()

        onNodeWithText("Chair rail").performClick()
        onNodeWithText("Delete").performClick()
        waitForIdle()

        assertEquals(listOf(LayerId("baseboard")), viewModel.state.value.design.layers.map { it.id })
        assertNull(viewModel.state.value.selection)
        assertTrue(viewModel.state.value.canUndo)
        onNodeWithText("Chair rail").assertDoesNotExist()
        onNodeWithText("Delete").assertDoesNotExist()
    }

    @Test
    fun eachRowSumsUpItsLayerInOneLine() = runComposeUiTest {
        showPanel(
            SampleDesigns.pictureFrameWall.copy(
                layers = SampleDesigns.pictureFrameWall.layers + SampleDesigns.beadBoardWall.layers.last() + SampleDesigns.shiplapWall.layers.first(),
            ),
        )

        onNodeWithText("4 1/4\" tall").assertExists()
        onNodeWithText("3\" rail at 2' 8\"").assertExists()
        onNodeWithText("4 boxes · below the rail").assertExists()
        onNodeWithText("42 boards · below the rail").assertExists()
        onNodeWithText("full height", substring = true).assertExists()
    }

    @Test
    fun stackedBoxesCountTheirRows() = runComposeUiTest {
        showPanel(SampleDesigns.fullHeightFrameWall)

        onNodeWithText("4 boxes in 3 rows · full height").assertExists()
    }

    @Test
    fun anEmptyWallSaysSo() = runComposeUiTest {
        showPanel(SampleDesigns.emptyWall)

        onNodeWithText("No trim yet").assertExists()
    }

    private fun Ui.showPanel(design: WallDesign): WallEditorViewModel {
        val viewModel = WallEditorViewModel(design)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            LayerPanel(state, viewModel::onAction)
        }
        waitForIdle()
        return viewModel
    }
}
