package io.github.jacobpeterson.trimlab.measure

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WallTapTest {
    private val normal = Vec3(0.0, 0.0, 1.0)
    private val taps = listOf(Vec3(-1.0, 1.0, 0.0), Vec3(1.0, 1.0, 0.0), Vec3(0.0, 0.0, 0.0), Vec3(0.0, 2.4, 0.0))

    @Test
    fun theEdgesComeFirstThenTheFloorAndCeiling() {
        assertEquals(listOf(WallTap.LEFT, WallTap.RIGHT, WallTap.FLOOR, WallTap.CEILING), (0..3).map(WallTap::after))
        assertNull(WallTap.after(4))
    }

    @Test
    fun onlyTheFloorLineMayBeTappedOffTheWall() {
        assertEquals(listOf(WallTap.FLOOR), WallTap.entries.filterNot { it.onWall })
    }

    @Test
    fun fourTapsMakeTheWallsPoints() {
        assertEquals(WallPoints(taps[0], taps[1], taps[2], taps[3], normal), WallTap.points(taps, normal))
        assertNull(WallTap.points(taps.take(3), normal))
    }
}
