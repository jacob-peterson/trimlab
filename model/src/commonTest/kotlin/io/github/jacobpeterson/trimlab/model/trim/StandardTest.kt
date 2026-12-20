package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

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
    fun stockSizesGiveTheirDefaultOnAnyWall() {
        val sizes =
            Standard.StockSizes(
                Measurement.BASEBOARD_HEIGHT,
                listOf(Length.inches(3), Length.inches(5)),
                default = Length.inches(5),
            )

        assertEquals(Length.inches(5), sizes.valueOn(wall))
        assertEquals(Length.inches(5), sizes.valueOn(Wall(Length.feetAndInches(20), Length.feetAndInches(12))))
    }

    @Test
    fun stockSizesDefaultMustBeOneOfTheSizes() {
        assertFailsWith<IllegalArgumentException> {
            Standard.StockSizes(Measurement.BASEBOARD_HEIGHT, listOf(Length.inches(3)), default = Length.inches(5))
        }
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
    fun aBaseboardComesInStockHeights() {
        assertEquals(
            listOf(
                Standard.StockSizes(
                    Measurement.BASEBOARD_HEIGHT,
                    listOf(
                        Length.inches(3, 1, 4),
                        Length.inches(4, 1, 4),
                        Length.inches(5, 1, 4),
                        Length.inches(7, 1, 4),
                    ),
                    default = Length.inches(4, 1, 4),
                ),
            ),
            Baseboard(Length.inches(5)).standards,
        )
    }

    @Test
    fun aNewBaseboardIsFourAndAQuarterInches() {
        assertEquals(Baseboard(Length.inches(4, 1, 4), Profile.COLONIAL), Baseboard.forWall(wall, Profile.COLONIAL))
    }

    @Test
    fun standardsAreNotPartOfASpecsEquality() {
        val rail = ChairRail(centerHeight = Length.inches(36), railHeight = Length.inches(3))

        assertEquals(rail, rail.copy())
        assertEquals(
            "ChairRail(centerHeight=${rail.centerHeight}, railHeight=${rail.railHeight}, profile=COLONIAL)",
            rail.toString(),
        )
    }
}
