package io.github.jacobpeterson.trimlab.measure

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WallScanTest {
    private val normal = Vec3(0.0, 0.0, 1.0)
    private val left = Vec3(-1.0, 1.0, 0.0)
    private val right = Vec3(1.0, 1.0, 0.0)
    private val floor = Vec3(0.0, 0.0, 0.0)
    private val ceiling = Vec3(0.0, 2.4, 0.0)
    private val corners =
        listOf(Vec3(-0.4, 2.0, 0.0), Vec3(0.4, 2.0, 0.0), Vec3(0.4, 0.0, 0.0), Vec3(-0.4, 0.0, 0.0))

    private val wall =
        WallScan()
            .startWall(left, normal)
            .tap(right)
            .tap(floor)
            .tap(ceiling)
    private val withDoor = corners.fold(wall.addOpening(), WallScan::tap)

    @Test
    fun theEdgesComeFirstThenTheFloorAndCeiling() {
        val steps = listOf(right, floor, ceiling).runningFold(WallScan().startWall(left, normal), WallScan::tap)

        assertEquals(WallTap.LEFT, WallScan().next)
        assertEquals(listOf(WallTap.RIGHT, WallTap.FLOOR, WallTap.CEILING, null), steps.map { it.next })
        assertEquals(listOf(WallTap.FLOOR), WallTap.entries.filterNot { it.onWall })
    }

    @Test
    fun fourTapsMakeTheWallsPoints() {
        assertEquals(WallPoints(left, right, floor, ceiling, normal), wall.points)
        assertNull(wall.undo().points)
        assertEquals(listOf(left to right, floor to ceiling), wall.lines)
    }

    @Test
    fun aFinishedScanIgnoresTapsUntilAnOpeningIsAdded() {
        assertEquals(wall, wall.tap(corners[0]))
        assertEquals(OpeningTap.TOP_LEFT, wall.addOpening().next)
    }

    @Test
    fun anOpeningWaitsForTheWall() {
        val started = WallScan().startWall(left, normal)

        assertFalse(started.canAddOpening)
        assertEquals(started, started.addOpening())
    }

    @Test
    fun fourCornersMakeAnOpeningOutlinedOnTheWall() {
        assertEquals(listOf(OpeningPoints(corners)), withDoor.points?.openings)
        assertEquals(wall.lines + (corners + corners.first()).zipWithNext(), withDoor.lines)
        assertTrue(withDoor.canAddOpening)
    }

    @Test
    fun anUnfinishedOpeningHoldsTheScanOpen() {
        val steps = corners.take(3).runningFold(wall.addOpening(), WallScan::tap)

        assertEquals(OpeningTap.entries, steps.map { it.next })
        assertTrue(steps.all { it.points == null && !it.canAddOpening })
    }

    @Test
    fun asManyOpeningsAsYouLike() {
        val two = corners.fold(withDoor.addOpening(), WallScan::tap)

        assertEquals(2, two.points?.openings?.size)
    }

    @Test
    fun undoStepsBackThroughAnOpeningAndOutOfIt() {
        val steps = generateSequence(withDoor.addOpening()) { it.undo() }.take(7).map { it.next }.toList()

        assertEquals(
            listOf(
                OpeningTap.TOP_LEFT,
                null,
                OpeningTap.BOTTOM_LEFT,
                OpeningTap.BOTTOM_RIGHT,
                OpeningTap.TOP_RIGHT,
                OpeningTap.TOP_LEFT,
                null,
            ),
            steps,
        )
    }

    @Test
    fun undoGoesAllTheWayBackToTheStart() {
        val start = generateSequence(wall) { it.undo() }.first { !it.canUndo }

        assertEquals(WallTap.LEFT, start.next)
        assertEquals(emptyList(), start.taps)
    }

    @Test
    fun aRayMeetsTheWallsPlaneAnywhereOnIt() {
        val point = assertNotNull(wall.onWall(Vec3(0.0, 1.0, 2.0), Vec3(3.0, 1.0, -2.0)))

        assertEquals(3.0, point.x, 1e-9)
        assertEquals(2.0, point.y, 1e-9)
        assertEquals(0.0, point.z, 1e-9)
    }

    @Test
    fun aRayAwayFromTheWallOrAlongItMissesIt() {
        assertNull(wall.onWall(Vec3(0.0, 1.0, 2.0), Vec3(0.0, 0.0, 1.0)))
        assertNull(wall.onWall(Vec3(0.0, 1.0, 2.0), Vec3(1.0, 0.0, 0.0)))
        assertNull(WallScan().onWall(Vec3(0.0, 1.0, 2.0), Vec3(0.0, 0.0, -1.0)))
    }
}
