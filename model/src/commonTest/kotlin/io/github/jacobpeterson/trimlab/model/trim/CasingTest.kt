package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CasingTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))

    @Test
    fun defaultsToTwoAndAQuarterInchColonial() {
        val casing = Casing.forWall(wall)

        assertEquals(Casing(Length.inches(2, 1, 4), Profile.COLONIAL), casing)
        assertEquals(TrimKind.CASING, casing.kind)
        assertEquals(casing, TrimKind.CASING.forWall(wall))
        assertEquals(listOf<Standard>(Casing.StockWidths), casing.standards)
    }

    @Test
    fun itsOneMeasurementIsTheWidth() {
        val casing = Casing(Length.inches(2, 1, 4))

        assertEquals(mapOf(Measurement.CASING_WIDTH to casing.width), casing.measurements)
        assertEquals(
            Casing(Length.inches(3, 1, 2)),
            casing.withMeasurement(Measurement.CASING_WIDTH, Length.inches(3, 1, 2)),
        )
        assertNull(casing.withMeasurement(Measurement.CROWN_DROP, Length.inches(3)))
    }

    @Test
    fun takesEveryProfileAndKeepsItsWidth() {
        val casing = Casing(Length.inches(3, 1, 4))

        Profile.entries.forEach { profile ->
            assertEquals(Casing(casing.width, profile), casing.withProfile(profile))
        }
    }

    @Test
    fun goesAroundDoorsAndWindowsButNotOutlets() {
        assertEquals(setOf(OpeningKind.DOOR, OpeningKind.DOORWAY, OpeningKind.WINDOW), Casing.Cased)
    }
}
