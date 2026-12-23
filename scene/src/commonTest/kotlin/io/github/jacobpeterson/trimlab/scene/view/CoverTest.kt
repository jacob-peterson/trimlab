package io.github.jacobpeterson.trimlab.scene.view

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CoverTest {
    private val rough = Cover(20, 10, FloatArray(200) { if (it % 20 >= 9) 1f else 0f })

    private fun photo(color: (x: Int) -> Int) = PhotoPixels(80, 40, IntArray(80 * 40) { color(it % 80) })

    @Test
    fun aRoughEdgeMovesToWhereThePhotoChangesColor() {
        val sharp = rough.sharpenedTo(photo { x -> if (x >= 42) 0x5A3020 else 0xD8D0C0 })

        assertEquals(80 to 40, sharp.width to sharp.height)
        for (y in 0 until 40) {
            assertEquals(0f, sharp.at(41, y), 0.01f)
            assertEquals(1f, sharp.at(42, y), 0.01f)
        }
    }

    @Test
    fun anEdgeThePhotoDoesNotShowStaysWhereItWasFound() {
        val sharp = rough.sharpenedTo(photo { 0xD8D0C0 })

        assertEquals(0f, sharp.at(27, 20), 0.01f)
        assertEquals(1f, sharp.at(44, 20), 0.01f)
        val levels = (27..44).map { sharp.at(it, 20) }
        assertTrue(levels.zipWithNext().all { (left, right) -> right >= left - 0.01f }, "$levels")
    }

    @Test
    fun awayFromEdgesNothingChanges() {
        val speckled = rough.sharpenedTo(photo { x -> if (x % 7 == 0) 0x000000 else 0xFFFFFF })

        assertEquals(0f, speckled.at(7, 20))
        assertEquals(1f, speckled.at(70, 20))
    }
}
