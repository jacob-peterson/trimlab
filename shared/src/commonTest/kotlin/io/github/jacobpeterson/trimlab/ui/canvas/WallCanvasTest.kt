package io.github.jacobpeterson.trimlab.ui.canvas

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.color.toColor
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class WallCanvasTest : ComposeUiTest() {
    @Test
    fun aCanvasSmallerThanItsPaddingDrawsNothing() =
        runComposeUiTest {
            setContent { WallCanvas(SampleDesigns.chairRailWall, Modifier.size(20.dp).testTag(CANVAS)) }

            onNodeWithTag(CANVAS).assertIsDisplayed()
        }

    @Test
    fun paintsTheWallInTheMiddleOfTheCanvas() =
        runComposeUiTest {
            setContent { WallCanvas(SampleDesigns.emptyWall, Modifier.size(300.dp, 240.dp).testTag(CANVAS)) }

            val pixels = onNodeWithTag(CANVAS).captureToImage().toPixelMap()

            assertEquals(WallDesign.DefaultWallColor.toColor(), pixels[pixels.width / 2, pixels.height / 2])
        }

    @Test
    fun readsTheWallSizeAloud() =
        runComposeUiTest {
            setContent { WallCanvas(SampleDesigns.chairRailWall, Modifier.size(300.dp, 240.dp).testTag(CANVAS)) }

            onNodeWithTag(CANVAS).assertContentDescriptionEquals("Wall 12 feet wide by 8 feet tall")
        }

    @Test
    fun readsAMetricWallInMillimetres() =
        runComposeUiTest {
            val metric = SampleDesigns.emptyWall.copy(units = UnitSystem.METRIC)
            setContent { WallCanvas(metric, Modifier.size(300.dp, 240.dp).testTag(CANVAS)) }

            onNodeWithTag(CANVAS).assertContentDescriptionEquals("Wall 3658 millimetres wide by 2438 millimetres tall")
        }

    private companion object {
        const val CANVAS = "wall"
    }
}
