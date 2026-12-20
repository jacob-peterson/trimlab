package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PictureFrameTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val frame = PictureFrame.forWall(wall)

    @Test
    fun aNewFrameHasEvenMarginsAndGapsBelowTheRail() {
        assertEquals(
            PictureFrame(
                boxCount = 4,
                sideMargin = Length.inches(4),
                gap = Length.inches(4),
                topMargin = Length.inches(4),
                bottomMargin = Length.inches(4),
                moldingWidth = Length.inches(1, 1, 4),
                region = Region.BELOW_RAIL,
            ),
            frame,
        )
    }

    @Test
    fun theBoxCountIsTheOneNearestThirtyInchBoxes() {
        assertEquals(1, PictureFrame.forWall(wall.copy(width = Length.inches(20))).boxCount)
        assertEquals(2, PictureFrame.forWall(wall.copy(width = Length.inches(72))).boxCount)
        assertEquals(6, PictureFrame.forWall(wall.copy(width = Length.feetAndInches(18))).boxCount)
    }

    @Test
    fun aWallTooNarrowForAnyBoxStillGetsOne() {
        assertEquals(1, PictureFrame.forWall(wall.copy(width = Length.Zero)).boxCount)
    }

    @Test
    fun everyLengthIsAMeasurementItCanChange() {
        val changed = Length.inches(3)
        for (measurement in frame.measurements.keys) {
            assertEquals(changed, frame.withMeasurement(measurement, changed)?.measurements?.get(measurement))
        }
        assertNull(frame.withMeasurement(Measurement.CROWN_DROP, changed))
    }

    @Test
    fun boxSizeIsWhatTheMarginsAndGapsLeave() {
        assertEquals(Length.inches(31), frame.boxWidthIn(wall.width))
        assertEquals(Length.inches(22), frame.boxHeightIn(Length.inches(30)))
    }

    @Test
    fun aSecondRowPutsAThirdOfTheBoxHeightAboveTheGap() {
        val stacked = frame.withRows(2, Length.inches(30))

        assertEquals(2, stacked.rows)
        assertEquals(listOf(Length.inches(6)), stacked.upperRowHeights)
        assertEquals(listOf(Length.inches(12), Length.inches(6)), stacked.boxHeightsIn(Length.inches(30)))
    }

    @Test
    fun moreRowsAreEqualAboveABottomRowTwiceAsTall() {
        val stacked = frame.withRows(4, Length.inches(60))

        assertEquals(
            listOf(Length.inches(16), Length.inches(8), Length.inches(8), Length.inches(8)),
            stacked.boxHeightsIn(Length.inches(60)),
        )
    }

    @Test
    fun theRowCountKeepsItsHeightsAndOneRowDropsThem() {
        val stacked = frame.copy(upperRowHeights = listOf(Length.inches(8)))

        assertEquals(stacked, stacked.withRows(2, Length.inches(30)))
        assertEquals(frame, stacked.withRows(1, Length.inches(30)))
        assertEquals(listOf(Length.inches(22)), frame.boxHeightsIn(Length.inches(30)))
    }

    @Test
    fun rowsStopWhereTheyWouldBeShorterThanThreeMoldings() {
        assertEquals(1, frame.mostRowsIn(Length.inches(12)))
        assertEquals(2, frame.mostRowsIn(Length.inches(30)))
        assertEquals(11, frame.mostRowsIn(Length.feetAndInches(8)))
    }

    @Test
    fun movingASplitUpTradesHeightBetweenTheRowsBesideIt() {
        val stacked = frame.copy(upperRowHeights = listOf(Length.inches(8), Length.inches(6), Length.inches(5)))

        assertEquals(
            listOf(Length.inches(10), Length.inches(4), Length.inches(5)),
            stacked.withSplitMoved(1, Length.inches(2))?.upperRowHeights,
        )
        assertEquals(
            listOf(Length.inches(6), Length.inches(6), Length.inches(5)),
            stacked.withSplitMoved(0, Length.inches(2))?.upperRowHeights,
        )
        assertNull(stacked.withSplitMoved(3, Length.inches(2)))
    }

    @Test
    fun refittedRowsKeepTheirShareOfTheRoomOnTheGrid() {
        val stacked = frame.copy(upperRowHeights = listOf(Length.inches(10), Length.inches(5)))

        assertEquals(
            listOf(Length.inches(5), Length.inches(2, 1, 2)),
            stacked.withRowsRefitted(Length.inches(46), Length.inches(31), Precision.Sixteenth).upperRowHeights,
        )
        assertEquals(stacked, stacked.withRowsRefitted(Length.inches(46), Length.inches(46), Precision.Sixteenth))
        assertEquals(frame, frame.withRowsRefitted(Length.inches(46), Length.inches(31), Precision.Sixteenth))
    }

    @Test
    fun aFrameNeedsABox() {
        assertFailsWith<IllegalArgumentException> { frame.copy(boxCount = 0) }
    }

    @Test
    fun wideningOrNarrowingPastHalfABoxRemovesOrAddsABox() {
        val half = Length.inches(15, 1, 2)

        assertEquals(4, frame.widenedBy(half, wall.width).boxCount)
        assertEquals(4, frame.widenedBy(-half, wall.width).boxCount)
        assertEquals(3, frame.widenedBy(half + Length(1), wall.width).boxCount)
        assertEquals(5, frame.widenedBy(-half - Length(1), wall.width).boxCount)
        assertEquals(6, frame.widenedBy(-Length.inches(62), wall.width).boxCount)
    }

    @Test
    fun boxesNeverGetNarrowerThanThreeMoldingsOrFewerThanOne() {
        assertEquals(1, frame.widenedBy(Length.feetAndInches(20), wall.width).boxCount)
        assertEquals(18, frame.mostBoxesIn(wall.width))
        assertEquals(18, frame.widenedBy(-Length.feetAndInches(100), wall.width).boxCount)
    }
}
