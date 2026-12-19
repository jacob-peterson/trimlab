package io.github.jacobpeterson.trimlab.ui

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class StockSizeSelectorTest : ComposeUiTest() {
    private val customTaps = mutableListOf<Pair<LayerId, Measurement>>()

    @Test
    fun pickingFiveAndAQuarterResizesTheBaseboard() = runComposeUiTest {
        val viewModel = showSelector(LayerId("baseboard"))
        onNodeWithText("4 1/4\"").assertIsSelected()

        onNodeWithText("5 1/4\"").performClick()
        waitForIdle()

        assertEquals(Length.inches(5, 1, 4), viewModel.baseboardHeight())
        assertTrue(viewModel.state.value.canUndo)
        onNodeWithText("5 1/4\"").assertIsSelected()
        onNodeWithText("4 1/4\"").assertIsNotSelected()
    }

    @Test
    fun customAsksToTypeTheLayersStockMeasurement() = runComposeUiTest {
        val viewModel = showSelector(LayerId("baseboard"))
        onNodeWithText("Custom").assertIsNotSelected()

        onNodeWithText("Custom").performClick()

        assertEquals(listOf(LayerId("baseboard") to Measurement.BASEBOARD_HEIGHT), customTaps)
        assertFalse(viewModel.state.value.canUndo)
    }

    @Test
    fun aHeightThatIsNotStockSelectsCustom() = runComposeUiTest {
        val viewModel = showSelector(LayerId("baseboard"))

        viewModel.onAction(EditorAction.SetMeasurement(LayerId("baseboard"), Measurement.BASEBOARD_HEIGHT, Length.inches(6)))
        waitForIdle()

        onNodeWithText("Custom").assertIsSelected()
        onNodeWithText("4 1/4\"").assertIsNotSelected()
    }

    @Test
    fun sizesThatWouldReachTheRailAreDisabled() = runComposeUiTest {
        val viewModel = showSelector(LayerId("baseboard"))

        viewModel.onAction(EditorAction.SetMeasurement(LayerId("chair-rail"), Measurement.RAIL_CENTER_HEIGHT, Length.inches(8)))
        waitForIdle()

        onNodeWithText("5 1/4\"").assertIsEnabled()
        onNodeWithText("7 1/4\"").assertIsNotEnabled().performClick()
        assertEquals(Baseboard.StockHeights.default, viewModel.baseboardHeight())
    }

    @Test
    fun aLayerWithoutStockSizesShowsNoSelector() = runComposeUiTest {
        showSelector(LayerId("chair-rail"))

        onNodeWithText("Custom").assertDoesNotExist()
    }

    @Test
    fun nothingSelectedShowsNoSelector() = runComposeUiTest {
        showSelector(null)

        onNodeWithText("Custom").assertDoesNotExist()
    }

    private fun Ui.showSelector(selection: LayerId?): WallEditorViewModel {
        val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
        viewModel.onAction(EditorAction.Select(selection))
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            StockSizeSelector(state, viewModel::onAction, onCustom = { layer, measurement -> customTaps += layer to measurement })
        }
        waitForIdle()
        return viewModel
    }
}

internal fun WallEditorViewModel.baseboardHeight(): Length =
    (state.value.design.layer(LayerId("baseboard"))!!.spec as Baseboard).height
