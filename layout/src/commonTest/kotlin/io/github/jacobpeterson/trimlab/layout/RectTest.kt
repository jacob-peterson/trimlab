package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RectTest {
    private fun rect(
        left: Long,
        bottom: Long,
        right: Long,
        top: Long,
    ) = Rect(Length.inches(left), Length.inches(bottom), Length.inches(right), Length.inches(top))

    @Test
    fun sizeComesFromTheEdges() {
        val r = rect(2, 3, 12, 8)

        assertEquals(Length.inches(10), r.width)
        assertEquals(Length.inches(5), r.height)
        assertFalse(r.isEmpty)
    }

    @Test
    fun aRectWithNoWidthOrHeightIsEmpty() {
        assertTrue(rect(4, 0, 4, 10).isEmpty)
        assertTrue(rect(0, 4, 10, 4).isEmpty)
        assertTrue(rect(5, 0, 4, 10).isEmpty)
    }

    @Test
    fun intersectKeepsTheSharedArea() {
        assertEquals(rect(5, 5, 10, 8), rect(0, 5, 10, 20).intersect(rect(5, 0, 15, 8)))
    }

    @Test
    fun rectsThatOnlyTouchDoNotIntersect() {
        assertNull(rect(0, 0, 10, 5).intersect(rect(0, 5, 10, 10)))
    }
}
