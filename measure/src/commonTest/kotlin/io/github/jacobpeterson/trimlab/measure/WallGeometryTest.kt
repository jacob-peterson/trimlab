package io.github.jacobpeterson.trimlab.measure

import io.github.jacobpeterson.tapeline.Length
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WallGeometryTest {
    private val facing = Vec3(0.0, 0.0, 1.0)
    private val square =
        WallPoints(
            left = Vec3(-1.5, 1.0, -2.0),
            right = Vec3(2.1, 1.2, -2.0),
            floor = Vec3(0.3, 0.0, -2.0),
            ceiling = Vec3(-0.4, 2.4384, -2.0),
            wallNormal = facing,
        )

    @Test
    fun aMetreIs320000Ticks() {
        assertEquals(Length(320_000), WallGeometry.metres(1.0))
        assertEquals(Length.feetAndInches(8), WallGeometry.metres(2.4384))
    }

    @Test
    fun widthRunsAlongTheWallAndHeightUpIt() {
        assertEquals(
            WallMeasurement(WallGeometry.metres(3.6), Length.feetAndInches(8)),
            WallGeometry.measure(square),
        )
    }

    @Test
    fun tapsInEitherOrderMeasureTheSame() {
        val swapped =
            square.copy(
                left = square.right,
                right = square.left,
                floor = square.ceiling,
                ceiling = square.floor,
            )

        assertEquals(WallGeometry.measure(square), WallGeometry.measure(swapped))
    }

    @Test
    fun aFloorOrCeilingPlaneIsNotAWall() {
        assertFailsWith<IllegalArgumentException> { WallGeometry.measure(square.copy(wallNormal = Vec3.Up)) }
    }
}
