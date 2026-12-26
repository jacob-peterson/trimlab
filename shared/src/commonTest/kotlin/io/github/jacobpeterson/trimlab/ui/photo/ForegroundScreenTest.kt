package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import androidx.compose.ui.test.ComposeUiTest as Ui

@OptIn(ExperimentalTestApi::class)
class ForegroundScreenTest : ComposeUiTest() {
    private val photo = WallPhoto(ImageBitmap(300, 300).toPng(), StartingCorners)
    private var done: ByteArray? = null

    @Test
    fun aStrokeCoversWhatItPassesOver() =
        runComposeUiTest {
            show(photo)
            onNodeWithText("Done").assertIsNotEnabled()

            strokeAcross()

            finish()
            assertEquals(listOf(0f, 1f, 0f), coverDownTheMiddle())
        }

    @Test
    fun theEraserTakesBackPartOfWhatWasFound() =
        runComposeUiTest {
            show(photo.copy(foreground = everything()))
            onNodeWithText("Erase").performClick()

            strokeAcross()

            finish()
            assertEquals(listOf(1f, 0f, 1f), coverDownTheMiddle())
        }

    @Test
    fun clearTakesEverythingAwayAndUndoBringsItBack() =
        runComposeUiTest {
            show(photo.copy(foreground = everything()))

            onNodeWithText("Clear").performClick()
            strokeAcross()
            repeat(2) { onNodeWithContentDescription("Undo").performClick() }
            onNodeWithText("Done").assertIsNotEnabled()
            onNodeWithText("Clear").performClick()

            finish()
            assertEquals(listOf(0f, 0f, 0f), coverDownTheMiddle())
        }

    @Test
    fun findingAgainReplacesWhatWasThereAndCanBeUndone() =
        runComposeUiTest {
            show(photo.copy(foreground = nothing()), finder = { FoundInPhoto(everything()) })

            onNodeWithText(FIND).performClick()
            waitUntil(timeoutMillis = 5_000) {
                onAllNodes(hasText("Done") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
            }
            finish()
            assertEquals(listOf(1f, 1f, 1f), coverDownTheMiddle())

            onNodeWithContentDescription("Undo").performClick()
            onNodeWithText("Done").assertIsNotEnabled()
        }

    @Test
    fun twoFingersZoomWithoutPainting() =
        runComposeUiTest {
            show(photo)

            onNodeWithTag(PAINTED_PHOTO).performTouchInput {
                pinch(
                    start0 = center - Offset(20f, 0f),
                    end0 = center - Offset(80f, 0f),
                    start1 = center + Offset(20f, 0f),
                    end1 = center + Offset(80f, 0f),
                )
            }

            onNodeWithText("Done").assertIsNotEnabled()
        }

    @Test
    fun zoomingKeepsThePlaceBetweenTheFingersAndThePhotoOnScreen() {
        val space = Size(400f, 400f)
        val around = Offset(100f, 300f)

        val zoomed = PhotoZoom().changedBy(4f, Offset.Zero, around, space)

        assertEquals(around, zoomed.unzoomed(around))
        assertEquals(PhotoZoom(), zoomed.changedBy(0.01f, Offset(50f, 50f), around, space))
        assertEquals(Offset.Zero, zoomed.changedBy(1f, Offset(9_000f, 9_000f), around, space).offset)
    }

    private fun Ui.strokeAcross() =
        onNodeWithTag(PAINTED_PHOTO).performTouchInput {
            swipe(centerLeft + Offset(20f, 0f), centerRight - Offset(20f, 0f))
        }

    private fun Ui.finish() {
        onNodeWithText("Done").assertIsEnabled().performClick()
        waitUntil(timeoutMillis = 5_000) { done != null }
        waitForIdle()
    }

    private fun everything(): ByteArray =
        null
            .paintedOver(
                ImageBitmap(300, 300),
                listOf(PaintingStep.Stroke(Brush.PAINT, 4f, listOf(Offset(0.5f, 0.5f)))),
            ).toPng()

    private fun nothing(): ByteArray = null.paintedOver(ImageBitmap(300, 300), emptyList()).toPng()

    private fun coverDownTheMiddle(): List<Float> {
        val cover = assertNotNull(done).decodeToImageBitmap().toPixelMap()
        return listOf(0.2f, 0.5f, 0.8f).map { cover[cover.width / 2, (it * cover.height).toInt()].alpha }
    }

    private fun Ui.show(
        photo: WallPhoto,
        finder: PhotoFinder? = null,
    ) {
        val state = SampleDesigns.state()
        setContent {
            ForegroundScreen(
                state.scene,
                state.design.units,
                photo,
                onDone = { done = it },
                onCancel = {},
                modifier = Modifier.size(400.dp, 800.dp),
                finder = finder,
            )
        }
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Done")).fetchSemanticsNodes().isNotEmpty() }
    }
}
