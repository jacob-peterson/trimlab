package io.github.jacobpeterson.trimlab.measure

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class FloorWallTest {
    private val eye = Vec3(0.3, 1.4, 3.0)
    private val floor = Vec3(5.0, 0.0, 5.0)
    private val left = Vec3(-1.8, 0.0, 0.0)
    private val right = Vec3(1.7, 0.0, -0.6)
    private val foot = (left + right) * 0.5
    private val top = foot + Vec3(0.0, 2.4, 0.0)

    private fun sightlines(vararg points: Vec3) = points.map { Sightline(eye, it - eye) }

    private fun assertNear(
        expected: Vec3,
        actual: Vec3,
    ) = assertEquals(0.0, (expected - actual).length, 1e-9)

    @Test
    fun twoFloorCornersAreEnoughToMeasureTheWall() {
        val taps = sightlines(left, right, foot, top)
        val wall = assertNotNull(wallStandingOn(floor, taps))

        val fitted = assertNotNull(WallScan().fittedTo(listOf(wall), taps))

        listOf(left, right, foot, top).zip(fitted.taps).forEach { (expected, tap) -> assertNear(expected, tap) }
        assertNotNull(fitted.points)
    }

    @Test
    fun theWallFacesTheCamera() {
        listOf(sightlines(left), sightlines(left, right)).forEach { taps ->
            val wall = assertNotNull(wallStandingOn(floor, taps))

            assertEquals(true, wall.normal dot (eye - wall.center) > 0)
            assertEquals(0.0, wall.normal.y, 1e-9)
        }
    }

    @Test
    fun theFirstCornerLandsOnTheFloorBeforeTheSecondIsTapped() {
        val taps = sightlines(left)
        val wall = assertNotNull(wallStandingOn(floor, taps))

        assertNear(left, assertNotNull(WallScan().fittedTo(listOf(wall), taps)).taps.single())
    }

    @Test
    fun aTapAboveTheFloorOrTwiceInOnePlaceMakesNoWall() {
        assertNull(wallStandingOn(floor, sightlines(top)))
        assertNull(wallStandingOn(floor, sightlines(left, left)))
        assertNull(wallStandingOn(floor, emptyList()))
    }
}
