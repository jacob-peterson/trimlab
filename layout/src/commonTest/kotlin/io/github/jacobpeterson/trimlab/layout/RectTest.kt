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

    @Test
    fun betweenNoStopsIsTheWholeRect() {
        assertEquals(listOf(rect(0, 0, 144, 5)), rect(0, 0, 144, 5).between(emptyList()))
    }

    @Test
    fun betweenLeavesTheSegmentsEitherSideOfAStop() {
        assertEquals(
            listOf(rect(0, 0, 24, 5), rect(60, 0, 144, 5)),
            rect(0, 0, 144, 5).between(listOf(rect(24, 0, 60, 80))),
        )
    }

    @Test
    fun betweenDropsTheEndAStopCovers() {
        assertEquals(listOf(rect(36, 0, 144, 5)), rect(0, 0, 144, 5).between(listOf(rect(0, 0, 36, 80))))
        assertEquals(listOf(rect(0, 0, 108, 5)), rect(0, 0, 144, 5).between(listOf(rect(108, 0, 150, 80))))
    }

    @Test
    fun betweenIgnoresStopsAboveOrBelow() {
        assertEquals(listOf(rect(0, 30, 144, 33)), rect(0, 30, 144, 33).between(listOf(rect(24, 0, 60, 30))))
    }

    @Test
    fun betweenMergesOverlappingStopsInAnyOrder() {
        assertEquals(
            listOf(rect(0, 0, 10, 5), rect(50, 0, 144, 5)),
            rect(0, 0, 144, 5).between(listOf(rect(30, 0, 50, 80), rect(10, 0, 40, 80))),
        )
    }

    @Test
    fun betweenAStopOverTheWholeRectLeavesNothing() {
        assertEquals(emptyList(), rect(0, 0, 144, 5).between(listOf(rect(-1, 0, 145, 80))))
    }

    @Test
    fun minusLeavesTheRectAroundAHoleInIt() {
        assertEquals(
            listOf(rect(0, 0, 10, 8), rect(20, 0, 30, 8), rect(10, 0, 20, 4)),
            rect(0, 0, 30, 8).minus(rect(10, 4, 20, 12)),
        )
        assertEquals(listOf(rect(0, 0, 30, 8)), rect(0, 0, 30, 8).minus(rect(40, 0, 50, 8)))
    }

    @Test
    fun aBoardIsCutWhereAStopCoversItAndNotchedWhereAStopCoversPartOfIt() {
        val stops = listOf(rect(10, 4, 20, 40), rect(60, 0, 70, 8))

        assertEquals(
            listOf(rect(0, 0, 60, 8) to listOf(rect(10, 4, 20, 8)), rect(70, 0, 144, 8) to emptyList()),
            rect(0, 0, 144, 8).notchedAround(stops),
        )
    }

    @Test
    fun aroundLeavesTheWallOverAndUnderAStop() {
        assertEquals(
            listOf(rect(0, 0, 24, 96), rect(60, 0, 144, 96), rect(24, 0, 60, 30), rect(24, 70, 60, 96)),
            rect(0, 0, 144, 96).around(listOf(rect(24, 30, 60, 70))),
        )
    }

    @Test
    fun aroundLeavesTheWallBetweenStackedStops() {
        assertEquals(
            listOf(rect(0, 0, 24, 96), rect(60, 0, 144, 96), rect(24, 70, 60, 80), rect(24, 90, 60, 96)),
            rect(0, 0, 144, 96).around(listOf(rect(24, 80, 60, 90), rect(24, 0, 60, 70))),
        )
    }

    @Test
    fun aroundJoinsTheWallOverStopsThatMeet() {
        assertEquals(
            listOf(rect(100, 0, 144, 96), rect(0, 80, 100, 96)),
            rect(0, 0, 144, 96).around(listOf(rect(0, 0, 50, 80), rect(50, 0, 100, 80))),
        )
    }
}
