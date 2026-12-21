package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class BoxRowsStepperTest : ComposeUiTest() {
    private val sent = mutableListOf<EditorAction>()

    @Test
    fun oneRowCanOnlyGrow() =
        runComposeUiTest {
            setContent {
                BoxRowsStepper(SampleDesigns.state(SampleDesigns.pictureFrameWall, SampleDesigns.pictureFrames), {
                    sent +=
                        it
                })
            }

            onNodeWithText("1").assertExists()
            onNodeWithContentDescription("Fewer rows").assertIsNotEnabled()
            onNodeWithContentDescription("More rows").performClick()

            assertEquals(listOf<EditorAction>(EditorAction.SetBoxRows(SampleDesigns.pictureFrames, 2)), sent)
        }

    @Test
    fun theStepperStopsAtTheMostRowsThatFit() =
        runComposeUiTest {
            setContent {
                BoxRowsStepper(SampleDesigns.state(SampleDesigns.stackedFrameWall, SampleDesigns.pictureFrames), {
                    sent +=
                        it
                })
            }

            onNodeWithText("2").assertExists()
            onNodeWithContentDescription("More rows").assertIsNotEnabled()
            onNodeWithContentDescription("Fewer rows").assertIsEnabled().performClick()

            assertEquals(listOf<EditorAction>(EditorAction.SetBoxRows(SampleDesigns.pictureFrames, 1)), sent)
        }

    @Test
    fun onlyPictureFramesHaveRows() =
        runComposeUiTest {
            setContent {
                BoxRowsStepper(SampleDesigns.state(SampleDesigns.pictureFrameWall, SampleDesigns.chairRail), {
                    sent +=
                        it
                })
            }

            onNodeWithText("Rows").assertDoesNotExist()
        }
}
