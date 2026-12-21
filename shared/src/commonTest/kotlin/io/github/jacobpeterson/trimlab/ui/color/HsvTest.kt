package io.github.jacobpeterson.trimlab.ui.color

import io.github.jacobpeterson.trimlab.model.Rgb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HsvTest {
    @Test
    fun primariesSitAThirdOfATurnApart() {
        assertEquals(Hsv(0f, 1f, 1f), Rgb(0xFF0000).toHsv())
        assertEquals(Hsv(120f, 1f, 1f), Rgb(0x00FF00).toHsv())
        assertEquals(Hsv(240f, 1f, 1f), Rgb(0x0000FF).toHsv())
    }

    @Test
    fun greysHaveNoSaturation() {
        assertEquals(Hsv(0f, 0f, 0f), Rgb(0x000000).toHsv())
        assertEquals(Hsv(0f, 0f, 1f), Rgb(0xFFFFFF).toHsv())
    }

    @Test
    fun everyColourSurvivesTheRoundTrip() {
        for (hex in 0..0xFFFFFF step 0x00A3B7) {
            assertEquals(Rgb(hex), Rgb(hex).toHsv().toRgb(), Rgb(hex).hexText)
        }
    }

    @Test
    fun aFullTurnIsRedAgain() {
        assertEquals(Rgb(0xFF0000), Hsv(360f, 1f, 1f).toRgb())
    }

    @Test
    fun hexIsWrittenAndReadWithOrWithoutTheHash() {
        assertEquals("#0A0B0C", Rgb(0x0A0B0C).hexText)
        assertEquals(Rgb(0xB7C4A8), parseHex("#b7c4a8"))
        assertEquals(Rgb(0xB7C4A8), parseHex(" B7C4A8 "))
        assertNull(parseHex("#B7C4A"))
        assertNull(parseHex("#B7C4AG"))
    }
}
