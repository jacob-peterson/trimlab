package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import kotlin.test.Test
import kotlin.test.assertEquals

class OpeningValidationTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))

    private fun design(vararg openings: Opening) =
        WallDesign(wall, emptyList(), UnitSystem.IMPERIAL, openings = openings.toList())

    private fun door(
        id: String,
        left: Length,
    ) = Opening(OpeningId(id), OpeningKind.DOOR, left)

    private fun window(
        id: String,
        left: Length,
    ) = Opening(OpeningId(id), OpeningKind.WINDOW, left)

    @Test
    fun aDoorAndAWindowSideBySideAreSound() {
        assertEquals(
            emptyList(),
            design(door("door", Length.inches(6)), window("window", Length.inches(72))).validate(),
        )
    }

    @Test
    fun openingsThatTouchDoNotOverlap() {
        assertEquals(emptyList(), design(door("door", Length.Zero), window("window", Length.inches(36))).validate())
    }

    @Test
    fun anOpeningFlushWithEveryEdgeFits() {
        val full = Opening(OpeningId("full"), OpeningKind.WINDOW, Length.Zero, wall.width, wall.height, Length.Zero)

        assertEquals(emptyList(), design(full).validate())
    }

    @Test
    fun aDoorMayRunPastEitherEndOfTheWall() {
        assertEquals(
            emptyList(),
            design(door("left", -Length.inches(20)), door("right", Length.inches(120))).validate(),
        )
    }

    @Test
    fun aDoorWithNothingOnTheWallIsOutside() {
        listOf(-Length.inches(36), wall.width).forEach { left ->
            assertEquals(
                listOf(DesignProblem.OpeningOutsideWall(OpeningId("door"))),
                design(door("door", left)).validate(),
            )
        }
    }

    @Test
    fun anOutletPastTheEndIsOutside() {
        val outlet = Opening(OpeningId("outlet"), OpeningKind.OUTLET, -Length.inches(1))

        assertEquals(listOf(DesignProblem.OpeningOutsideWall(OpeningId("outlet"))), design(outlet).validate())
    }

    @Test
    fun aWindowThroughTheCeilingIsOutside() {
        val tall = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(24), bottom = Length.inches(60))

        assertEquals(listOf(DesignProblem.OpeningOutsideWall(OpeningId("window"))), design(tall).validate())
    }

    @Test
    fun anOpeningBelowTheFloorIsOutside() {
        val sunk = Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(24), bottom = -Length.inches(1))

        assertEquals(listOf(DesignProblem.OpeningOutsideWall(OpeningId("door"))), design(sunk).validate())
    }

    @Test
    fun anOpeningWithNoWidthIsReportedOnce() {
        val flat = Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(200), width = Length.Zero)

        assertEquals(listOf(DesignProblem.OpeningSizeNotPositive(OpeningId("door"))), design(flat).validate())
    }

    @Test
    fun overlappingOpeningsAreReportedOncePerPair() {
        val outlet = Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(40))

        assertEquals(
            listOf(
                DesignProblem.OpeningsOverlap(OpeningId("door"), OpeningId("window")),
                DesignProblem.OpeningsOverlap(OpeningId("door"), OpeningId("outlet")),
            ),
            design(door("door", Length.inches(6)), window("window", Length.inches(30)), outlet).validate(),
        )
    }
}
