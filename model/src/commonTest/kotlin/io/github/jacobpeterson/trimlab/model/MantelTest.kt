package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class MantelTest {
    private val bare =
        WallDesign(Wall(Length.feetAndInches(12), Length.feetAndInches(8)), emptyList(), UnitSystem.IMPERIAL)

    private fun mantel(style: MantelStyle = MantelStyle.SURROUND) =
        TrimLayer(LayerId("mantel"), Mantel.of(style), TrimLayer.DefaultColor)

    @Test
    fun aMantelBringsAFireplaceOnlyWhenThereIsNone() {
        val design = bare.withTrim(mantel())

        assertEquals(listOf(OpeningKind.FIREPLACE), design.openings.map { it.kind })
        assertEquals(design.openings, design.copy(layers = emptyList()).withTrim(mantel()).openings)
        val baseboard = TrimLayer(LayerId("base"), Baseboard(Length.inches(5)), TrimLayer.DefaultColor)
        assertEquals(emptyList(), bare.withTrim(baseboard).openings)
    }

    @Test
    fun bothStylesStartOutSafeAndOnTheWall() {
        MantelStyle.entries.forEach { style ->
            assertEquals(emptyList(), bare.withTrim(mantel(style)).validate(), "$style")
        }
    }

    @Test
    fun aShelfTooNearTheFireboxIsAProblem() {
        val low = mantel().copy(spec = Mantel.of(MantelStyle.SURROUND).copy(rise = Length.inches(5)))

        assertEquals(
            listOf(DesignProblem.ShelfTooCloseToFire(low.id, Mantel.ShelfClearance)),
            bare.withTrim(low).validate(),
        )
    }

    @Test
    fun aMantelPastTheCeilingIsAProblem() {
        val tall = mantel().copy(spec = Mantel.of(MantelStyle.BEAM).copy(rise = Length.inches(60)))

        assertEquals(
            listOf(DesignProblem.LayerOutOfBounds(tall.id, DesignProblem.Side.TOP, Length.inches(5, 1, 2))),
            bare.withTrim(tall).validate(),
        )
    }

    @Test
    fun aBeamHasNoLegsToMeasure() {
        assertFalse(Measurement.MANTEL_LEG_WIDTH in Mantel.of(MantelStyle.BEAM).measurements)
    }
}
