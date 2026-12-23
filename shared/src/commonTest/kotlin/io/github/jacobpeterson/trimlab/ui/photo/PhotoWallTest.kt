package io.github.jacobpeterson.trimlab.ui.photo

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
import io.github.jacobpeterson.trimlab.measure.PhotoCorners
import io.github.jacobpeterson.trimlab.measure.PhotoPoint
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.color.toColor
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PhotoWallTest : ComposeUiTest() {
    private val corners =
        PhotoCorners(
            PhotoPoint(0.1, 20.0 / 300),
            PhotoPoint(0.9, 100.0 / 300),
            PhotoPoint(0.9, 200.0 / 300),
            PhotoPoint(0.1, 280.0 / 300),
        )
    private val wallColor = WallDesign.DefaultWallColor.toColor()

    private fun photoOf(color: Color) =
        ImageBitmap(400, 300).also {
            Canvas(it).drawRect(0f, 0f, 400f, 300f, Paint().apply { this.color = color })
        }

    private fun pixelsOf(
        corners: PhotoCorners,
        photoColor: Color = Color.White,
        check: (PixelMap) -> Unit,
    ) = runComposeUiTest {
        val design = SampleDesigns.emptyWall
        val photo = photoOf(photoColor)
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
            assertEquals(Color.White, pixels.atPhoto(350f, 60f))
            assertEquals(Color.White, pixels.atPhoto(350f, 240f))
            assertEquals(Color.White, pixels.atPhoto(20f, 150f))
            assertEquals(Color.White, pixels.atPhoto(380f, 150f))
        }

    @Test
    fun crossedCornersShowThePhotoAlone() =
        pixelsOf(corners.copy(topLeft = corners.topRight, topRight = corners.topLeft)) { pixels ->
            assertEquals(Color.White, pixels.atPhoto(200f, 150f))
        }

    @Test
    fun aDimPhotoDimsTheWall() =
        pixelsOf(corners, photoColor = Color(0.72f, 0.72f, 0.72f)) { pixels ->
            val shown = pixels.atPhoto(200f, 150f)
            assertEquals(wallColor.red * 0.8f, shown.red, 0.02f)
            assertEquals(wallColor.blue * 0.8f, shown.blue, 0.02f)
        }

    @Test
    fun theSharedPhotoIsFullSizeWithTheTrimInIt() {
        val scene = SceneBuilder().build(SampleDesigns.emptyWall)

        val jpeg = photoWithTrim(scene, photoOf(Color.White), corners).toJpeg()

        val shared = jpeg.decodeToImageBitmap()
        assertEquals(400 to 300, shared.width to shared.height)
        val pixels = shared.toPixelMap()
        assertEquals(wallColor.blue, pixels[200, 150].blue, 0.03f)
        assertEquals(1f, pixels[20, 150].blue, 0.03f)
    }

    private companion object {
        const val PHOTO = "photo"
    }
}
