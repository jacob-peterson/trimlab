package io.github.jacobpeterson.trimlab.cutlist

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import kotlin.test.Test
import kotlin.test.assertEquals

class WallCoveringsTest {
    private val navy = Rgb(0x2C3A4F)
    private val rail =
        TrimLayer(LayerId("rail"), ChairRail(Length.inches(34), Length.inches(4)), TrimLayer.DefaultColor)
    private val bare =
        WallDesign(Wall(Length.feetAndInches(12), Length.feetAndInches(8)), emptyList(), UnitSystem.IMPERIAL)

    private fun WallDesign.rolls() = wallpapers().map { it.rolls }

    @Test
    fun aPaintedWallNeedsNoOtherCovering() {
        assertEquals(emptyList(), bare.wallpapers())
        assertEquals(emptyList(), bare.limewashes())
        assertEquals(emptyList(), bare.masonry())
    }

    @Test
    fun aWallTakesAsManyRollsAsItsStripsNeed() {
        val striped = bare.copy(wallFinish = WallFinish.STRIPES)

        assertEquals(
            listOf(Wallpaper(WallFinish.STRIPES, bare.wallColor, rolls = 3, listOf(Surface.Wall))),
            striped.wallpapers(),
        )
        assertEquals(emptyList(), striped.paints())
    }

    @Test
    fun aLongRepeatWastesPaperOnMatching() {
        val tall = bare.copy(wall = Wall(Length.feetAndInches(12), Length.inches(127)))

        assertEquals(listOf(3), tall.copy(wallFinish = WallFinish.STRIPES).rolls())
        assertEquals(listOf(4), tall.copy(wallFinish = WallFinish.LEAVES).rolls())
    }

    @Test
    fun stoneCoversTheWallAroundItsOpenings() {
        val doorway =
            Opening(
                OpeningId("doorway"),
                OpeningKind.DOORWAY,
                left = Length.inches(24),
                bottom = Length.Zero,
                width = Length.inches(36),
                height = Length.inches(80),
            )
        val stone = bare.copy(wallFinish = WallFinish.STACKED_STONE, openings = listOf(doorway)).masonry().single()

        assertEquals(WallFinish.STACKED_STONE, stone.material)
        assertEquals(144.0 * 96 - 36 * 80, stone.squareInches)
    }

    @Test
    fun aFireplaceBorderIsBoughtWithTheWallItMatches() {
        val fireplace =
            Opening(
                OpeningId("fireplace"),
                OpeningKind.FIREPLACE,
                left = Length.inches(48),
                borderFinish = WallFinish.RED_BRICK,
            )
        val border = 48.0 * 36 - 36 * 30
        val bordered = bare.copy(openings = listOf(fireplace))
        val matching = bordered.copy(wallFinish = WallFinish.RED_BRICK).masonry().single()

        assertEquals(border, bordered.masonry().single().squareInches)
        assertEquals(144.0 * 96 - 36 * 30, matching.squareInches)
        assertEquals(listOf(Surface.Wall, Surface.Opening(fireplace.id)), matching.surfaces)
    }

    @Test
    fun aPaintedBrickBorderNeedsPaint() {
        val color = Rgb(0x3E5641)
        val fireplace =
            Opening(
                OpeningId("fireplace"),
                OpeningKind.FIREPLACE,
                left = Length.inches(48),
                color = color,
                borderFinish = WallFinish.PAINTED_BRICK,
            )

        assertEquals(
            listOf(bare.wallColor, color),
            bare.copy(openings = listOf(fireplace)).paints().map { it.color },
        )
    }

    @Test
    fun paintedBrickNeedsPaintToo() {
        val painted = bare.copy(wallFinish = WallFinish.PAINTED_BRICK)

        assertEquals(bare.wallColor, painted.masonry().single().color)
        assertEquals(bare.paints(), painted.paints())
        assertEquals(emptyList(), bare.copy(wallFinish = WallFinish.RED_BRICK).paints())
    }

    @Test
    fun eachSideOfTheRailIsCoveredByItself() {
        val design =
            bare.copy(
                layers = listOf(rail),
                wallFinish = WallFinish.LEAVES,
                lowerWallColor = navy,
                lowerWallFinish = WallFinish.LIMEWASH,
            )

        assertEquals(listOf(Limewash(navy, listOf(Surface.LowerWall))), design.limewashes())
        assertEquals(listOf(Surface.Wall), design.wallpapers().single().surfaces)
        assertEquals(listOf(2), design.rolls())
        assertEquals(listOf(Surface.Layer(rail.id)), design.paints().flatMap { it.surfaces })
    }
}
