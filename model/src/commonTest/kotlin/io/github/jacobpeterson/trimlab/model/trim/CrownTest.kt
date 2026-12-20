package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CrownTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))

    @Test
    fun hangsItsDropDownFromTheCeiling() {
        val crown = Crown(Length.inches(4, 5, 8))

        assertEquals(Length.inches(91, 3, 8), crown.bottomOn(wall))
        assertEquals(wall.height, crown.topOn(wall))
        assertEquals(Length.inches(115, 3, 8), crown.bottomOn(wall.copy(height = Length.feetAndInches(10))))
    }

    @Test
    fun defaultsToThreeAndFiveEighthsStock() {
        assertEquals(Length.inches(3, 5, 8), Crown.forWall(wall).drop)
        assertEquals(listOf<Standard>(Crown.StockDrops), Crown.forWall(wall).standards)
        assertEquals(8, Crown.StockDrops.sizes.size)
    }

    @Test
    fun itsOneMeasurementIsTheDrop() {
        val crown = Crown(Length.inches(3, 5, 8))

        assertEquals(mapOf(Measurement.CROWN_DROP to crown.drop), crown.measurements)
        assertEquals(
            Crown(Length.inches(5, 1, 4)),
            crown.withMeasurement(Measurement.CROWN_DROP, Length.inches(5, 1, 4)),
        )
        assertNull(crown.withMeasurement(Measurement.BASEBOARD_HEIGHT, Length.inches(5)))
    }
}
