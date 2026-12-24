package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BoardAndBattenTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val battens = BoardAndBatten.forWall(wall)

    @Test
    fun aNewBoardAndBattenUsesOneByThreeBattensSixteenInchesApartHalfwayUpTheWall() {
        assertEquals(
            BoardAndBatten(
                battenWidth = Length.inches(2, 1, 2),
                targetSpacing = Length.inches(16),
                topRailHeight = Length.inches(3, 1, 2),
                capHeight = Length.inches(0, 3, 4),
                region = Region.BELOW_RAIL,
                top = Length.inches(48),
            ),
            battens,
        )
    }

    @Test
    fun theCountIsTheOneWhoseSpacingIsNearestTheTarget() {
        assertEquals(9, battens.battenCountIn(wall.width))
        assertEquals(10, battens.copy(targetSpacing = Length.inches(14)).battenCountIn(wall.width))
        assertEquals(2, battens.copy(targetSpacing = Length.feetAndInches(20)).battenCountIn(wall.width))
        assertEquals(57, battens.copy(targetSpacing = Length(1)).battenCountIn(wall.width))
    }

    @Test
    fun aTieGoesToFewerBattens() {
        val tied = BoardAndBatten(Length.inches(2), Length.inches(8), Length.inches(3), Length.inches(1))

        assertEquals(3, tied.battenCountIn(Length.inches(26)))
    }

    @Test
    fun aWallWithNoRoomForTwoBattensHasNone() {
        assertEquals(2, battens.battenCountIn(Length.inches(5)))
        assertEquals(0, battens.battenCountIn(Length.inches(5) - Length(1)))
        assertEquals(0, battens.copy(battenWidth = Length.Zero).battenCountIn(wall.width))
    }

    @Test
    fun everyLengthIsAMeasurementItCanChange() {
        val changed = Length.inches(3)
        for (measurement in battens.measurements.keys) {
            assertEquals(changed, battens.withMeasurement(measurement, changed)?.measurements?.get(measurement))
        }
        assertNull(battens.withMeasurement(Measurement.BOX_GAP, changed))
    }
}
