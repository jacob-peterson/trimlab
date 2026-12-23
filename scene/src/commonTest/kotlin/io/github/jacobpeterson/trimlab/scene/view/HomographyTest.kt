package io.github.jacobpeterson.trimlab.scene.view

import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomographyTest {
    private val flat = ScreenRect(20f, 10f, 420f, 310f)
    private val flatCorners =
        ScreenQuad(ScreenPoint(20f, 10f), ScreenPoint(420f, 10f), ScreenPoint(420f, 310f), ScreenPoint(20f, 310f))
    private val fromTheLeft =
        ScreenQuad(ScreenPoint(100f, 50f), ScreenPoint(700f, 180f), ScreenPoint(690f, 520f), ScreenPoint(110f, 640f))

    private fun assertNear(
        expected: ScreenPoint,
        actual: ScreenPoint,
    ) = assertTrue(
        hypot(expected.x - actual.x, expected.y - actual.y) < 0.01f,
        "expected $expected but was $actual",
    )

    private fun ScreenQuad.crossing(): ScreenPoint {
        val across = bottomRight.x - topLeft.x
        val down = bottomRight.y - topLeft.y
        val backAcross = bottomLeft.x - topRight.x
        val backDown = bottomLeft.y - topRight.y
        val along =
            ((topRight.x - topLeft.x) * backDown - (topRight.y - topLeft.y) * backAcross) /
                (across * backDown - down * backAcross)
        return ScreenPoint(topLeft.x + along * across, topLeft.y + along * down)
    }

    @Test
    fun eachCornerOfTheWallLandsOnItsCornerInThePhoto() {
        val warp = assertNotNull(Homography.between(flat, fromTheLeft))

        flatCorners.corners.zip(fromTheLeft.corners).forEach { (from, to) -> assertNear(to, warp.map(from)) }
    }

    @Test
    fun theMiddleOfTheWallIsWhereThePhotosDiagonalsCross() {
        val warp = assertNotNull(Homography.between(flat, fromTheLeft))

        assertNear(fromTheLeft.crossing(), warp.map(flatCorners.crossing()))
    }

    @Test
    fun aWallSeenStraightOnIsOnlyScaledAndMoved() {
        val straightOn = flatCorners.map { ScreenPoint(it.x * 2 + 30, it.y * 2 - 5) }
        val warp = assertNotNull(Homography.between(flat, straightOn))

        assertNear(ScreenPoint(330f, 195f), warp.map(ScreenPoint(150f, 100f)))
    }

    @Test
    fun theInverseLeadsBackToTheFlatWall() {
        val warp = assertNotNull(Homography.between(flat, fromTheLeft))
        val back = warp.inverse()

        for (x in 20..420 step 40) {
            for (y in 10..310 step 30) {
                val point = ScreenPoint(x.toFloat(), y.toFloat())
                assertNear(point, back.map(warp.map(point)))
            }
        }
    }

    @Test
    fun cornersThatCrossFoldOrMirrorTheWallHaveNoWarp() {
        val (topLeft, topRight, bottomRight, bottomLeft) = fromTheLeft
        val crossed = ScreenQuad(topRight, topLeft, bottomRight, bottomLeft)
        val folded = fromTheLeft.copy(bottomRight = ScreenPoint(200f, 200f))
        val mirrored = ScreenQuad(topRight, topLeft, bottomLeft, bottomRight)
        val flattened = fromTheLeft.copy(topRight = ScreenPoint(105f, 345f), bottomRight = ScreenPoint(105f, 345f))

        listOf(crossed, folded, mirrored, flattened).forEach { assertNull(Homography.between(flat, it)) }
    }

    @Test
    fun aWallWithNoSizeHasNoWarp() {
        assertNull(Homography.between(flat.copy(right = flat.left), fromTheLeft))
    }
}
