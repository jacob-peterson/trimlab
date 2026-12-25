package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import kotlin.test.Test
import kotlin.test.assertEquals

class BuiltInTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val empty = WallDesign(wall, emptyList(), UnitSystem.IMPERIAL)
    private val builtIn = BuiltIn.forWall(wall)
    private val fireplace = Opening(OpeningId("fireplace"), OpeningKind.FIREPLACE, Length.inches(48))

    private fun layer(
        spec: BuiltIn = builtIn,
        id: String = "built-in",
    ) = TrimLayer(LayerId(id), spec, TrimLayer.DefaultColor)

    private fun WallDesign.builtIn(id: String = "built-in") = layer(LayerId(id))!!.spec as BuiltIn

    @Test
    fun onAnEmptyWallItStandsInTheMiddle() {
        val placed = empty.withTrim(layer()).builtIn()

        assertEquals(wall.width, placed.left + placed.right)
        assertEquals(2, placed.bays)
    }

    @Test
    fun twoOfThemFillTheAlcovesBesideAMantel() {
        val mantel = Mantel.of(MantelStyle.SURROUND)
        val design =
            empty
                .copy(
                    layers = listOf(TrimLayer(LayerId("mantel"), mantel, TrimLayer.DefaultColor)),
                    openings = listOf(fireplace),
                ).withTrim(layer(id = "left"))
                .withTrim(layer(id = "right"))

        assertEquals(Length.Zero, design.builtIn("left").left)
        assertEquals(fireplace.left - mantel.reach, design.builtIn("left").right)
        assertEquals(fireplace.right + mantel.reach, design.builtIn("right").left)
        assertEquals(wall.width, design.builtIn("right").right)
        assertEquals(emptyList(), design.validate())
    }

    @Test
    fun coveringAnOpeningIsFlagged() {
        val outlet = Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(70))
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(54))
        val design = empty.copy(layers = listOf(layer()), openings = listOf(outlet))

        assertEquals(
            listOf(DesignProblem.LayerCrossesOpening(LayerId("built-in"), outlet.id)),
            design.validate(),
        )
        val underTheWindow = layer(builtIn.withStyle(BuiltInStyle.CABINETS))
        assertEquals(
            emptyList(),
            empty.copy(layers = listOf(underTheWindow), openings = listOf(window)).validate(),
        )
    }

    @Test
    fun itStopsUnderTheCrown() {
        val crown = Crown.forWall(wall)
        val design = empty.copy(layers = listOf(TrimLayer(LayerId("crown"), crown, TrimLayer.DefaultColor), layer()))

        assertEquals(crown.bottomOn(wall), design.fitted(builtIn).top)
        assertEquals(
            crown.bottomOn(wall),
            design.measurementsOf(design.layer(LayerId("built-in"))!!)[Measurement.BUILT_IN_HEIGHT],
        )
    }

    @Test
    fun wideningAddsBaysOfTheSameSize() {
        assertEquals(4, builtIn.withWidth(builtIn.width * 2).bays)
        assertEquals(1, builtIn.withWidth(builtIn.width / 2).bays)
    }
}
