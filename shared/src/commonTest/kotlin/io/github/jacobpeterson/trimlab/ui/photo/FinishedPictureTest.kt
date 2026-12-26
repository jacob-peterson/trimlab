package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.LocalPictureDispatcher
import io.github.jacobpeterson.trimlab.ui.design.EditablePhoto
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class FinishedPictureTest : ComposeUiTest() {
    private class CountingDispatcher : CoroutineDispatcher() {
        var jobs = 0

        override fun dispatch(
            context: CoroutineContext,
            block: Runnable,
        ) {
            jobs++
            block.run()
        }
    }

    @Test
    fun aPictureIsPaintedOnceTrimSettlesAndNotWhileItMovesOrThePhotoShrinks() =
        runComposeUiTest {
            val painter = CountingDispatcher()
            val photo = ImageBitmap(400, 300)
            val design = SampleDesigns.chairRailWall
            var state by mutableStateOf(SampleDesigns.state(design))
            var height by mutableStateOf(225.dp)
            setContent {
                CompositionLocalProvider(LocalPictureDispatcher provides painter) {
                    EditablePhoto(state, {}, photo, StartingCorners, Modifier.width(300.dp).height(height))
                }
            }
            letTimePass()
            assertEquals(READING_THE_PHOTO + 1, painter.jobs)

            height = 215.dp
            letTimePass()
            assertEquals(READING_THE_PHOTO + 1, painter.jobs)

            val rail = HandleId.Of(SampleDesigns.chairRail, Measurement.RAIL_CENTER_HEIGHT)
            for (inches in 33L..36L) {
                state = SampleDesigns.dragging(design, rail, Length.inches(inches))
                letTimePass()
            }
            assertEquals(READING_THE_PHOTO + 1, painter.jobs)

            state = SampleDesigns.state(state.design)
            letTimePass()
            assertEquals(READING_THE_PHOTO + 2, painter.jobs)
        }

    private fun Ui.letTimePass() {
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
    }

    private companion object {
        const val READING_THE_PHOTO = 2
    }
}
