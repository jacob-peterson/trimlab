package io.github.jacobpeterson.trimlab.ui.photo

import android.graphics.Bitmap
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DepthModelTest : ComposeUiTest() {
    @Test
    fun theModelGetsEachColorOfThePhotoInTurn() {
        val photo =
            Bitmap.createBitmap(
                intArrayOf(0xFFFF0000.toInt(), 0xFF00FF00.toInt()),
                2,
                1,
                Bitmap.Config.ARGB_8888,
            )

        val input = photo.toModelInput()

        val levels = List(input.remaining()) { input.get(it) }
        val expected = listOf(2.249f, -2.118f, -2.036f, 2.429f, -1.804f, -1.804f)
        assertEquals(expected.size, levels.size)
        expected.zip(levels).forEach { (wanted, level) -> assertEquals(wanted, level, 0.001f) }
    }
}
