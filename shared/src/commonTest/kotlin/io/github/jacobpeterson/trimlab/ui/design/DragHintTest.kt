package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.SystemBack
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class DragHintTest : ComposeUiTest() {
    private val back = SystemBack()

    @Test
    fun nothingSelectedShowsNoHint() =
        runComposeUiTest {
            showDesign(selection = null)

            onNodeWithTag(DRAG_HINT).assertDoesNotExist()
        }

    @Test
    fun aSelectedLayerWithGripsShowsTheHintUntilGotIt() =
        runComposeUiTest {
            val hints = showDesign()

            onNodeWithTag(DRAG_HINT).assertIsDisplayed()
            onNodeWithText("Got it").performClick()
            waitForIdle()

            onNodeWithTag(DRAG_HINT).assertDoesNotExist()
            assertTrue(hints.seen(Hint.DRAG))
        }

    @Test
    fun theFirstDragOnTheWallRetiresTheHint() =
        runComposeUiTest {
            val hints = showDesign()

            onNode(hasTestTag(GRIP) and hasContentDescription("Gap between boxes")).performTouchInput {
                down(center)
                moveBy(Offset(40.dp.toPx(), 0f))
                moveBy(Offset(20.dp.toPx(), 0f))
                up()
            }
            waitForIdle()

            assertTrue(hints.seen(Hint.DRAG))
            onNodeWithTag(DRAG_HINT).assertDoesNotExist()
        }

    @Test
    fun scrubbingASettingRetiresTheHint() =
        runComposeUiTest {
            val hints = showDesign()

            onNodeWithText("Gap between boxes").performScrollTo().performTouchInput { swipeRight() }
            waitForIdle()

            assertTrue(hints.seen(Hint.DRAG))
        }

    @Test
    fun aSeenHintStaysAway() =
        runComposeUiTest {
            val hints = showDesign(hints = InMemoryHints(Hint.DRAG))

            onNodeWithTag(DRAG_HINT).assertDoesNotExist()
            assertTrue(hints.seen(Hint.DRAG))
        }

    @Test
    fun openingTheKeypadHidesTheHintWithoutRetiringIt() =
        runComposeUiTest {
            val hints = InMemoryHints()
            val viewModel = WallEditorViewModel(SampleDesigns.pictureFrameWall)
            viewModel.onAction(EditorAction.Select(SampleDesigns.pictureFrames))
            setContent {
                val state by viewModel.state.collectAsStateWithLifecycle()
                back.Provide {
                    DesignScreen(
                        state = state,
                        onAction = viewModel::onAction,
                        wallHeight = 360.dp,
                        onWallSize = {},
                        onCutList = {},
                        onDimension = {},
                        onCustom = { _, _ -> },
                        modifier = Modifier.size(400.dp, 800.dp),
                        keypad = Measurement.BOX_GAP,
                        hints = hints,
                    )
                }
            }
            waitForIdle()

            onNodeWithTag(DRAG_HINT).assertDoesNotExist()
            assertFalse(hints.seen(Hint.DRAG))
        }

    private fun Ui.showDesign(
        selection: LayerId? = SampleDesigns.pictureFrames,
        hints: HintStore = InMemoryHints(),
    ): HintStore {
        val viewModel = WallEditorViewModel(SampleDesigns.pictureFrameWall)
        viewModel.onAction(EditorAction.Select(selection))
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            back.Provide {
                DesignScreen(
                    state = state,
                    onAction = viewModel::onAction,
                    wallHeight = 360.dp,
                    onWallSize = {},
                    onCutList = {},
                    onDimension = {},
                    onCustom = { _, _ -> },
                    modifier = Modifier.size(400.dp, 640.dp),
                    hints = hints,
                )
            }
        }
        waitForIdle()
        return hints
    }
}
