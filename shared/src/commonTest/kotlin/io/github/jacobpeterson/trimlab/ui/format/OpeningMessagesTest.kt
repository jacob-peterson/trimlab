package io.github.jacobpeterson.trimlab.ui.format

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.trimlab.model.DesignProblem
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import kotlin.test.Test
import kotlin.test.assertEquals

class OpeningMessagesTest {
    private val format = MeasurementFormat()

    private fun design(vararg openings: Opening) =
        WallDesign(
            Wall(Length.feetAndInches(12), Length.feetAndInches(8)),
            emptyList(),
            UnitSystem.IMPERIAL,
            openings = openings.toList(),
        )

    private fun opening(
        id: String,
        kind: OpeningKind,
    ) = Opening(OpeningId(id), kind, Length.Zero)

    @Test
    fun aLoneOpeningIsNamedByItsKind() {
        val design = design(opening("a", OpeningKind.DOOR))

        assertEquals(
            "Door goes past the edge of the wall",
            DesignProblem.OpeningOutsideWall(OpeningId("a")).message(design, format),
        )
    }

    @Test
    fun openingsOfTheSameKindAreNumbered() {
        val design =
            design(opening("a", OpeningKind.WINDOW), opening("b", OpeningKind.OUTLET), opening("c", OpeningKind.WINDOW))

        assertEquals(
            "Window 2 overlaps the outlet",
            DesignProblem.OpeningsOverlap(OpeningId("c"), OpeningId("b")).message(design, format),
        )
    }
}
