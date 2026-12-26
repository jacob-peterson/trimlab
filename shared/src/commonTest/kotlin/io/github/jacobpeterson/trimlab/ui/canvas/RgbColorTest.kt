package io.github.jacobpeterson.trimlab.ui.canvas

import androidx.compose.ui.graphics.Color
import io.github.jacobpeterson.trimlab.model.Rgb
import kotlin.test.Test
import kotlin.test.assertEquals

class RgbColorTest {
    @Test
    fun convertsToAnOpaqueComposeColor() {
        assertEquals(Color(red = 0xF5, green = 0xF1, blue = 0xE8), Rgb(0xF5F1E8).toColor())
    }

    @Test
    fun blackIsOpaque() {
        assertEquals(Color.Black, Rgb(0x000000).toColor())
    }

    @Test
    fun ignoresTheTopByte() {
        assertEquals(Color.White, Rgb(0x12FFFFFF).toColor())
    }
}
