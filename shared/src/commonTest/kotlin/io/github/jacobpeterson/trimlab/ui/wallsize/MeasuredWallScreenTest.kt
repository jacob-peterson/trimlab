package io.github.jacobpeterson.trimlab.ui.wallsize

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.measure.WallGeometry
import io.github.jacobpeterson.trimlab.measure.WallMeasurement
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class MeasuredWallScreenTest : ComposeUiTest() {
    private val measured = WallMeasurement(WallGeometry.metres(3.6), WallGeometry.metres(2.44))

    @Test
    fun theMeasurementShowsRoundedToASixteenth() =
        runComposeUiTest {
            show()

            onNodeWithTag(MEASURED_WIDTH).assert(hasText("11' 9 3/4\""))
            onNodeWithTag(MEASURED_HEIGHT).assert(hasText("8' 1/16\""))
            onNodeWithText("Check with a tape", substring = true).assertExists()
        }

    @Test
    fun usingTheMeasurementResizesTheWallInOneUndoEntry() =
        runComposeUiTest {
            val viewModel = show()

            onNodeWithText("Use").performScrollTo().performClick()
            waitForIdle()

            assertEquals(Wall(Length.inches(141, 3, 4), Length.inches(96, 1, 16)), viewModel.state.value.design.wall)
            viewModel.onAction(EditorAction.Undo)
            assertEquals(SampleDesigns.chairRailWall.wall, viewModel.state.value.design.wall)
        }

    @Test
    fun aCorrectedSideIsUsedInPlaceOfTheMeasuredOne() =
        runComposeUiTest {
            val viewModel = show()

            onNodeWithTag(MEASURED_HEIGHT).performTextReplacement("8'")
            onNodeWithTag(MEASURED_HEIGHT).performImeAction()
            onNodeWithText("Use").performScrollTo().performClick()
            waitForIdle()

            assertEquals(Wall(Length.inches(141, 3, 4), Length.feetAndInches(8)), viewModel.state.value.design.wall)
        }

    @Test
    fun scanningAgainLeavesTheWallAlone() =
        runComposeUiTest {
            var again = false
            val viewModel = show(onScanAgain = { again = true })

            onNodeWithText("Scan again").performScrollTo().performClick()
            waitForIdle()

            assertTrue(again)
            assertEquals(SampleDesigns.chairRailWall.wall, viewModel.state.value.design.wall)
        }

    private fun Ui.show(onScanAgain: () -> Unit = {}): WallEditorViewModel {
        val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            MeasuredWallScreen(
                measured,
                state,
                onUse = { viewModel.onAction(EditorAction.ApplyMeasurement(it)) },
                onScanAgain = onScanAgain,
                onClose = {},
                wallHeight = 200.dp,
            )
        }
        waitForIdle()
        return viewModel
    }
}
