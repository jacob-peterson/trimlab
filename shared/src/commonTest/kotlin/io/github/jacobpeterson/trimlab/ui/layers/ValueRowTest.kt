package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.RecordingHaptics
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class ValueRowTest : ComposeUiTest() {
    @Test
    fun theSteppersNudgeAValueAnEighthAtATime() =
        runComposeUiTest {
            val viewModel = showFrames()

            onNodeWithContentDescription("Increase side margin").performScrollTo().performClick()
            onNodeWithContentDescription("Increase side margin").performClick()
            onNodeWithContentDescription("Decrease top margin").performScrollTo().performClick()
            waitForIdle()

            assertEquals(Length.inches(4, 1, 4), viewModel.frames().sideMargin)
            assertEquals(Length.inches(3, 7, 8), viewModel.frames().topMargin)
            onNode(hasText("Side margin") and hasText("4 1/4\"")).assertExists()
        }

    @Test
    fun aStepperStopsWhereTheValueCanGoNoFurther() =
        runComposeUiTest {
            val viewModel = showFrames()
            val eighth = Length.inches(0, 1, 8)
            viewModel.onAction(
                EditorAction.SetMeasurement(SampleDesigns.pictureFrames, Measurement.SIDE_MARGIN, eighth),
            )
            waitForIdle()

            onNodeWithContentDescription("Decrease side margin").performScrollTo().assertIsNotEnabled().performClick()

            assertEquals(Length.inches(0, 1, 8), viewModel.frames().sideMargin)
        }

    @Test
    fun draggingARowSidewaysScrubsItsValueAsOneUndoEntry() =
        runComposeUiTest {
            val viewModel = showFrames()
            val row = onNodeWithText("Gap between boxes").performScrollTo()

            row.performTouchInput {
                down(centerLeft + Offset(8f, 0f))
                moveBy(Offset(40.dp.toPx(), 0f))
                moveBy(Offset(60.dp.toPx(), 0f))
            }
            waitForIdle()
            assertEquals(Measurement.BOX_GAP, viewModel.state.value.scrubbing)
            assertFalse(viewModel.state.value.canUndo)

            row.performTouchInput { up() }
            waitForIdle()

            assertTrue(viewModel.frames().gap > PictureFrame.DefaultMargin, "the gap is ${viewModel.frames().gap}")
            viewModel.onAction(EditorAction.Undo)
            assertEquals(PictureFrame.DefaultMargin, viewModel.frames().gap)
            assertFalse(viewModel.state.value.canUndo)
        }

    @Test
    fun aNudgeLandsOnTheStepGridFirst() {
        val eighth = Length.inches(0, 1, 8)

        assertEquals(Length.inches(2, 1, 8), Length.inches(2, 1, 16).nudged(eighth, 1))
        assertEquals(Length.inches(2), Length.inches(2, 1, 16).nudged(eighth, -1))
        assertEquals(Length.inches(2, 3, 8), Length.inches(2).nudged(eighth, 3))
        assertEquals(Length.inches(2, 1, 16), Length.inches(2, 1, 16).nudged(eighth, 0))
    }

    @Test
    fun scrubbingPastWholeInchesTicksEachOne() =
        runComposeUiTest {
            val haptics = RecordingHaptics()
            val viewModel = showFrames(haptics)
            val start = viewModel.frames().gap
            val row = onNodeWithText("Gap between boxes").performScrollTo()

            row.performTouchInput {
                down(centerLeft + Offset(8f, 0f))
                repeat(20) { moveBy(Offset(6.dp.toPx(), 0f)) }
                up()
            }
            waitForIdle()

            val end = viewModel.frames().gap
            val inches = (end.ticks / Length.inches(1).ticks - start.ticks / Length.inches(1).ticks).toInt()
            assertTrue(inches >= 1, "the gap went from $start to $end")
            assertEquals(List(inches) { HapticFeedbackType.SegmentFrequentTick }, haptics.performed)
        }

    @Test
    fun aScrubTicksOnEachWholeInchItReachesAndBumpsAtTheEnds() {
        val inch = Length.inches(1)
        val range = Length.inches(0, 1, 8)..Length.inches(10)

        fun tick(
            from: Length,
            to: Length,
        ) = scrubTick(from, to, inch, range)

        assertEquals(HapticFeedbackType.SegmentFrequentTick, tick(Length.inches(2, 7, 8), Length.inches(3)))
        assertNull(tick(Length.inches(3), Length.inches(3, 1, 8)))
        assertEquals(HapticFeedbackType.SegmentFrequentTick, tick(Length.inches(3, 1, 8), Length.inches(3)))
        assertNull(tick(Length.inches(3), Length.inches(2, 7, 8)))
        assertEquals(HapticFeedbackType.SegmentFrequentTick, tick(Length.inches(2, 1, 2), Length.inches(4, 1, 2)))
        assertNull(tick(Length.inches(4, 1, 4), Length.inches(4, 1, 2)))
        assertEquals(HapticFeedbackType.GestureThresholdActivate, tick(Length.inches(9, 7, 8), Length.inches(10)))
        assertEquals(HapticFeedbackType.GestureThresholdActivate, tick(Length.inches(0, 1, 4), Length.inches(0, 1, 8)))
    }

    private fun Ui.showFrames(haptics: HapticFeedback? = null): WallEditorViewModel {
        val viewModel = WallEditorViewModel(SampleDesigns.pictureFrameWall)
        viewModel.onAction(EditorAction.Select(SampleDesigns.pictureFrames))
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalHapticFeedback provides (haptics ?: LocalHapticFeedback.current)) {
                LayerPanel(state, viewModel::onAction, Modifier.verticalScroll(rememberScrollState()))
            }
        }
        waitForIdle()
        return viewModel
    }

    private fun WallEditorViewModel.frames(): PictureFrame =
        state.value.design
            .layer(SampleDesigns.pictureFrames)
            ?.spec as PictureFrame
}
