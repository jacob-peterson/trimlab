package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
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
