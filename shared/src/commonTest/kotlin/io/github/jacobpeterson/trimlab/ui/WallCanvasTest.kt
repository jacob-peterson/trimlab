package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class WallCanvasTest : ComposeUiTest() {
    private val bounds = Rect(Length.Zero, Length.Zero, Length.feetAndInches(12), Length.feetAndInches(8))

    @Test
    fun fitsWhenTheCanvasIsLargerThanItsPadding() {
        assertNotNull(fitViewport(bounds, width = 21f, height = 21f, padding = 10f))
    }

    @Test
    fun doesNotFitWhileEitherSideIsWithinThePadding() {
        assertNull(fitViewport(bounds, width = 20f, height = 400f, padding = 10f))
        assertNull(fitViewport(bounds, width = 400f, height = 20f, padding = 10f))
    }

    @Test
    fun doesNotFitAWallWithNoArea() {
        assertNull(fitViewport(Rect(Length.Zero, Length.Zero, Length.Zero, bounds.top), 400f, 400f, 10f))
    }

    @Test
    fun aCanvasSmallerThanItsPaddingDrawsNothing() = runComposeUiTest {
        setContent { WallCanvas(SampleDesigns.chairRailWall, Modifier.size(20.dp).testTag(CANVAS)) }

        onNodeWithTag(CANVAS).assertIsDisplayed()
    }

    @Test
    fun paintsTheWallInTheMiddleOfTheCanvas() = runComposeUiTest {
        setContent { WallCanvas(SampleDesigns.emptyWall, Modifier.size(300.dp, 240.dp).testTag(CANVAS)) }

        val pixels = onNodeWithTag(CANVAS).captureToImage().toPixelMap()

        assertEquals(SceneBuilder.DefaultWallColor.toColor(), pixels[pixels.width / 2, pixels.height / 2])
    }

    private companion object {
        const val CANVAS = "wall"
    }
}
