package io.github.jacobpeterson.trimlab.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class BoxRowsSelectorTest : ComposeUiTest() {
    private val sent = mutableListOf<EditorAction>()

    @Test
    fun pickingTwoRowsAsksForThem() = runComposeUiTest {
        setContent { BoxRowsSelector(SampleDesigns.state(SampleDesigns.pictureFrameWall, SampleDesigns.pictureFrames), { sent += it }) }

        onNodeWithText("One row").assertIsSelected()
        onNodeWithText("Two rows").performClick()
        onNodeWithText("One row").performClick()

        assertEquals(listOf<EditorAction>(EditorAction.SetBoxRows(SampleDesigns.pictureFrames, 2)), sent)
    }

    @Test
    fun stackedFramesShowTwoRows() = runComposeUiTest {
        setContent { BoxRowsSelector(SampleDesigns.state(SampleDesigns.stackedFrameWall, SampleDesigns.pictureFrames), { sent += it }) }

        onNodeWithText("Two rows").assertIsSelected()
    }

    @Test
    fun onlyPictureFramesHaveRows() = runComposeUiTest {
        setContent { BoxRowsSelector(SampleDesigns.state(SampleDesigns.pictureFrameWall, SampleDesigns.chairRail), { sent += it }) }

        onNodeWithText("One row").assertDoesNotExist()
    }
}
