package io.github.jacobpeterson.trimlab.cutlist

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import kotlin.test.Test
import kotlin.test.assertEquals

class PaintsTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val white = TrimLayer.DefaultColor
    private val navy = Rgb(0x2C3A4F)

    private val baseboard = TrimLayer(LayerId("base"), Baseboard(Length.inches(4, 1, 4)), white)
    private val rail = TrimLayer(LayerId("rail"), ChairRail(Length.inches(34), Length.inches(3)), white)

    @Test
    fun aBareWallNeedsOnlyItsOwnPaint() {
        assertEquals(
            listOf(Paint(WallDesign.DefaultWallColor, Sheen.EGGSHELL, listOf(Surface.Wall))),
            WallDesign(wall, emptyList(), UnitSystem.IMPERIAL).paints(),
        )
    }

    @Test
    fun trimOfOneColourAndSheenSharesACan() {
        val design = WallDesign(wall, listOf(baseboard, rail), UnitSystem.IMPERIAL, lowerWallColor = navy)

        assertEquals(
            listOf(
                Paint(WallDesign.DefaultWallColor, Sheen.EGGSHELL, listOf(Surface.Wall)),
                Paint(navy, Sheen.EGGSHELL, listOf(Surface.LowerWall)),
                Paint(white, Sheen.SEMI_GLOSS, listOf(Surface.Layer(baseboard.id), Surface.Layer(rail.id))),
            ),
            design.paints(),
        )
    }

    @Test
    fun doorsAndWindowsArePaintedButOutletsAreNot() {
        val door = Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(12), color = navy)
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(84), color = white)
        val outlet = Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(60))
        val design =
            WallDesign(wall, listOf(baseboard), UnitSystem.IMPERIAL, openings = listOf(door, window, outlet))

        assertEquals(
            listOf(
                Paint(WallDesign.DefaultWallColor, Sheen.EGGSHELL, listOf(Surface.Wall)),
                Paint(white, Sheen.SEMI_GLOSS, listOf(Surface.Layer(baseboard.id), Surface.Opening(window.id))),
                Paint(navy, Sheen.SEMI_GLOSS, listOf(Surface.Opening(door.id))),
            ),
            design.paints(),
        )
    }

    @Test
    fun aDifferentSheenIsADifferentCan() {
        val satinRail = rail.copy(finish = Finish.Painted(white, Sheen.SATIN))
        val design = WallDesign(wall, listOf(baseboard, satinRail), UnitSystem.IMPERIAL, wallColor = white)

        assertEquals(
            listOf(
                Paint(white, Sheen.EGGSHELL, listOf(Surface.Wall)),
                Paint(white, Sheen.SEMI_GLOSS, listOf(Surface.Layer(baseboard.id))),
                Paint(white, Sheen.SATIN, listOf(Surface.Layer(satinRail.id))),
            ),
            design.paints(),
        )
    }

    @Test
    fun aLowerWallColourWithoutARailPaintsNothing() {
        val design = WallDesign(wall, listOf(baseboard), UnitSystem.IMPERIAL, lowerWallColor = navy)

        assertEquals(listOf(Surface.Wall), design.paints().first().surfaces)
        assertEquals(2, design.paints().size)
    }

    @Test
    fun trimWithNothingToCutNeedsNoPaint() {
        val casing = TrimLayer(LayerId("casing"), Casing(Length.inches(2, 1, 4)), navy)
        val design = WallDesign(wall, listOf(casing), UnitSystem.IMPERIAL)

        assertEquals(listOf(Surface.Wall), design.paints().flatMap { it.surfaces })
    }

    @Test
    fun woodenTrimIsListedByItsWoodInsteadOfAsPaint() {
        val wooden = listOf(baseboard, rail).map { it.copy(finish = Wood.WALNUT) }
        val design = WallDesign(wall, wooden, UnitSystem.IMPERIAL)

        assertEquals(listOf(Surface.Wall), design.paints().flatMap { it.surfaces })
        assertEquals(
            listOf(WoodFinish(Wood.WALNUT, listOf(Surface.Layer(baseboard.id), Surface.Layer(rail.id)))),
            design.woodFinishes(),
        )
    }
}
