package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import kotlin.test.Test
import kotlin.test.assertEquals

class OpeningTest {
    private val left = Length.inches(24)

    @Test
    fun aDoorIs36By80AndStandsOnTheFloor() {
        val door = Opening(OpeningId("door"), OpeningKind.DOOR, left)

        assertEquals(Length.inches(36), door.width)
        assertEquals(Length.inches(80), door.height)
        assertEquals(Length.Zero, door.bottom)
    }

    @Test
    fun aWindowIs36By48WithItsSillAt36() {
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, left)

        assertEquals(Length.inches(36), window.width)
        assertEquals(Length.inches(48), window.height)
        assertEquals(Length.inches(36), window.bottom)
    }

    @Test
    fun anOutletSitsAt12() {
        val outlet = Opening(OpeningId("outlet"), OpeningKind.OUTLET, left)

        assertEquals(Length.inches(12), outlet.bottom)
    }

    @Test
    fun rightAndTopAddTheSizeToTheCorner() {
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, left, width = Length.inches(30, 1, 2))

        assertEquals(Length.inches(54, 1, 2), window.right)
        assertEquals(Length.inches(84), window.top)
    }

    @Test
    fun aDesignFindsItsOpeningById() {
        val door = Opening(OpeningId("door"), OpeningKind.DOOR, left)
        val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
        val design = WallDesign(wall, emptyList(), UnitSystem.IMPERIAL, openings = listOf(door))

        assertEquals(door, design.opening(OpeningId("door")))
        assertEquals(null, design.opening(OpeningId("window")))
    }

    @Test
    fun aNewOpeningGoesInTheMiddleOrTheFirstFreeFootFromTheLeft() {
        val design =
            WallDesign(Wall(Length.feetAndInches(12), Length.feetAndInches(8)), emptyList(), UnitSystem.IMPERIAL)
        val door = design.newOpening(OpeningKind.DOOR)
        val withDoor = design.copy(openings = listOf(door))

        assertEquals(Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(54)), door)
        assertEquals(
            Opening(OpeningId("door-2"), OpeningKind.DOOR, Length.inches(12)),
            withDoor.newOpening(OpeningKind.DOOR),
        )
        assertEquals(
            Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(12)),
            withDoor.newOpening(OpeningKind.OUTLET),
        )
    }

    @Test
    fun aNewOpeningWithNowhereFreeGoesInTheMiddle() {
        val narrow = WallDesign(Wall(Length.inches(40), Length.feetAndInches(8)), emptyList(), UnitSystem.IMPERIAL)
        val full = narrow.copy(openings = listOf(narrow.newOpening(OpeningKind.DOOR)))

        assertEquals(Length.inches(2), full.newOpening(OpeningKind.DOOR).left)
    }
}
