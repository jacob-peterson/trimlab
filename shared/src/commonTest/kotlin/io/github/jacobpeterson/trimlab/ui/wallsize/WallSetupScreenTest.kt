package io.github.jacobpeterson.trimlab.ui.wallsize

import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class WallSetupScreenTest : ComposeUiTest() {
    @Test
    fun typingAWidthResizesTheDesign() =
        runComposeUiTest {
            val viewModel = showSetup()

            onNodeWithTag(WIDTH_FIELD).performTextReplacement("10' 6")
            onNodeWithTag(WIDTH_FIELD).performImeAction()
            waitForIdle()

            assertEquals(Wall(Length.feetAndInches(10, 6), Length.feetAndInches(8)), viewModel.wall())
            assertEquals(Length.feetAndInches(10, 6), viewModel.state.value.scene.bounds.width)
        }

    @Test
    fun theKeypadTypesIntoTheFocusedField() =
        runComposeUiTest {
            val viewModel = showSetup()

            onNodeWithTag(HEIGHT_FIELD).requestFocus()
            onNodeWithTag(HEIGHT_FIELD).performTextClearance()
            tap("9", "'", "6", "Done")

            assertEquals(Wall(Length.feetAndInches(12), Length.feetAndInches(9, 6)), viewModel.wall())
            assertShows(HEIGHT_FIELD, "9' 6\"")
        }

    @Test
    fun aMetricWallTakesMillimetres() =
        runComposeUiTest {
            val viewModel = showSetup(UnitSystem.METRIC)

            onNodeWithTag(WIDTH_FIELD).performTextReplacement("3200")
            onNodeWithTag(WIDTH_FIELD).performImeAction()
            waitForIdle()

            assertEquals(Length.millimetres(3200), viewModel.wall().width)
            assertShows(WIDTH_FIELD, "3200 mm")
        }

    @Test
    fun switchingTheKeypadToMillimetresSwitchesBothFields() =
        runComposeUiTest {
            showSetup()

            onNode(
                hasText("mm") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected),
            ).performScrollTo().performClick()
            waitForIdle()

            assertShows(WIDTH_FIELD, "3658 mm")
            assertShows(HEIGHT_FIELD, "2438 mm")
        }

    @Test
    fun clearingAFieldPutsTheWallBack() =
        runComposeUiTest {
            val viewModel = showSetup()

            onNodeWithTag(WIDTH_FIELD).performTextClearance()
            onNodeWithTag(WIDTH_FIELD).performImeAction()
            waitForIdle()

            assertShows(WIDTH_FIELD, "12'")
            assertFalse(viewModel.state.value.canUndo)
        }

    private fun Ui.showSetup(units: UnitSystem = UnitSystem.IMPERIAL): WallEditorViewModel {
        val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall.copy(units = units))
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            WallSetupScreen(state, viewModel::onAction, onClose = {}, wallHeight = 240.dp)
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

    private fun Ui.assertShows(
        field: String,
        text: String,
    ) {
        onNodeWithTag(field).assert(hasText(text))
    }

    private fun WallEditorViewModel.wall(): Wall = state.value.design.wall
}
