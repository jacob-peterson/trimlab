package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.measure.PhotoCorners
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class CornersScreenTest : ComposeUiTest() {
    private var done: PhotoCorners? = null

    @Test
    fun aDraggedCornerIsMagnifiedAndMovesAlone() =
        runComposeUiTest {
            show()
            onNodeWithTag(LOUPE).assertDoesNotExist()

            onNodeWithContentDescription("Bottom right corner").performTouchInput {
                down(center)
                moveBy(Offset(-60f, -80f))
                moveBy(Offset(-10f, -10f))
            }
            onNodeWithTag(LOUPE).assertExists()
            onNodeWithContentDescription("Bottom right corner").performTouchInput { up() }
            onNodeWithTag(LOUPE).assertDoesNotExist()
            onNodeWithText("Done").performClick()

            val moved = assertNotNull(done)
            assertEquals(SamplePhoto.corners.copy(bottomRight = moved.bottomRight), moved)
            assertTrue(moved.bottomRight.across < SamplePhoto.corners.bottomRight.across)
            assertTrue(moved.bottomRight.down < SamplePhoto.corners.bottomRight.down)
        }

    @Test
    fun crossedCornersCannotBeUsed() =
        runComposeUiTest {
            show()
            onNodeWithText("Done").assertIsEnabled()

            repeat(85) { onNodeWithContentDescription("Top left corner").nudge("Move right") }
            onNodeWithText("Done").assertIsNotEnabled()

            repeat(85) { onNodeWithContentDescription("Top left corner").nudge("Move left") }
            onNodeWithText("Done").assertIsEnabled()
        }

    @Test
    fun aCornerStaysOnThePhoto() {
        val pushed = SamplePhoto.corners.moved(PhotoCorner.TOP_RIGHT, across = 3.0, down = -3.0)

        assertEquals(1.0, pushed.topRight.across)
        assertEquals(0.0, pushed.topRight.down)
    }

    private fun Ui.show() {
        val state = SampleDesigns.state()
        setContent {
            CornersScreen(
                state.scene,
                state.design.units,
                SamplePhoto.photo,
                onDone = { done = it },
                onCancel = {},
                modifier = Modifier.size(400.dp, 800.dp),
            )
        }
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Done")).fetchSemanticsNodes().isNotEmpty() }
    }
}

internal fun SemanticsNodeInteraction.nudge(label: String) {
    val actions = fetchSemanticsNode().config[SemanticsActions.CustomActions]
    assertTrue(actions.first { it.label == label }.action())
}
