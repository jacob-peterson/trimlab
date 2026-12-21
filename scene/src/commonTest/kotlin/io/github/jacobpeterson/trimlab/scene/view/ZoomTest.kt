package io.github.jacobpeterson.trimlab.scene.view

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.scene.Point
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ZoomTest {
    private val wall = rect(0, 0, 144, 96)

    @Test
    fun focusingOnTheBaseboardShowsTheFloorEndOfTheWall() {
        assertEquals(rect(62, 0, 82, 15), wall.focusedOn(rect(0, 0, 144, 4), Length.inches(20), Length.inches(15)))
    }

    @Test
    fun focusingOnTheCrownShowsTheCeilingEndOfTheWall() {
        assertEquals(rect(62, 81, 82, 96), wall.focusedOn(rect(0, 92, 144, 96), Length.inches(20), Length.inches(15)))
    }

    @Test
    fun aFocusBiggerThanTheWallShowsAllOfIt() {
        assertEquals(wall, wall.focusedOn(rect(0, 0, 144, 4), Length.inches(200), Length.inches(150)))
    }

    @Test
    fun zoomingKeepsThePointUnderTheFingersStill() {
        assertEquals(rect(36, 24, 108, 72), wall.zoomedBy(2.0, Point(Length.inches(72), Length.inches(48))))
        assertEquals(rect(0, 0, 72, 48), wall.zoomedBy(2.0, Point(Length.Zero, Length.Zero)))
    }

    @Test
    fun aFrameIsKeptOnTheWall() {
        assertEquals(rect(124, 0, 144, 15), rect(130, -5, 150, 10).keptInside(wall))
        assertEquals(rect(0, 0, 144, 15), rect(-10, 0, 200, 15).keptInside(wall))
    }

    @Test
    fun shiftingMovesEveryEdge() {
        assertEquals(rect(5, -2, 25, 13), rect(0, 0, 20, 15).shiftedBy(Length.inches(5), Length.inches(-2)))
    }

    @Test
    fun aFrameCoversAnotherAtLeastAsBigEachWay() {
        assertTrue(wall.covers(rect(10, 10, 20, 20)))
        assertTrue(wall.covers(wall))
        assertFalse(rect(0, 0, 200, 20).covers(wall))
    }

    private fun rect(
        left: Int,
        bottom: Int,
        right: Int,
        top: Int,
    ) = Rect(
        Length.inches(left.toLong()),
        Length.inches(bottom.toLong()),
        Length.inches(right.toLong()),
        Length.inches(top.toLong()),
    )
}
