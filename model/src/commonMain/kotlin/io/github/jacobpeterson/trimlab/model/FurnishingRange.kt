package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.HungSpec
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.ratioTo
import io.github.jacobpeterson.trimlab.model.trim.scaledBy

internal fun WallDesign.furnishingRangeOf(
    furnishing: FurnishingSpec,
    measurement: Measurement,
): ClosedRange<Length> =
    when (measurement) {
        Measurement.FURNISHING_FROM_LEFT -> Length.Zero..maxOf(Length.Zero, wall.width - furnishing.width)
        Measurement.FURNISHING_FROM_FLOOR -> Length.Zero..maxOf(Length.Zero, wall.height - furnishing.height)
        else -> sizeRangeOf(furnishing, measurement)
    }

private fun WallDesign.sizeRangeOf(
    furnishing: FurnishingSpec,
    measurement: Measurement,
): ClosedRange<Length> =
    when (furnishing) {
        is Television -> Television.LeastScreen..largestScreen(furnishing)
        is Speakers -> Length.Zero..mostFor(furnishing, measurement)
        is HungSpec -> Length.Zero..mostFor(furnishing, measurement)
        is Sconces -> Length.Zero..mostFor(furnishing, measurement)
        is Vase -> Vase.LeastHeight..maxOf(Vase.LeastHeight, tallest(furnishing))
    }

private fun WallDesign.largestScreen(television: Television): Length {
    val widest = minOf(roomAround(television), television.mostWidth(wall.height - television.bottom))
    return maxOf(Television.LeastScreen, television.widestScreenIn(widest))
}

private fun WallDesign.mostFor(
    speakers: Speakers,
    measurement: Measurement,
): Length {
    val room = roomAround(speakers)
    val most =
        when (measurement) {
            Measurement.FURNISHING_HEIGHT -> wall.height - speakers.bottom
            Measurement.FURNISHING_GAP -> room - speakers.speakerWidth * 2
            else -> if (speakers.isPair) (room - speakers.gap) / 2 else room
        }
    return maxOf(Length.Zero, most)
}

private fun WallDesign.roomAround(furnishing: FurnishingSpec): Length =
    minOf(furnishing.centre, wall.width - furnishing.centre) * 2

private fun WallDesign.mostFor(
    art: HungSpec,
    measurement: Measurement,
): Length {
    val (columns, rows) = art.arrangement.columns to art.arrangement.rows
    val across = roomAround(art)
    val up = wall.height - art.bottom
    val most =
        when (measurement) {
            Measurement.FURNISHING_WIDTH -> {
                (across - art.hanging.gapsAcross) / columns
            }

            Measurement.FURNISHING_HEIGHT -> {
                (up - art.hanging.gapsUp) / rows
            }

            else -> {
                listOfNotNull(
                    ((across - art.frameWidth * columns) / (columns - 1).coerceAtLeast(1)),
                    ((up - art.frameHeight * rows) / (rows - 1).coerceAtLeast(1)).takeIf { rows > 1 },
                ).min()
            }
        }
    return maxOf(Length.Zero, most)
}

private fun WallDesign.mostFor(
    sconces: Sconces,
    measurement: Measurement,
): Length {
    val room = roomAround(sconces)
    val most =
        if (measurement == Measurement.FURNISHING_GAP) {
            room - sconces.fixtureWidth * 2
        } else {
            val each = if (sconces.isPair) (room - sconces.gap) / 2 else room
            minOf(wall.height - sconces.bottom, sconces.height.scaledBy(each.ratioTo(sconces.fixtureWidth)))
        }
    return maxOf(Length.Zero, most)
}

private fun WallDesign.tallest(vase: Vase): Length =
    vase.vaseHeight.scaledBy(
        minOf((wall.height - vase.bottom).ratioTo(vase.height), roomAround(vase).ratioTo(vase.width)),
    )
