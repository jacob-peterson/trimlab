package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.layers.baseboardHeight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class KeypadSheetTest : ComposeUiTest() {
    private var closed = false

    @Test
    fun theKeypadTypesAnyHeightThatFits() =
        runComposeUiTest {
            val viewModel = showScreen()

            onNodeWithTag(MEASUREMENT_FIELD).performTextClearance()
            tap("6", "1/2", "Done")

            assertEquals(Length.inches(6, 1, 2), viewModel.baseboardHeight())
            assertTrue(viewModel.state.value.canUndo)
            assertTrue(closed)
            viewModel.onAction(EditorAction.Undo)
            assertEquals(Baseboard.StockHeights.default, viewModel.baseboardHeight())
        }

    @Test
    fun theWallFollowsEachValidLengthAsItIsTyped() =
        runComposeUiTest {
            val viewModel = showScreen()

            onNodeWithTag(MEASUREMENT_FIELD).performTextClearance()
            tap("5")

            assertEquals(Length.inches(5), viewModel.baseboardHeight())
            assertEquals(Measurement.BASEBOARD_HEIGHT, viewModel.state.value.scrubbing)
            assertFalse(viewModel.state.value.canUndo)
            assertFalse(closed)
        }

    @Test
    fun cancelPutsTheTypedValueBack() =
        runComposeUiTest {
            val viewModel = showScreen()
            onNodeWithTag(MEASUREMENT_FIELD).performTextClearance()
            tap("6")

            onNodeWithText("Cancel").performClick()
            waitForIdle()

            assertEquals(Baseboard.StockHeights.default, viewModel.baseboardHeight())
            assertFalse(viewModel.state.value.canUndo)
            assertTrue(closed)
        }

    @Test
    fun aBaseboardTallerThanTheRailAllowsIsRefused() =
        runComposeUiTest {
            val viewModel = showScreen()
            onNodeWithText("Up to 2' 6 1/2\"").assertExists()

            onNodeWithTag(MEASUREMENT_FIELD).performTextClearance()
            tap("4", "0", "Done")

            assertEquals(Baseboard.StockHeights.default, viewModel.baseboardHeight())
            onNodeWithTag(MEASUREMENT_FIELD).assert(hasText("4 1/4\""))
        }

    @Test
    fun namesTheMeasurementAndGoesBackToTheDesign() =
        runComposeUiTest {
            showScreen()
            onNodeWithText("Baseboard height").assertExists()

            onNodeWithText("Cancel").performClick()

            assertTrue(closed)
        }

    private fun Ui.showScreen(): WallEditorViewModel {
        val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
        viewModel.onAction(EditorAction.Select(LayerId("baseboard")))
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            if (!closed) {
                KeypadSheet(
                    state,
                    Measurement.BASEBOARD_HEIGHT,
                    viewModel::onAction,
                    onClose = { closed = true },
                )
            }
        }
        waitForIdle()
        return viewModel
    }

    private fun Ui.tap(vararg labels: String) {
        for (label in labels) {
            onNode(
                hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button),
            ).performScrollTo().performClick()
        }
        waitForIdle()
    }
}
