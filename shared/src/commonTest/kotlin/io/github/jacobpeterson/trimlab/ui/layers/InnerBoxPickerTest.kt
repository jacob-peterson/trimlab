package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class InnerBoxPickerTest : ComposeUiTest() {
    private val viewModel = WallEditorViewModel(SampleDesigns.pictureFrameWall)

    private val innerBoxGap: Length?
        get() =
            (
                viewModel.state.value.design
                    .layer(SampleDesigns.pictureFrames)
                    ?.spec as PictureFrame
            ).innerBoxGap

    @Test
    fun doubleAddsAnInnerBoxAndSingleTakesItAway() =
        runComposeUiTest {
            viewModel.onAction(EditorAction.Select(SampleDesigns.pictureFrames))
            setContent {
                val state by viewModel.state.collectAsState()
                InnerBoxPicker(state, viewModel::onAction)
            }
            onNodeWithText("Single").assertIsSelected()

            onNodeWithText("Double").performClick()
            waitForIdle()
            assertEquals(Length.inches(2), innerBoxGap)

            onNodeWithText("Single").performClick()
            waitForIdle()
            assertNull(innerBoxGap)
        }
}
