package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame

internal fun WallDesign.placementOf(frame: PictureFrame): Map<Measurement, Length> {
    val span = spanOf(frame.region) ?: return emptyMap()
    return mapOf(
        Measurement.FRAMES_WIDTH to frame.framesWidthIn(wall.width),
        Measurement.FRAME_HEIGHT to frame.boxHeightIn(span.endInclusive - span.start),
        Measurement.FRAMES_FROM_LEFT to frame.leftMargin,
        Measurement.FRAMES_FROM_FLOOR to span.start + frame.bottomMargin,
    )
}

fun WallDesign.framesPlaced(
    frame: PictureFrame,
    measurement: Measurement,
    value: Length,
): PictureFrame? {
    val span = spanOf(frame.region) ?: return null
    return when (measurement) {
        Measurement.FRAMES_WIDTH -> {
            frame.withMargins(frame.leftMargin, wall.width - frame.leftMargin - value)
        }

        Measurement.FRAME_HEIGHT -> {
            frame.copy(topMargin = span.endInclusive - span.start - frame.bottomMargin - value)
        }

        Measurement.FRAMES_FROM_LEFT -> {
            frame.shiftedTo(value)
        }

        Measurement.FRAMES_FROM_FLOOR -> {
            val bottomMargin = value - span.start
            frame.copy(
                bottomMargin = bottomMargin,
                topMargin = frame.topMargin + frame.bottomMargin - bottomMargin,
            )
        }

        else -> {
            null
        }
    }
}

internal fun WallDesign.frameRangeOf(
    frame: PictureFrame,
    measurement: Measurement,
): ClosedRange<Length>? {
    val span = spanOf(frame.region) ?: return null
    val least = PictureFrame.LeastMargin
    return when (measurement) {
        Measurement.WIDE_COLUMN_WIDTH -> {
            frame.wideColumnRangeIn(wall.width)
        }

        Measurement.INNER_BOX_GAP -> {
            frame.innerBoxGapRangeIn(wall.width, span.endInclusive - span.start) ?: least..least
        }

        Measurement.FRAMES_WIDTH -> {
            val narrowest = frame.leastFramesWidth
            narrowest..maxOf(narrowest, wall.width - frame.leftMargin - least)
        }

        Measurement.FRAME_HEIGHT -> {
            val height = span.endInclusive - span.start
            val lowestRow = frame.boxHeightsIn(height).first()
            val shortest = frame.boxHeightIn(height) - lowestRow + frame.smallestBox
            shortest..maxOf(shortest, height - frame.bottomMargin - least)
        }

        Measurement.FRAMES_FROM_LEFT -> {
            least..maxOf(least, frame.leftMargin + frame.rightMargin - least)
        }

        Measurement.FRAMES_FROM_FLOOR -> {
            val lowest = span.start + least
            lowest..maxOf(lowest, span.start + frame.bottomMargin + frame.topMargin - least)
        }

        else -> {
            null
        }
    }
}
