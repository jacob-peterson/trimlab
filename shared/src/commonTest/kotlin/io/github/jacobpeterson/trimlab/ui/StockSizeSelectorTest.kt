package io.github.jacobpeterson.trimlab.ui

import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class StockSizeSelectorTest : ComposeUiTest() {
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
    fun customOpensTheFieldAndKeypadForAnyHeight() = runComposeUiTest {
        val viewModel = showSelector(LayerId("baseboard"))
        onNodeWithTag(CUSTOM_SIZE_FIELD).assertDoesNotExist()
        onNodeWithText("Custom").assertIsNotSelected()

        onNodeWithText("Custom").performClick()
        onNodeWithTag(CUSTOM_SIZE_FIELD).performTextClearance()
        tap("6", "1/2", "Done")

        assertEquals(Length.inches(6, 1, 2), viewModel.baseboardHeight())
        onNodeWithText("Custom").assertIsSelected()
        onNodeWithText("4 1/4\"").assertIsNotSelected()
    }

    @Test
    fun aLayerWithoutStockSizesShowsNoSelector() = runComposeUiTest {
        showSelector(LayerId("chair-rail"))

        onNodeWithText("Custom").assertDoesNotExist()
    }

    @Test
    fun nothingSelectedShowsNoSelector() = runComposeUiTest {
        val viewModel = showSelector(null)

        onNodeWithText("Custom").assertDoesNotExist()
        assertFalse(viewModel.state.value.canUndo)
    }

    private fun Ui.showSelector(selection: LayerId?): WallEditorViewModel {
        val sample = SampleDesigns.chairRailWall
        val stockBaseboard = sample.layers.map { if (it.spec is Baseboard) it.copy(spec = Baseboard.forWall(sample.wall)) else it }
        val viewModel = WallEditorViewModel(sample.copy(layers = stockBaseboard))
        viewModel.onAction(EditorAction.Select(selection))
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            StockSizeSelector(state, viewModel::onAction)
        }
        waitForIdle()
        return viewModel
    }

    private fun Ui.tap(vararg labels: String) {
        for (label in labels) onNode(hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)).performClick()
        waitForIdle()
    }

    private fun WallEditorViewModel.baseboardHeight(): Length =
        (state.value.design.layer(LayerId("baseboard"))!!.spec as Baseboard).height
}
