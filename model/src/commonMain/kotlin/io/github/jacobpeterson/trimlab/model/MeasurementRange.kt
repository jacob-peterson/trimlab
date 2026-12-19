package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail

fun WallDesign.rangeOf(layer: LayerId, measurement: Measurement): ClosedRange<Length>? {
    val spec = layer(layer)?.spec ?: return null
    if (measurement !in spec.measurements) return null
    return when (spec) {
        is Baseboard -> Length.Zero..minOf(wall.height, lowestRailBottom() ?: wall.height)
        is ChairRail -> {
            val floor = tallestBaseboard()
            when (measurement) {
                Measurement.RAIL_HEIGHT ->
                    Length.Zero..minOf(spec.centerHeight - floor, wall.height - spec.centerHeight) * 2
                else -> floor + spec.railHeight / 2..wall.height - spec.railHeight / 2
            }
        }
    }
}

fun WallDesign.allows(layer: LayerId, measurement: Measurement, value: Length): Boolean =
    value > Length.Zero && rangeOf(layer, measurement)?.contains(value) == true

private fun WallDesign.tallestBaseboard(): Length =
    layers.mapNotNull { (it.spec as? Baseboard)?.height }.maxOrNull()?.coerceAtLeast(Length.Zero) ?: Length.Zero

private fun WallDesign.lowestRailBottom(): Length? =
    layers.mapNotNull { (it.spec as? ChairRail)?.takeIf { rail -> rail.railHeight > Length.Zero }?.bottom }.minOrNull()
