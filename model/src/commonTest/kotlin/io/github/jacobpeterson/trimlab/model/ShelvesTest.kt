package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShelvesTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val empty = WallDesign(wall, emptyList(), UnitSystem.IMPERIAL)
    private val shelves = Shelves.forWall(wall)

    private fun layer(
        spec: Shelves,
        id: String = "shelves",
    ) = TrimLayer(LayerId(id), spec, Wood.NATURAL_OAK)

    private fun WallDesign.shelves(id: String = "shelves") = layer(LayerId(id))!!.spec as Shelves

    @Test
    fun newShelvesSitInTheMiddleOfAnEmptyWall() {
        val placed = empty.withTrim(layer(shelves)).shelves()

        assertEquals(wall.width, placed.left + placed.right)
        assertEquals(listOf(Length.inches(54), Length.inches(67, 1, 2)), placed.undersides)
    }

    @Test
    fun newShelvesKeepClearOfAWindowAndOfOtherShelves() {
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(54))
        val design =
            empty
                .copy(openings = listOf(window))
                .withTrim(layer(shelves, "first"))
                .withTrim(layer(shelves, "second"))

        assertEquals(emptyList(), design.validate())
        assertEquals(Length.Zero, design.shelves("first").left)
        assertTrue(design.shelves("second").left >= window.right)
    }

    @Test
    fun shelvesAcrossAWindowAreFlaggedButAnOutletBetweenThemIsNot() {
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(60))
        val outlet = Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(70), bottom = Length.inches(58))
        val design = empty.copy(layers = listOf(layer(shelves)))

        assertEquals(
            listOf(DesignProblem.LayerCrossesOpening(LayerId("shelves"), window.id)),
            design.copy(openings = listOf(window)).validate(),
        )
        assertEquals(emptyList(), design.copy(openings = listOf(outlet)).validate())
    }

    @Test
    fun shelvesPastTheEndOfTheWallAreFlagged() {
        val spec = shelves.copy(left = Length.inches(120))

        assertEquals(
            listOf(
                DesignProblem.LayerOutOfBounds(LayerId("shelves"), DesignProblem.Side.RIGHT, Length.inches(12)),
            ),
            empty.copy(layers = listOf(layer(spec))).validate(),
        )
    }

    @Test
    fun shelvesMayStartInTheCornerButNeedAWidth() {
        val design = empty.copy(layers = listOf(layer(shelves.copy(left = Length.Zero))))
        val id = LayerId("shelves")

        assertEquals(emptyList(), design.validate())
        assertTrue(design.allows(id, Measurement.SHELVES_FROM_LEFT, Length.Zero))
        assertFalse(design.allows(id, Measurement.SHELF_WIDTH, Length.Zero))
    }

    @Test
    fun addingShelvesNearTheCeilingLowersTheStack() {
        val more = shelves.withCount(4, wall)

        assertEquals(4, more.count)
        assertEquals(wall.height, more.top)
        assertEquals(shelves.mostOn(wall), shelves.withCount(50, wall).count)
    }

    @Test
    fun aLowWallStillGetsShelvesThatFit() {
        val low = Wall(Length.inches(24), Length.inches(40))

        assertEquals(emptyList(), empty.copy(wall = low).withTrim(layer(Shelves.forWall(low))).validate())
    }
}
