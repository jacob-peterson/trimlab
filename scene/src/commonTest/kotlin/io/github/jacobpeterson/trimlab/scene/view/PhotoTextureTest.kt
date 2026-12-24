package io.github.jacobpeterson.trimlab.scene.view

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhotoTextureTest {
    private fun photo(gray: (x: Int) -> Int) = PhotoPixels(40, 1, IntArray(40) { gray(it) * 0x010101 })

    private fun row(brightness: (Int) -> Float) = List(10) { FloatArray(40, brightness) }

    @Test
    fun theWallsFineTextureIsKeptAndAPictureOnItIsNot() {
        val evened = photo { 200 }
        val grain =
            grainOf(
                photo {
                    if (it >= 20) {
                        60
                    } else if (it % 2 == 0) {
                        202
                    } else {
                        198
                    }
                },
                evened,
            )

        assertTrue(grain.at(1, 0) > grain.at(0, 0))
        assertEquals(grainOf(evened, evened).at(30, 0), grain.at(30, 0))
    }

    @Test
    fun aBlurredEdgeIsWiderThanASharpOne() {
        assertEquals(1f, edgeWidth(row { if (it < 20) 0.1f else 0.9f }), 0.01f)
        assertEquals(8f, edgeWidth(row { 0.1f + 0.1f * (it - 16).coerceIn(0, 8) }), 0.1f)
    }

    @Test
    fun aPhotoWithoutClearEdgesCountsAsSharp() = assertEquals(1f, edgeWidth(row { 0.5f }))
}
