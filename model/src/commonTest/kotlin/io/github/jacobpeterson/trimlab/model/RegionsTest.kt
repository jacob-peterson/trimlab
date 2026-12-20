package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RegionsTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val base = Baseboard(Length.inches(4))
    private val rail = ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))
    private val crown = Crown(Length.inches(4))

    private fun design(vararg specs: TrimSpec) =
        WallDesign(
            wall,
            specs.mapIndexed {
                i,
                spec,
                ->
                TrimLayer(LayerId("layer-$i"), spec, TrimLayer.DefaultColor)
            },
            UnitSystem.IMPERIAL,
        )

    @Test
    fun belowTheRailRunsFromTheBaseboardToTheBottomOfTheRail() {
        assertEquals(Length.inches(4)..Length.inches(30, 1, 2), design(base, rail, crown).spanOf(Region.BELOW_RAIL))
    }

    @Test
    fun aboveTheRailRunsFromTheTopOfTheRailToTheCrown() {
        assertEquals(Length.inches(33, 1, 2)..Length.inches(92), design(base, rail, crown).spanOf(Region.ABOVE_RAIL))
    }

    @Test
    fun fullHeightIgnoresTheRail() {
        assertEquals(Length.inches(4)..Length.inches(92), design(base, rail, crown).spanOf(Region.FULL_HEIGHT))
    }

    @Test
    fun theLowerWallPaintRunsUpToTheBottomOfTheRail() {
        val navy = Rgb(0x2C3A4F)

        assertEquals(
            LowerWall(Length.inches(30, 1, 2), navy),
            design(base, rail).copy(lowerWallColor = navy).lowerWall(),
        )
    }

    @Test
    fun withNoRailOrNoLowerColorTheWallIsOnePaint() {
        assertNull(design(base).copy(lowerWallColor = Rgb(0x2C3A4F)).lowerWall())
        assertNull(design(base, rail).lowerWall())
    }

    @Test
    fun withNoTrimARegionIsTheWholeWall() {
        for (region in Region.entries) assertEquals(Length.Zero..wall.height, design().spanOf(region))
    }

    @Test
    fun withNoRailBothSidesOfItAreFullHeight() {
        val design = design(base)

        assertEquals(design.spanOf(Region.FULL_HEIGHT), design.spanOf(Region.BELOW_RAIL))
        assertEquals(design.spanOf(Region.FULL_HEIGHT), design.spanOf(Region.ABOVE_RAIL))
    }

    @Test
    fun aRegionSqueezedShutHasNoSpan() {
        val lowRail = ChairRail(centerHeight = Length.inches(3), railHeight = Length.inches(2))

        assertNull(design(base, lowRail).spanOf(Region.BELOW_RAIL))
    }
}
