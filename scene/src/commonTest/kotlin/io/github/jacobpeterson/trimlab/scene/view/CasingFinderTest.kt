package io.github.jacobpeterson.trimlab.scene.view

import kotlin.test.Test
import kotlin.test.assertEquals

class CasingFinderTest {
    private val wall = ScreenQuad(ScreenPoint(0f, 0f), ScreenPoint(1f, 0f), ScreenPoint(1f, 1f), ScreenPoint(0f, 1f))
    private val doorway = WallHole(0.4, 0.0, 0.6, 0.8)

    private fun photo(casing: Int) =
        PhotoPixels(
            400,
            200,
            IntArray(400 * 200) {
                val x = it % 400
                val y = it / 400
                when {
                    x in 160..<240 && y >= 40 -> 0x604020
                    x in 160 - casing..<240 + casing && y >= 40 - casing -> 0xF8F8F8
                    else -> 0xC0B8B0 + x / 100
                }
            },
        )

    @Test
    fun theCasingAroundADoorwayIsPartOfIt() {
        val cased = doorway.withItsCasing(photo(casing = 8), wall)

        assertEquals(0.38, cased.left, 0.005)
        assertEquals(0.62, cased.right, 0.005)
        assertEquals(0.84, cased.top, 0.01)
        assertEquals(0.0, cased.bottom)
    }

    @Test
    fun aDoorwayWithoutCasingStaysAsItIs() {
        val bare = doorway.withItsCasing(photo(casing = 0), wall)

        assertEquals(doorway.left, bare.left, 0.005)
        assertEquals(doorway.right, bare.right, 0.005)
        assertEquals(doorway.top, bare.top, 0.005)
    }
}
