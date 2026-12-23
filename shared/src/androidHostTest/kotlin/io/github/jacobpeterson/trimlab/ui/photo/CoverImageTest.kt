package io.github.jacobpeterson.trimlab.ui.photo

import android.graphics.BitmapFactory
import android.graphics.Color
import io.github.jacobpeterson.trimlab.scene.view.Cover
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

class CoverImageTest : ComposeUiTest() {
    @Test
    fun aMaskIsSolidWhereSomethingStandsInFront() {
        val cover = floatArrayOf(0f, 1f, 0f, 1f, 0.6f, 0f)

        val png = coverImage(Cover(width = 3, height = 2, cover)).toPng()

        val foreground = BitmapFactory.decodeByteArray(png, 0, png.size)
        assertEquals(3 to 2, foreground.width to foreground.height)
        cover.forEachIndexed { index, solid ->
            assertEquals(solid, Color.alpha(foreground.getPixel(index % 3, index / 3)) / 255f, 0.01f, "at $index")
        }
    }
}
