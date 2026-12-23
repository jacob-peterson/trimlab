package io.github.jacobpeterson.trimlab.measure

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class WallFitTest {
    private val eye = Vec3(0.0, 1.2, 2.0)
    private val edges = listOf(Vec3(-1.5, 1.2, 0.0), Vec3(1.5, 1.2, 0.0), Vec3(0.0, 0.0, 0.0), Vec3(0.0, 2.4, 0.0))
    private val sightlines = edges.map { Sightline(eye, it - eye) }
    private val wall = WallPatch(Vec3(0.0, 1.2, 0.0), Vec3(0.0, 0.0, 1.0), Vec3(1.0, 0.0, 0.0), 1.0, 1.0)
    private val sideWall = WallPatch(Vec3(-1.6, 1.2, 1.0), Vec3(1.0, 0.0, 0.0), Vec3(0.0, 0.0, 1.0), 2.0, 2.4)

    private fun assertNear(
        expected: Vec3,
        actual: Vec3,
    ) = assertEquals(0.0, (expected - actual).length, 1e-9)

    @Test
    fun tapsPastTheFoundPatchLandOnTheWall() {
        val fitted = assertNotNull(WallScan().fittedTo(listOf(wall), sightlines))

        edges.zip(fitted.taps).forEach { (edge, tap) -> assertNear(edge, tap) }
        assertNotNull(fitted.points)
    }

    @Test
    fun theWallThatHoldsEveryTapBeatsTheOneBesideIt() {
        val fitted = assertNotNull(WallScan().fittedTo(listOf(sideWall, wall), sightlines.take(2)))

        assertEquals(wall.normal, fitted.wallNormal)
    }

    @Test
    fun aDoorSetBackFromTheWallDoesNotBecomeTheWall() {
        val found = wall.copy(width = 2.0, height = 1.4)
        val door = WallPatch(Vec3(1.0, 1.0, -0.1), wall.normal, wall.across, 1.0, 2.0)
        val corners = listOf(Vec3(0.5, 2.0, 0.0), Vec3(1.5, 2.0, 0.0), Vec3(1.5, 0.0, 0.0), Vec3(0.5, 0.0, 0.0))
        val taps = sightlines + corners.map { Sightline(eye, it - eye) }

        val fitted = assertNotNull(WallScan().fittedTo(listOf(door, found), taps))

        (edges + corners).zip(fitted.taps).forEach { (expected, tap) -> assertNear(expected, tap) }
    }

    @Test
    fun tapsMoveWithTheWallAsItIsRefined() {
        val further = wall.copy(center = Vec3(0.0, 1.2, -2.0))
        val scan = assertNotNull(WallScan().fittedTo(listOf(wall), sightlines))

        val refined = assertNotNull(scan.fittedTo(listOf(further), sightlines))

        assertNear(Vec3(-3.0, 1.2, -2.0), refined.taps.first())
    }

    @Test
    fun aStartedOpeningSurvivesARefit() {
        val scan = assertNotNull(WallScan().fittedTo(listOf(wall), sightlines)).addOpening()

        assertEquals(OpeningTap.TOP_LEFT, scan.fittedTo(listOf(wall), sightlines)?.next)
    }

    @Test
    fun aFirstCornerTapEndsTheWaitForAnOpening() {
        val corner = Vec3(-0.4, 2.0, 0.0)
        val scan = assertNotNull(WallScan().fittedTo(listOf(wall), sightlines)).addOpening().tap(corner)

        val refitted = scan.fittedTo(listOf(wall), sightlines + Sightline(eye, corner - eye))

        assertEquals(OpeningTap.TOP_RIGHT, refitted?.next)
        assertEquals(
            WallTap.CEILING,
            refitted
                ?.undo()
                ?.undo()
                ?.undo()
                ?.next,
        )
    }

    @Test
    fun noWallInSightFitsNothing() {
        assertNull(WallScan().fittedTo(emptyList(), sightlines))
        assertNull(WallScan().fittedTo(listOf(wall), listOf(Sightline(eye, Vec3(0.0, 0.0, 1.0)))))
    }
}
