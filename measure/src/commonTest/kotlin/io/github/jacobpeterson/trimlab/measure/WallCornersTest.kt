package io.github.jacobpeterson.trimlab.measure

import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals

class WallCornersTest {
    private val wall =
        WallPoints(
            left = Vec3(-1.5, 1.0, -2.0),
            right = Vec3(2.1, 1.2, -2.0),
            floor = Vec3(0.3, 0.0, -2.0),
            ceiling = Vec3(-0.4, 2.5, -2.0),
            wallNormal = Vec3(0.0, 0.0, 1.0),
        )

    private fun assertCorners(
        actual: WallCorners,
        vararg expected: Vec3,
    ) = expected
        .zip(listOf(actual.topLeft, actual.topRight, actual.bottomRight, actual.bottomLeft))
        .forEach { (want, got) -> assertEquals(0.0, (want - got).length, 1e-9, "expected $want, was $got") }

    private val square =
        arrayOf(Vec3(-1.5, 2.5, -2.0), Vec3(2.1, 2.5, -2.0), Vec3(2.1, 0.0, -2.0), Vec3(-1.5, 0.0, -2.0))

    @Test
    fun theEdgesMeetTheFloorAndCeilingLines() = assertCorners(wall.corners, *square)

    @Test
    fun aNormalPointingIntoTheWallGivesTheSameCorners() =
        assertCorners(wall.copy(wallNormal = wall.wallNormal * -1.0).corners, *square)

    @Test
    fun theFloorAndCeilingCanBeTappedInEitherOrder() =
        assertCorners(wall.copy(floor = wall.ceiling, ceiling = wall.floor).corners, *square)

    @Test
    fun cornersOfALeaningWallLieOnItsFace() {
        val lean = 0.05
        val up = Vec3(0.0, cos(lean), -sin(lean))
        val leaning =
            WallPoints(
                left = Vec3(-1.0, 0.0, 0.0) + up * 0.7,
                right = Vec3(1.0, 0.0, 0.0) + up * 1.1,
                floor = Vec3(0.2, 0.0, 0.0),
                ceiling = up * 2.5,
                wallNormal = Vec3(0.0, sin(lean), cos(lean)),
            )

        assertCorners(
            leaning.corners,
            Vec3(-1.0, 0.0, 0.0) + up * 2.5,
            Vec3(1.0, 0.0, 0.0) + up * 2.5,
            Vec3(1.0, 0.0, 0.0),
            Vec3(-1.0, 0.0, 0.0),
        )
    }
}
