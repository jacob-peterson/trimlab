package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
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
            val floor = tallestBaseboard()
            val ceiling = ceiling()
            when (measurement) {
                Measurement.RAIL_HEIGHT -> {
                    Length.Zero..minOf(spec.centerHeight - floor, ceiling - spec.centerHeight) * 2
                }

                else -> {
                    floor + spec.railHeight / 2..ceiling - spec.railHeight / 2
                }
            }
        }

        is Crown -> {
            Length.Zero..wall.height - maxOf(tallestBaseboard(), highestRailTop() ?: Length.Zero)
        }

        is Casing -> {
            Length.Zero..wall.width
        }

        is Mantel -> {
            Length.Zero..if (measurement in UpTheWall) wall.height else wall.width
        }

        is PanelSpec -> {
            panelRangeOf(spec, measurement)
        }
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
): Boolean = value > Length.Zero && rangeOf(layer, measurement)?.contains(value) == true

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
