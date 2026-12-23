package io.github.jacobpeterson.trimlab.ui.canvas

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.scene.view.ScreenPoint
import io.github.jacobpeterson.trimlab.scene.view.ScreenQuad
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.color.toColor
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PhotoWallTest : ComposeUiTest() {
    private val corners =
        ScreenQuad(ScreenPoint(40f, 20f), ScreenPoint(360f, 100f), ScreenPoint(360f, 200f), ScreenPoint(40f, 280f))
    private val wallColor = WallDesign.DefaultWallColor.toColor()

    private fun magentaPhoto() =
        ImageBitmap(400, 300).also {
            Canvas(it).drawRect(0f, 0f, 400f, 300f, Paint().apply { color = Color.Magenta })
        }

    private fun pixelsOf(
        corners: ScreenQuad,
        check: (PixelMap) -> Unit,
    ) = runComposeUiTest {
        val design = SampleDesigns.emptyWall
        val photo = magentaPhoto()
        setContent {
            PhotoWall(
                SceneBuilder().build(design),
                design.units,
                photo,
                corners,
                Modifier.size(400.dp, 400.dp).testTag(PHOTO),
            )
        }

        onNodeWithTag(PHOTO).assertContentDescriptionEquals("Wall 12 feet wide by 8 feet tall, in your photo")
        check(onNodeWithTag(PHOTO).captureToImage().toPixelMap())
    }

    private fun PixelMap.atPhoto(
        x: Float,
        y: Float,
    ): Color = this[(x / 400 * width).roundToInt(), ((y + 50) / 400 * height).roundToInt()]

    @Test
    fun theWallFillsItsCornersInThePhotoAndNothingElse() =
        pixelsOf(corners) { pixels ->
            assertEquals(wallColor, pixels.atPhoto(200f, 150f))
            assertEquals(Color.Magenta, pixels.atPhoto(350f, 60f))
            assertEquals(Color.Magenta, pixels.atPhoto(350f, 240f))
            assertEquals(Color.Magenta, pixels.atPhoto(20f, 150f))
            assertEquals(Color.Magenta, pixels.atPhoto(380f, 150f))
        }

    @Test
    fun crossedCornersShowThePhotoAlone() =
        pixelsOf(corners.copy(topLeft = corners.topRight, topRight = corners.topLeft)) { pixels ->
            assertEquals(Color.Magenta, pixels.atPhoto(200f, 150f))
        }

    private companion object {
        const val PHOTO = "photo"
    }
}
