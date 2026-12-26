package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.SystemBack
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.components.WALL
import io.github.jacobpeterson.trimlab.ui.layers.stockSizesTag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class DesignSheetTest : ComposeUiTest() {
    private val back = SystemBack()
    private val tall =
        SampleDesigns.boardAndBattenAloneWall.copy(
            wall = Wall(Length.feetAndInches(8), Length.feetAndInches(16)),
        )

    @Test
    fun aTallWallLeavesHalfTheScreenForTheLayers() =
        runComposeUiTest {
            show()

            assertTrue(sheet().height >= wall().height * 0.95f, "${sheet()} under ${wall()}")
        }

    @Test
    fun theSheetPullsDownToTheControlsAndUpOverTheWall() =
        runComposeUiTest {
            show()
            val half = sheet().height

            pullDown()
            assertTrue(sheet().height < half / 2)
            val controls = onNodeWithTag(CONTROLS).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue(controls.top >= sheet().top, "$controls sits on ${sheet()}")
            onNodeWithText("Board and batten").assertIsNotDisplayed()

            onNodeWithTag(SHEET_HANDLE).performClick()
            waitForIdle()
            assertEquals(half, sheet().height)
            onNodeWithText("Board and batten").assertIsDisplayed()

            onNodeWithTag(SHEET_HANDLE).performTouchInput { swipeUp(bottom, -height * 16f) }
            waitForIdle()
            assertTrue(sheet().height > half)
            assertTrue(wall().height > 0f)
        }

    @Test
    fun selectingALayerRaisesALoweredSheet() =
        runComposeUiTest {
            val viewModel = show()
            val half = sheet().height
            pullDown()

            runOnIdle { viewModel.onAction(EditorAction.Select(SampleDesigns.boardAndBatten)) }
            waitForIdle()

            assertEquals(half, sheet().height)
        }

    @Test
    fun selectingTrimOnATallWallZoomsInOnIt() =
        runComposeUiTest {
            val viewModel = show()
            runOnIdle { viewModel.onAction(EditorAction.Select(SampleDesigns.boardAndBatten)) }
            waitForIdle()
            val grip = onNode(hasTestTag(GRIP) and hasContentDescription("Panel height"))
            val top =
                grip
                    .fetchSemanticsNode()
                    .boundsInRoot.center.y - wall().top

            assertTrue(top < wall().height * 0.5f, "the top edge is at $top of ${wall().height}")
        }

    @Test
    fun swipingThroughTheSizesKeepsTheLayer() =
        runComposeUiTest {
            val viewModel = show()
            runOnIdle { viewModel.onAction(EditorAction.Select(SampleDesigns.boardAndBatten)) }
            waitForIdle()
            onNodeWithTag(SHEET_HANDLE).performTouchInput { swipeUp(bottom, -height * 16f) }
            waitForIdle()

            repeat(3) {
                onNodeWithTag(stockSizesTag(Measurement.BATTEN_WIDTH)).performTouchInput { swipeLeft() }
                waitForIdle()
            }

            assertNotNull(
                viewModel.state.value.design
                    .layer(SampleDesigns.boardAndBatten),
            )
        }

    private fun Ui.pullDown() {
        onNodeWithTag(SHEET_HANDLE).performTouchInput { swipeDown(top, height * 20f) }
        waitForIdle()
    }

    private fun Ui.sheet(): Rect = onNodeWithTag(LAYER_SHEET).fetchSemanticsNode().boundsInRoot

    private fun Ui.wall(): Rect = onNodeWithTag(WALL).fetchSemanticsNode().boundsInRoot

    private fun Ui.show(): WallEditorViewModel {
        val viewModel = WallEditorViewModel(tall)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            back.Provide {
                DesignScreen(
                    state = state,
                    onAction = viewModel::onAction,
                    onWallSize = {},
                    onCutList = {},
                    onDimension = {},
                    onCustom = { _, _ -> },
                    modifier = Modifier.size(320.dp, 640.dp),
                    hints = InMemoryHints(Hint.DRAG),
                )
            }
        }
        waitForIdle()
        return viewModel
    }
}
