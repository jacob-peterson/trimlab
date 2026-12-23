package io.github.jacobpeterson.trimlab.measure

import kotlin.test.Test
import kotlin.test.assertEquals

class SteadinessTest {
    private val eye = Vec3(0.6, 0.1, -1.4)

    private fun floorAt(height: Double) = FlatSurface(Vec3(2.0, height, 1.0), Vec3.Up)

    @Test
    fun aFloorThatRisesAFootBetweenTapsHasDrifted() {
        val before = floorAt(-1.74).distanceTo(eye)

        assertEquals(true, hasDrifted(before, floorAt(-1.45).distanceTo(eye)))
    }

    @Test
    fun aSurfaceRefinedByACoupleOfCentimetresIsSteady() {
        val before = floorAt(-1.74).distanceTo(eye)

        assertEquals(false, hasDrifted(before, floorAt(-1.72).distanceTo(eye)))
        assertEquals(false, hasDrifted(before, floorAt(-1.76).distanceTo(eye)))
    }
}
