package io.github.jacobpeterson.trimlab.measure

import io.github.jacobpeterson.tapeline.Length
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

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
    fun aWallFacingAnyWayMeasuresTheSame() {
        listOf(0.3, 1.0, 2.5, -2.0).forEach { angle ->
            val turned = square.map { it.turnedAboutUp(angle) }

            assertClose(WallGeometry.measure(square), WallGeometry.measure(turned))
        }
    }

    @Test
    fun pointsOffThePlaneAreProjectedOntoIt() {
        val off =
            square.copy(
                left = square.left + facing * 0.05,
                right = square.right - facing * 0.08,
                ceiling = square.ceiling + facing * 0.03,
            )

        assertEquals(WallGeometry.measure(square), WallGeometry.measure(off))
    }

    @Test
    fun aLeaningWallIsMeasuredUpItsFace() {
        val lean = 0.05
        val normal = Vec3(0.0, sin(lean), cos(lean))
        val up = Vec3(0.0, cos(lean), -sin(lean))
        val leaning =
            WallPoints(
                left = Vec3(-1.0, 0.5, 0.0),
                right = Vec3(1.0, 0.5, 0.0),
                floor = Vec3(0.0, 0.0, 0.0),
                ceiling = up * 2.5,
                wallNormal = normal,
            )

        assertEquals(WallGeometry.metres(2.5), WallGeometry.measure(leaning).height)
        assertTrue(WallGeometry.measure(leaning).height > WallGeometry.metres(2.5 * cos(lean)))
    }

    @Test
    fun aFloorOrCeilingPlaneIsNotAWall() {
        assertFailsWith<IllegalArgumentException> { WallGeometry.measure(square.copy(wallNormal = Vec3.Up)) }
    }

    private fun WallPoints.map(transform: (Vec3) -> Vec3) =
        WallPoints(transform(left), transform(right), transform(floor), transform(ceiling), transform(wallNormal))

    private fun Vec3.turnedAboutUp(angle: Double) =
        Vec3(
            x * cos(angle) + z * sin(angle),
            y,
            -x * sin(angle) + z * cos(angle),
        )

    private fun assertClose(
        expected: WallMeasurement,
        actual: WallMeasurement,
    ) {
        val tolerance = WallGeometry.metres(1e-9).ticks + 1
        assertTrue(abs(expected.width.ticks - actual.width.ticks) <= tolerance, "$expected vs $actual")
        assertTrue(abs(expected.height.ticks - actual.height.ticks) <= tolerance, "$expected vs $actual")
    }
}
