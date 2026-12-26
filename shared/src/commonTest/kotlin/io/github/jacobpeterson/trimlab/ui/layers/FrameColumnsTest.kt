package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.WideColumn
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class FrameColumnsTest : io.github.jacobpeterson.trimlab.ui.ComposeUiTest() {
    private val viewModel = WallEditorViewModel(SampleDesigns.pictureFrameWall)

    private val frame: PictureFrame
        get() =
            viewModel.state.value.design
                .layer(SampleDesigns.pictureFrames)
                ?.spec as PictureFrame

    private fun ComposeUiTest.show() {
        viewModel.onAction(EditorAction.Select(SampleDesigns.pictureFrames))
        setContent {
            val state by viewModel.state.collectAsState()
            FrameColumns(state, viewModel::onAction)
        }
    }

    @Test
    fun pickingAColumnMakesItHalfAsWideAgainAndNoneMakesThemEven() =
        runComposeUiTest {
            show()
            onNodeWithText("None").assertIsSelected()

            onNodeWithContentDescription("Column 2").performClick()
            waitForIdle()
            onNodeWithContentDescription("Column 2").assertIsSelected()
            assertEquals(WideColumn(1, Length.inches(46, 1, 2)), frame.wideColumn)

            onNodeWithText("None").performClick()
            waitForIdle()
            assertNull(frame.wideColumn)
        }

    @Test
    fun theColumnsCanBeCountedUpAndDown() =
        runComposeUiTest {
            show()

            onNodeWithContentDescription("More columns").performClick()
            waitForIdle()
            assertEquals(5, frame.boxCount)
            onNodeWithContentDescription("Column 5").assertExists()
        }
}
