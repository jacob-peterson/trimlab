package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.SystemBack
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.design.DesignScreen
import io.github.jacobpeterson.trimlab.ui.design.GRIP
import io.github.jacobpeterson.trimlab.ui.design.Hint
import io.github.jacobpeterson.trimlab.ui.design.InMemoryHints
import io.github.jacobpeterson.trimlab.ui.design.scrollClearOfTheControls
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class WallSizeRowsTest : ComposeUiTest() {
    private val back = SystemBack()
    private val opened = mutableListOf<Dimension>()

    @Test
    fun theSteppersNudgeTheWallAnEighthAtATime() =
        runComposeUiTest {
            val viewModel = showOpenWall()
            val wall = viewModel.state.value.design.wall

            onNodeWithContentDescription("Increase wall width").performSemanticsAction(SemanticsActions.OnClick)
            onNodeWithContentDescription("Decrease wall height").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()

            assertEquals(wall.width + Length.inches(0, 1, 8), viewModel.state.value.design.wall.width)
            assertEquals(wall.height - Length.inches(0, 1, 8), viewModel.state.value.design.wall.height)
        }

    @Test
    fun draggingARowSidewaysScrubsTheWallAsOneUndoEntry() =
        runComposeUiTest {
            val viewModel = showOpenWall()
            val wall = viewModel.state.value.design.wall
            val row = onNodeWithText("Wall height").performScrollTo()

            row.performTouchInput {
                down(centerLeft + Offset(8f, 0f))
                moveBy(Offset(40.dp.toPx(), 0f))
                moveBy(Offset(60.dp.toPx(), 0f))
            }
            waitForIdle()
            assertFalse(viewModel.state.value.canUndo)
            row.performTouchInput { up() }
            waitForIdle()

            assertTrue(viewModel.state.value.design.wall.height > wall.height)
            assertEquals(wall.width, viewModel.state.value.design.wall.width)
            viewModel.onAction(EditorAction.Undo)
            assertEquals(wall, viewModel.state.value.design.wall)
        }

    @Test
    fun tappingARowOpensItsField() =
        runComposeUiTest {
            showOpenWall()

            scrollClearOfTheControls(onNodeWithText("Wall height")).performClick()
            waitForIdle()

            assertEquals(listOf<Dimension>(Dimension.WallHeight), opened)
        }

    @Test
    fun touchingARowHighlightsItsGripOnTheWall() =
        runComposeUiTest {
            showOpenWall()
            val grip = onNode(hasTestTag(GRIP) and hasContentDescription("Wall width"))
            grip.assertIsNotSelected()

            val row = onNodeWithText("Wall width").performScrollTo()
            row.performTouchInput { down(centerLeft) }
            waitForIdle()
            grip.assertIsSelected()

            row.performTouchInput { up() }
            waitForIdle()
            grip.assertIsNotSelected()
        }

    private fun Ui.showOpenWall(): WallEditorViewModel {
        val viewModel = WallEditorViewModel(SampleDesigns.chairRailWall)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            back.Provide {
                DesignScreen(
                    state = state,
                    onAction = viewModel::onAction,
                    onWallSize = {},
                    onCutList = {},
                    onDimension = { opened += it },
                    onCustom = { _, _ -> },
                    modifier = Modifier.size(400.dp, 800.dp),
                    hints = InMemoryHints(Hint.DRAG),
                )
            }
        }
        waitForIdle()
        scrollClearOfTheControls(onNodeWithText("Wall")).performClick()
        waitForIdle()
        return viewModel
    }
}
