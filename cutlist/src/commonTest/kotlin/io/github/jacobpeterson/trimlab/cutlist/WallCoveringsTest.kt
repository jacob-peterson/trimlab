package io.github.jacobpeterson.trimlab.cutlist

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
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
