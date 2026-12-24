package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Balance
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class LayerPanelTest : ComposeUiTest() {
    private val edited = mutableListOf<Pair<LayerId, Measurement>>()

    @Test
    fun listsTheLayersTopmostFirst() =
        runComposeUiTest {
            showPanel(SampleDesigns.chairRailWall)

            val rail = onNodeWithText("Chair rail").fetchSemanticsNode().boundsInRoot
            val baseboard = onNodeWithText("Baseboard").fetchSemanticsNode().boundsInRoot
            assertTrue(rail.bottom <= baseboard.top)
        }

    @Test
    fun tappingARowSelectsItsLayerAndTappingItAgainClearsIt() =
        runComposeUiTest {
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
    fun aSelectionMadeElsewhereShowsInThePanel() =
        runComposeUiTest {
            val viewModel = showPanel(SampleDesigns.chairRailWall)

            viewModel.onAction(EditorAction.Select(LayerId("chair-rail")))
            waitForIdle()

            onNodeWithText("Chair rail").assertIsSelected()
        }

    @Test
    fun layersOfOneKindAreNumberedInWallOrder() =
        runComposeUiTest {
            val viewModel = showPanel(SampleDesigns.chairRailWall)

            viewModel.onAction(
                EditorAction.AddLayer(
                    ChairRail(Length.inches(60), Length.inches(2)),
                    Finish.Painted(TrimLayer.DefaultColor),
                ),
            )
            waitForIdle()

            onNodeWithText("Chair rail 1").assertIsNotSelected()
            onNodeWithText("Chair rail 2").assertIsSelected()
        }

    @Test
    fun onlyTheSelectedRowOffersDeleteAndItRemovesThatLayer() =
        runComposeUiTest {
            val viewModel = showPanel(SampleDesigns.chairRailWall)
            onNodeWithText("Delete").assertDoesNotExist()

            onNodeWithText("Chair rail").performClick()
            onNodeWithText("Delete").performScrollTo().performClick()
            waitForIdle()

            assertEquals(
                listOf(LayerId("baseboard")),
                viewModel.state.value.design.layers
                    .map { it.id },
            )
            assertNull(viewModel.state.value.selection)
            assertTrue(viewModel.state.value.canUndo)
            onNodeWithText("Chair rail").assertDoesNotExist()
            onNodeWithText("Delete").assertDoesNotExist()
        }

    @Test
    fun eachRowSumsUpItsLayerInOneLine() =
        runComposeUiTest {
            showPanel(
                SampleDesigns.pictureFrameWall.copy(
                    layers =
                        SampleDesigns.pictureFrameWall.layers + SampleDesigns.beadBoardWall.layers.last() +
                            SampleDesigns.shiplapWall.layers.first(),
                ),
            )

            onNodeWithText("4 1/4\" tall").assertExists()
            onNodeWithText("3\" rail at 2' 8\"").assertExists()
            onNodeWithText("4 boxes · below the rail").assertExists()
            onNodeWithText("42 boards · below the rail").assertExists()
            onNodeWithText("full height", substring = true).assertExists()
        }

    @Test
    fun stackedBoxesCountTheirRows() =
        runComposeUiTest {
            showPanel(SampleDesigns.fullHeightFrameWall)

            onNodeWithText("4 boxes in 3 rows").assertExists()
        }

    @Test
    fun withNoRailThereIsNoChoiceOfWhereAPanelGoes() =
        runComposeUiTest {
            val viewModel = showPanel(SampleDesigns.shiplapWall)
            viewModel.onAction(EditorAction.Select(SampleDesigns.shiplap))
            waitForIdle()

            onNodeWithTag(LAYER_SETTINGS).assertExists()
            onNodeWithText("Covers").assertDoesNotExist()
            onNodeWithText("Below rail").assertDoesNotExist()
            onNodeWithText("rail", substring = true).assertDoesNotExist()
        }

    @Test
    fun boardAndBattenOffersLumberChipsForEachBoughtSize() =
        runComposeUiTest {
            val viewModel = showPanel(SampleDesigns.boardAndBattenWall)
            viewModel.onAction(EditorAction.Select(SampleDesigns.boardAndBatten))
            waitForIdle()

            listOf(
                "Batten width",
                "Top rail height",
                "Cap height",
            ).forEach { onNodeWithText(it).performScrollTo().assertExists() }
            onNodeWithText("1×6 · 5 1/2\"").performScrollTo().performClick()
            waitForIdle()

            assertEquals(
                Length.inches(5, 1, 2),
                (
                    viewModel.state.value.design
                        .layer(SampleDesigns.boardAndBatten)
                        ?.spec as BoardAndBatten
                ).topRailHeight,
            )
            onNodeWithText("Batten spacing").performScrollTo().assertExists()
        }

    @Test
    fun onlyTheSelectedLayerExpandsIntoItsSettings() =
        runComposeUiTest {
            val viewModel = showPanel(SampleDesigns.chairRailWall)
            onNodeWithTag(LAYER_SETTINGS).assertDoesNotExist()

            viewModel.onAction(EditorAction.Select(SampleDesigns.baseboard))
            waitForIdle()

            onNodeWithTag(LAYER_SETTINGS).assertExists()
            onNodeWithText("Size").assertExists()
            onNodeWithText("Covers").assertDoesNotExist()
        }

    @Test
    fun panelSettingsMoveTheRegionAndListTheLayoutValues() =
        runComposeUiTest {
            val viewModel = showPanel(SampleDesigns.pictureFrameWall)
            viewModel.onAction(EditorAction.Select(SampleDesigns.pictureFrames))
            waitForIdle()

            onNodeWithText("Above rail").performScrollTo().performClick()
            waitForIdle()
            assertEquals(
                Region.ABOVE_RAIL,
                (
                    viewModel.state.value.design
                        .layer(SampleDesigns.pictureFrames)
                        ?.spec as PictureFrame
                ).region,
            )
            onNodeWithText("Above rail").assertIsSelected()

            onNodeWithText("Side margin").performScrollTo().performClick()
            assertEquals(listOf(SampleDesigns.pictureFrames to Measurement.SIDE_MARGIN), edited)
        }

    @Test
    fun shiplapSettingsChooseWhereTheRippedBoardGoes() =
        runComposeUiTest {
            val viewModel = showPanel(SampleDesigns.shiplapWall)
            viewModel.onAction(EditorAction.Select(SampleDesigns.shiplap))
            waitForIdle()
            onNodeWithText("Split").assertIsSelected()

            onNodeWithText("At top").performScrollTo().performClick()
            waitForIdle()

            assertEquals(
                Balance.TOP,
                (
                    viewModel.state.value.design
                        .layer(SampleDesigns.shiplap)
                        ?.spec as Shiplap
                ).balance,
            )
        }

    @Test
    fun anEmptyWallSaysSo() =
        runComposeUiTest {
            showPanel(SampleDesigns.emptyWall)

            onNodeWithText("No trim or openings yet").assertExists()
        }

    private fun Ui.showPanel(design: WallDesign): WallEditorViewModel {
        val viewModel = WallEditorViewModel(design)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            LayerPanel(state, viewModel::onAction, Modifier.verticalScroll(rememberScrollState()), onEditMeasurement = {
                layer,
                measurement,
                ->
                edited +=
                    layer to measurement
            })
        }
        waitForIdle()
        return viewModel
    }
}
