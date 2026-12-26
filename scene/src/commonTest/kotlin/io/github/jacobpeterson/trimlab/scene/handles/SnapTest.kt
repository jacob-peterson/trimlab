package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point
import kotlin.test.Test
import kotlin.test.assertEquals

class SnapTest {
    private val sixteenth = Precision.Sixteenth.stepTicks
    private val oneThird = Guide.FromStandard(ChairRail.StandardCenterHeight, Length.inches(32))
    private val imperial = SnapRules(Precision.Sixteenth, listOf(oneThird))
    private val pull = Length.inches(1, 1, 2)

    @Test
    fun withNoMagnetNearbyTheValueRoundsToTheNearestSixteenth() {
        assertEquals(
            Snapped(Length.inches(10), null),
            imperial.snap(Length.inches(10) + Length(sixteenth / 2 - 1), pull),
        )
        assertEquals(
            Snapped(Length.inches(10, 1, 16), null),
            imperial.snap(Length.inches(10) + Length(sixteenth / 2), pull),
        )
    }

    @Test
    fun aMetricGridRoundsToTheNearestMillimetre() {
        val metric = SnapRules(Precision.Millimetre)

        assertEquals(Snapped(Length.millimetres(813), null), metric.snap(Length.millimetres(812) + Length(170), pull))
    }

    @Test
    fun aMagnetWithinPullCatchesTheValueExactly() {
        assertEquals(Snapped(Length.inches(32), oneThird), imperial.snap(Length.inches(33), pull))
        assertEquals(Snapped(Length.inches(32), oneThird), imperial.snap(Length.inches(30, 3, 4), pull))
    }

    @Test
    fun aGuideFromGeometryCatchesTheValueLikeAStandardDoes() {
        val equal = Guide.FromGeometry(Geometry.EQUAL_MARGIN_AND_GAP, Length.inches(4) + Length(3))
        val rules = SnapRules(Precision.Sixteenth, listOf(oneThird, equal))

        assertEquals(Snapped(equal.at, equal), rules.snap(Length.inches(4, 1, 2), pull))
    }

    @Test
    fun theMagnetReachesExactlyPullAndNoFurther() {
        assertEquals(oneThird, imperial.snap(Length.inches(32) + pull, pull).guide)
        assertEquals(
            Snapped(Length.inches(33, 1, 2), null),
            imperial.snap(Length.inches(32) + pull + Length(1), pull),
        )
    }

    @Test
    fun aMagnetOffTheGridStillWins() {
        val offGrid = Guide.FromStandard(ChairRail.StandardCenterHeight, Length.inches(32) + Length(7))

        assertEquals(offGrid.at, SnapRules(Precision.Sixteenth, listOf(offGrid)).snap(Length.inches(32), pull).value)
    }

    @Test
    fun theClosestOfTwoMagnetsWins() {
        val higher = Guide.FromStandard(ChairRail.StandardCenterHeight, Length.inches(33))
        val rules = SnapRules(Precision.Sixteenth, listOf(oneThird, higher))

        assertEquals(higher, rules.snap(Length.inches(32, 5, 8), pull).guide)
        assertEquals(oneThird, rules.snap(Length.inches(32, 3, 8), pull).guide)
    }

    @Test
    fun noPullMeansOnlyAnExactHitCatches() {
        assertEquals(null, imperial.snap(Length.inches(32) + Length(1), Length.Zero).guide)
        assertEquals(oneThird, imperial.snap(Length.inches(32), Length.Zero).guide)
    }

    @Test
    fun aHandleNeverSnapsOutsideItsRange() {
        val start = Length.inches(6) + Length(100)
        val handle =
            Handle(
                id = HandleId.Of(LayerId("rail"), Measurement.RAIL_CENTER_HEIGHT),
                axis = Axis.VERTICAL,
                at = Point(Length.Zero, Length.inches(32)),
                value = Length.inches(32),
                range = start..Length.inches(90),
                rules = imperial,
            )

        assertEquals(Snapped(start, null), handle.snap(Length.inches(6), pull))
        assertEquals(Snapped(start, null), handle.snap(Length.Zero, pull))
        assertEquals(Snapped(Length.inches(90), null), handle.snap(Length.feetAndInches(9), pull))
        assertEquals(Snapped(Length.inches(32), oneThird), handle.snap(Length.inches(31), pull))
    }

    @Test
    fun aGuideOnAShortHandlePullsFromAnEighthOfItsRangeAtMost() {
        val centre = Guide.FromGeometry(Geometry.CENTRE_BEAD, Length.inches(2))
        val handle =
            Handle(
                id = HandleId.Of(LayerId("bead-board"), Measurement.BEAD_SPACING),
                axis = Axis.HORIZONTAL,
                at = Point(Length.inches(2), Length.inches(10)),
                value = Length.inches(2),
                range = Length.Zero..Length.inches(4),
                rules = SnapRules(Precision.Sixteenth, listOf(centre)),
            )

        assertEquals(Snapped(Length.inches(3), null), handle.snap(Length.inches(3), Length.inches(4)))
        assertEquals(Snapped(Length.inches(2), centre), handle.snap(Length.inches(2, 7, 16), Length.inches(4)))
    }

    @Test
    fun imperialDesignsSnapToSixteenthsAndMetricOnesToMillimetres() {
        assertEquals(Precision.Sixteenth, UnitSystem.IMPERIAL.snapGrid)
        assertEquals(Precision.Millimetre, UnitSystem.METRIC.snapGrid)
    }
}
