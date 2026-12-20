package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class WallDesignTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))

    @Test
    fun wallKeepsExactLengths() {
        assertEquals(12 * 12 * Length.TICKS_PER_INCH, wall.width.ticks)
        assertEquals(8 * 12 * Length.TICKS_PER_INCH, wall.height.ticks)
    }

    @Test
    fun metricAndImperialWallsOfTheSameSizeAreEqual() {
        val metric = Wall(width = Length.millimetres(3_048), height = Length.millimetres(2_032))
        val imperial = Wall(width = Length.feetAndInches(10), height = Length.feetAndInches(6, 8))

        assertEquals(metric, imperial)
    }

    @Test
    fun theWallIsPaintedEggshellUnlessToldOtherwise() {
        assertEquals(Sheen.EGGSHELL, WallDesign(wall, emptyList(), UnitSystem.IMPERIAL).wallSheen)
    }

    @Test
    fun wallIsNotCheckedWhenBuilt() {
        val wall = Wall(width = Length.Zero, height = -Length.inches(1))

        assertEquals(Length.Zero, wall.width)
    }

    @Test
    fun unitsDoNotChangeTheWall() {
        val imperial = WallDesign(wall, layers = emptyList(), units = UnitSystem.IMPERIAL)
        val metric = imperial.copy(units = UnitSystem.METRIC)

        assertEquals(imperial.wall, metric.wall)
        assertNotEquals(imperial, metric)
    }
}
