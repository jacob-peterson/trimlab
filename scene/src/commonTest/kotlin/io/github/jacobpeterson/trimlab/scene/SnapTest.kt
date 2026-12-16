package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import kotlin.test.Test
import kotlin.test.assertEquals

class SnapTest {
    private val sixteenth = Precision.Sixteenth.stepTicks
    private val oneThird = Guide(ChairRail.StandardCenterHeight, Length.inches(32))
    private val imperial = SnapRules(Precision.Sixteenth, listOf(oneThird))
    private val pull = Length.inches(1, 1, 2)

    @Test
    fun withNoMagnetNearbyTheValueRoundsToTheNearestSixteenth() {
        assertEquals(Snapped(Length.inches(10), null), snap(Length.inches(10) + Length(sixteenth / 2 - 1), imperial, pull))
        assertEquals(Snapped(Length.inches(10, 1, 16), null), snap(Length.inches(10) + Length(sixteenth / 2), imperial, pull))
    }

    @Test
    fun aMetricGridRoundsToTheNearestMillimetre() {
        val metric = SnapRules(Precision.Millimetre)

        assertEquals(Snapped(Length.millimetres(813), null), snap(Length.millimetres(812) + Length(170), metric, pull))
    }

    @Test
    fun aMagnetWithinPullCatchesTheValueExactly() {
        assertEquals(Snapped(Length.inches(32), oneThird), snap(Length.inches(33), imperial, pull))
        assertEquals(Snapped(Length.inches(32), oneThird), snap(Length.inches(30, 3, 4), imperial, pull))
    }

    @Test
    fun theMagnetReachesExactlyPullAndNoFurther() {
        assertEquals(oneThird, snap(Length.inches(32) + pull, imperial, pull).guide)
        assertEquals(
            Snapped(Length.inches(33, 1, 2), null),
            snap(Length.inches(32) + pull + Length(1), imperial, pull),
        )
    }

    @Test
    fun aMagnetOffTheGridStillWins() {
        val offGrid = Guide(ChairRail.StandardCenterHeight, Length.inches(32) + Length(7))

        assertEquals(offGrid.at, snap(Length.inches(32), SnapRules(Precision.Sixteenth, listOf(offGrid)), pull).value)
    }

    @Test
    fun theClosestOfTwoMagnetsWins() {
        val higher = Guide(ChairRail.StandardCenterHeight, Length.inches(33))
        val rules = SnapRules(Precision.Sixteenth, listOf(oneThird, higher))

        assertEquals(higher, snap(Length.inches(32, 5, 8), rules, pull).guide)
        assertEquals(oneThird, snap(Length.inches(32, 3, 8), rules, pull).guide)
    }

    @Test
    fun noPullMeansOnlyAnExactHitCatches() {
        assertEquals(null, snap(Length.inches(32) + Length(1), imperial, Length.Zero).guide)
        assertEquals(oneThird, snap(Length.inches(32), imperial, Length.Zero).guide)
    }

    @Test
    fun aHandleNeverSnapsOutsideItsRange() {
        val start = Length.inches(6) + Length(100)
        val handle = Handle(
            id = HandleId.ChairRailHeight(LayerId("rail")),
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
    fun imperialDesignsSnapToSixteenthsAndMetricOnesToMillimetres() {
        assertEquals(Precision.Sixteenth, UnitSystem.IMPERIAL.snapGrid)
        assertEquals(Precision.Millimetre, UnitSystem.METRIC.snapGrid)
    }
}
