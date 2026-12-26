package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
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
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.PhotoPoint
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.LocalPictureDispatcher
import kotlinx.coroutines.Dispatchers
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PhotoWallTest : ComposeUiTest() {
    private val corners =
        PhotoCorners(
            PhotoPoint(0.1, 20.0 / 300),
            PhotoPoint(0.9, 100.0 / 300),
            PhotoPoint(0.9, 200.0 / 300),
            PhotoPoint(0.1, 280.0 / 300),
        )
    private val boarded =
        SampleDesigns.shiplapWall.copy(
            layers = SampleDesigns.shiplapWall.layers.map { it.copy(finish = Finish.Painted(Rgb(0xFF0000))) },
        )

    private fun photoOf(color: Color) =
        ImageBitmap(400, 300).also {
            Canvas(it).drawRect(0f, 0f, 400f, 300f, Paint().apply { this.color = color })
        }

    private fun pixelsOf(
        corners: PhotoCorners,
        photoColor: Color = Color.White,
        design: WallDesign = boarded,
        foreground: ImageBitmap? = null,
        check: (PixelMap) -> Unit,
    ) = runComposeUiTest {
        val photo = photoOf(photoColor)
        setContent {
            CompositionLocalProvider(LocalPictureDispatcher provides Dispatchers.Unconfined) {
                PhotoWall(
                    SceneBuilder().build(design),
                    design.units,
                    photo,
                    corners,
                    Modifier.size(400.dp, 400.dp).testTag(PHOTO),
                    foreground,
                )
            }
        }
        waitForIdle()

        onNodeWithTag(PHOTO).assertContentDescriptionEquals("Wall 12 feet wide by 8 feet tall, in your photo")
        check(onNodeWithTag(PHOTO).captureToImage().toPixelMap())
    }

    private fun PixelMap.atPhoto(
        x: Float,
        y: Float,
    ): Color = this[(x / 400 * width).roundToInt(), ((y + 50) / 400 * height).roundToInt()]

    @Test
    fun aDrawnWallIsSharedInItsOwnShape() {
        val picture = wallPicture(SceneBuilder().build(SampleDesigns.shiplapWall))

        assertEquals(2400, picture.width)
        assertTrue(picture.height in 1500..1700, "${picture.height}")
        assertEquals(Color.White, picture.toPixelMap()[0, 0])
    }

    @Test
    fun theBoardsFillTheCornersInThePhotoAndNothingElse() =
        pixelsOf(corners) { pixels ->
            assertBoard(pixels.atPhoto(200f, 150f))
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
    fun aWallSwitchedOffIsLeftToThePhoto() =
        pixelsOf(
            corners,
            photoColor = dim,
            design = SampleDesigns.chairRailWall.copy(wallOverPhoto = false),
        ) { pixels ->
            assertEquals(dim.red, pixels.atPhoto(200f, 100f).red, 0.01f)
            assertEquals(dim.blue, pixels.atPhoto(200f, 100f).blue, 0.01f)
        }

    @Test
    fun theBoardsGoBehindWhatStandsInFront() =
        pixelsOf(corners, foreground = couch()) { pixels ->
            assertBoard(pixels.atPhoto(200f, 130f))
            assertEquals(Color.White, pixels.atPhoto(200f, 180f))
            assertBoard(pixels.atPhoto(320f, 180f))
        }

    @Test
    fun aDimPhotoDimsTheTrim() {
        var lit = Color.Unspecified
        pixelsOf(corners) { lit = it.atPhoto(200f, 150f) }
        pixelsOf(corners, photoColor = dim) { pixels ->
            assertEquals(lit.red * 0.9f, pixels.atPhoto(200f, 150f).red, 0.02f)
        }
    }

    @Test
    fun theSharedPhotoIsFullSizeWithTheTrimInIt() {
        val scene = SceneBuilder().build(boarded)

        val jpeg = photoWithTrim(scene, photoOf(Color.White), corners).toJpeg()

        val shared = jpeg.decodeToImageBitmap()
        assertEquals(400 to 300, shared.width to shared.height)
        val pixels = shared.toPixelMap()
        assertBoard(pixels[200, 150])
        assertEquals(1f, pixels[20, 150].blue, 0.03f)
    }

    @Test
    fun theSharedPhotoKeepsWhatStandsInFront() {
        val shared = photoWithTrim(SceneBuilder().build(boarded), photoOf(Color.White), corners, couch()).toPixelMap()

        assertBoard(shared[200, 130])
        assertEquals(Color.White, shared[200, 180])
    }

    private fun couch() =
        ImageBitmap(200, 150).also {
            Canvas(it).drawRect(50f, 75f, 150f, 150f, Paint().apply { color = Color.Black })
        }

    private fun assertBoard(color: Color) {
        assertTrue(color.red > 0.4f && color.blue < 0.3f, "not a board: $color")
    }

    private companion object {
        val dim = Color(0.72f, 0.72f, 0.72f)
        const val PHOTO = "photo"
    }
}
