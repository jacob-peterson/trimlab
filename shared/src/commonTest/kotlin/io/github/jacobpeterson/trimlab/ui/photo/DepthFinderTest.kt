package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.scene.view.DepthMap
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class DepthFinderTest : ComposeUiTest() {
    @Test
    fun aPhotoIsMeasuredOnceUntilAnotherOneIsSearched() =
        runComposeUiTest {
            setContent {}
            var measured = 0
            val finder =
                DepthFinder {
                    measured++
                    DepthMap(WIDTH, HEIGHT, FloatArray(WIDTH * HEIGHT) { 0.3f + it % WIDTH / 1_000f })
                }
            val photo = WallPhoto(ImageBitmap(WIDTH, HEIGHT).toPng(), StartingCorners)

            finder.find(photo)
            finder.find(photo.copy(corners = SamplePhoto.corners))
            assertEquals(1, measured)

            finder.find(WallPhoto(photo.image.copyOf(), StartingCorners))
            assertEquals(2, measured)
        }

    private companion object {
        const val WIDTH = 40
        const val HEIGHT = 30
    }
}
