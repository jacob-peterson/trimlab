package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ShiplapTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val shiplap = Shiplap.forWall(wall)

    @Test
    fun aNewShiplapIsNickelGapOneBySixFullHeightAndBalanced() {
        assertEquals(
            Shiplap(
                boardFace = Length.inches(5, 1, 4),
                gap = Length.inches(0, 1, 8),
                balance = Balance.SPLIT,
                region = Region.FULL_HEIGHT,
            ),
            shiplap,
        )
    }

    @Test
    fun everyLengthIsAMeasurementItCanChange() {
        val changed = Length.inches(3)
        for (measurement in shiplap.measurements.keys) {
            assertEquals(changed, shiplap.withMeasurement(measurement, changed)?.measurements?.get(measurement))
        }
        assertNull(shiplap.withMeasurement(Measurement.BATTEN_WIDTH, changed))
    }
}
