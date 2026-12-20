package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MeasurementRangeTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val base = TrimLayer(LayerId("base"), Baseboard(Length.inches(4, 1, 4)), TrimLayer.DefaultColor)
    private val rail =
        TrimLayer(LayerId("rail"), ChairRail(Length.inches(32), Length.inches(3)), TrimLayer.DefaultColor)
    private val crown = TrimLayer(LayerId("crown"), Crown(Length.inches(3, 5, 8)), TrimLayer.DefaultColor)
    private val design = WallDesign(wall, listOf(base, rail), UnitSystem.IMPERIAL)

    @Test
    fun baseboardStopsAtTheBottomOfTheRail() {
        assertEquals(Length.Zero..Length.inches(30, 1, 2), design.rangeOf(base.id, Measurement.BASEBOARD_HEIGHT))
    }

    @Test
    fun baseboardWithoutARailStopsAtTheTopOfTheWall() {
        val bare = design.copy(layers = listOf(base))

        assertEquals(Length.Zero..wall.height, bare.rangeOf(base.id, Measurement.BASEBOARD_HEIGHT))
    }

    @Test
    fun railCenterStaysBetweenTheBaseboardAndTheTopOfTheWall() {
        val range = design.rangeOf(rail.id, Measurement.RAIL_CENTER_HEIGHT)

        assertEquals(Length.inches(5, 3, 4)..Length.inches(94, 1, 2), range)
    }

    @Test
    fun railHeightGrowsUntilItMeetsTheBaseboard() {
        val range = design.rangeOf(rail.id, Measurement.RAIL_HEIGHT)

        assertEquals(Length.Zero..Length.inches(55, 1, 2), range)
    }

    @Test
    fun aCrownLowersTheCeilingForTheRailAndTheBaseboard() {
        val crowned = design.copy(layers = design.layers + crown)

        assertEquals(
            Length.inches(5, 3, 4)..Length.inches(90, 7, 8),
            crowned.rangeOf(rail.id, Measurement.RAIL_CENTER_HEIGHT),
        )
        assertEquals(Length.Zero..Length.inches(30, 1, 2), crowned.rangeOf(base.id, Measurement.BASEBOARD_HEIGHT))
        assertEquals(
            Length.Zero..Length.inches(92, 3, 8),
            crowned.copy(layers = listOf(base, crown)).rangeOf(base.id, Measurement.BASEBOARD_HEIGHT),
        )
    }

    @Test
    fun crownDropsUntilItMeetsTheRail() {
        val crowned = design.copy(layers = design.layers + crown)

        assertEquals(Length.Zero..Length.inches(62, 1, 2), crowned.rangeOf(crown.id, Measurement.CROWN_DROP))
        assertEquals(
            Length.Zero..Length.inches(91, 3, 4),
            crowned.copy(layers = listOf(base, crown)).rangeOf(crown.id, Measurement.CROWN_DROP),
        )
    }

    @Test
    fun aMeasurementTheLayerDoesNotHaveHasNoRange() {
        assertNull(design.rangeOf(rail.id, Measurement.BASEBOARD_HEIGHT))
        assertNull(design.rangeOf(LayerId("cornice"), Measurement.BASEBOARD_HEIGHT))
    }

    @Test
    fun allowsOnlyPositiveValuesInRange() {
        assertTrue(design.allows(base.id, Measurement.BASEBOARD_HEIGHT, Length.inches(30, 1, 2)))
        assertFalse(design.allows(base.id, Measurement.BASEBOARD_HEIGHT, Length.inches(31)))
        assertFalse(design.allows(base.id, Measurement.BASEBOARD_HEIGHT, Length.Zero))
    }
}
