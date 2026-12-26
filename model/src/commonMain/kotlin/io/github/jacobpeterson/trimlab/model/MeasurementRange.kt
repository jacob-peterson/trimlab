package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.WainscotSpec

fun WallDesign.rangeOf(
    layer: LayerId,
    measurement: Measurement,
): ClosedRange<Length>? {
    val trim = layer(layer) ?: return null
    val spec = trim.spec
    if (measurement !in measurementsOf(trim)) return null
    return when (spec) {
        is Baseboard -> {
            Length.Zero..minOf(ceiling(), lowestRailBottom() ?: wall.height)
        }

        is ChairRail -> {
            railRangeOf(spec, measurement)
        }

        is Crown -> {
            Length.Zero..wall.height - maxOf(tallestBaseboard(), highestRailTop() ?: Length.Zero)
        }

        is Casing -> {
            Length.Zero..wall.width
        }

        is Mantel -> {
            Length.Zero..wall.reachOf(measurement)
        }

        is Shelves -> {
            Length.Zero..maxOf(Length.Zero, wall.mostFor(spec, measurement))
        }

        is BuiltIn -> {
            builtInRangeOf(fitted(spec), measurement)
        }

        is FurnishingSpec -> {
            furnishingRangeOf(spec, measurement)
        }

        is PanelSpec -> {
            panelRangeOf(spec, measurement)
        }
    }
}

private fun WallDesign.railRangeOf(
    rail: ChairRail,
    measurement: Measurement,
): ClosedRange<Length> {
    val floor = tallestBaseboard()
    val ceiling = ceiling()
    return if (measurement == Measurement.RAIL_HEIGHT) {
        Length.Zero..minOf(rail.centerHeight - floor, ceiling - rail.centerHeight) * 2
    } else {
        floor + rail.railHeight / 2..ceiling - rail.railHeight / 2
    }
}

private fun WallDesign.panelRangeOf(
    spec: PanelSpec,
    measurement: Measurement,
): ClosedRange<Length>? {
    if (spec is WainscotSpec && measurement == Measurement.PANEL_HEIGHT) {
        return spanOf(spec.region)?.let { topRangeOf(spec, it) }
    }
    val span = spanOf(spec) ?: return null
    return Length.Zero..if (measurement.runsAcross) wall.width else span.endInclusive - span.start
}

fun WallDesign.allows(
    layer: LayerId,
    measurement: Measurement,
    value: Length,
): Boolean = (value > Length.Zero || measurement.isPosition) && rangeOf(layer, measurement)?.contains(value) == true

private fun Wall.mostFor(
    shelves: Shelves,
    measurement: Measurement,
): Length =
    when (measurement) {
        Measurement.SHELF_WIDTH -> width - shelves.left
        Measurement.SHELVES_FROM_LEFT -> width - shelves.width
        Measurement.SHELVES_FROM_FLOOR -> height - shelves.height
        Measurement.SHELF_THICKNESS -> shelves.thickness + (height - shelves.top) / shelves.count
        Measurement.SHELF_GAP -> shelves.gap + (height - shelves.top) / maxOf(1, shelves.count - 1)
        else -> width
    }

private fun WallDesign.builtInRangeOf(
    builtIn: BuiltIn,
    measurement: Measurement,
): ClosedRange<Length> =
    when (measurement) {
        Measurement.BUILT_IN_WIDTH -> {
            BuiltIn.LeastWidth..maxOf(BuiltIn.LeastWidth, wall.width - builtIn.left)
        }

        Measurement.BUILT_IN_FROM_LEFT -> {
            Length.Zero..maxOf(Length.Zero, wall.width - builtIn.width)
        }

        Measurement.BUILT_IN_HEIGHT -> {
            builtIn.lowestTop..maxOf(builtIn.lowestTop, ceiling())
        }

        Measurement.CABINET_HEIGHT -> {
            val highest = if (builtIn.hasShelves) builtIn.height - BuiltIn.LeastHeight else ceiling()
            BuiltIn.LeastHeight..maxOf(BuiltIn.LeastHeight, highest)
        }

        else -> {
            Length.Zero..wall.width
        }
    }

private fun WallDesign.furnishingRangeOf(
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

private fun Wall.reachOf(measurement: Measurement): Length = if (measurement in UpTheWall) height else width

private val UpTheWall = setOf(Measurement.MANTEL_RISE, Measurement.SHELF_THICKNESS)

private val Measurement.runsAcross: Boolean
    get() =
        this in
            setOf(
                Measurement.SIDE_MARGIN,
                Measurement.BOX_GAP,
                Measurement.BATTEN_WIDTH,
                Measurement.BATTEN_SPACING,
                Measurement.BEAD_SPACING,
                Measurement.BOARD_WIDTH,
                Measurement.SLAT_WIDTH,
                Measurement.SLAT_GAP,
            )
