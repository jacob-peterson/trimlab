package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.test.Test
import kotlin.test.assertEquals

class StandardTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))

    @Test
    fun aWallHeightFractionScalesTheWallHeight() {
        val twoThirds = Standard.WallHeightFraction(Measurement.RAIL_CENTER_HEIGHT, 2, 3)

        assertEquals(Length.inches(64), twoThirds.valueOn(wall))
    }

    @Test
    fun aWallHeightFractionMultipliesBeforeItDivides() {
        val twoThirds = Standard.WallHeightFraction(Measurement.RAIL_CENTER_HEIGHT, 2, 3)

        assertEquals(Length(6), twoThirds.valueOn(Wall(Length.inches(10), Length(10))))
    }

    @Test
    fun aChairRailCentresAThirdOfTheWayUp() {
        val rail = ChairRail(centerHeight = Length.inches(36), railHeight = Length.inches(3))

        assertEquals(
            listOf(Standard.WallHeightFraction(Measurement.RAIL_CENTER_HEIGHT, 1, 3)),
            rail.standards,
        )
    }

    @Test
    fun aBaseboardHasNoStandards() {
        assertEquals(emptyList(), Baseboard(Length.inches(5)).standards)
    }

    @Test
    fun standardsAreNotPartOfASpecsEquality() {
        val rail = ChairRail(centerHeight = Length.inches(36), railHeight = Length.inches(3))

        assertEquals(rail, rail.copy())
        assertEquals("ChairRail(centerHeight=${rail.centerHeight}, railHeight=${rail.railHeight}, profile=FLAT)", rail.toString())
    }
}
