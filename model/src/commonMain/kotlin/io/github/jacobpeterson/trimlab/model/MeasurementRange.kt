package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown

fun WallDesign.rangeOf(layer: LayerId, measurement: Measurement): ClosedRange<Length>? {
    val spec = layer(layer)?.spec ?: return null
    if (measurement !in spec.measurements) return null
    return when (spec) {
        is Baseboard -> Length.Zero..minOf(ceiling(), lowestRailBottom() ?: wall.height)
        is ChairRail -> {
            val floor = tallestBaseboard()
            val ceiling = ceiling()
            when (measurement) {
                Measurement.RAIL_HEIGHT ->
                    Length.Zero..minOf(spec.centerHeight - floor, ceiling - spec.centerHeight) * 2
                else -> floor + spec.railHeight / 2..ceiling - spec.railHeight / 2
            }
        }
        is Crown -> Length.Zero..wall.height - maxOf(tallestBaseboard(), highestRailTop() ?: Length.Zero)
    }
}

fun WallDesign.allows(layer: LayerId, measurement: Measurement, value: Length): Boolean =
    value > Length.Zero && rangeOf(layer, measurement)?.contains(value) == true

fun WallDesign.ceiling(): Length =
    layers.mapNotNull { (it.spec as? Crown)?.takeIf { crown -> crown.drop > Length.Zero }?.bottomOn(wall) }.minOrNull()
        ?.coerceAtMost(wall.height)
        ?: wall.height

private fun WallDesign.tallestBaseboard(): Length =
    layers.mapNotNull { (it.spec as? Baseboard)?.height }.maxOrNull()?.coerceAtLeast(Length.Zero) ?: Length.Zero

private fun WallDesign.rails(): List<ChairRail> =
    layers.mapNotNull { (it.spec as? ChairRail)?.takeIf { rail -> rail.railHeight > Length.Zero } }

private fun WallDesign.lowestRailBottom(): Length? = rails().minOfOrNull { it.bottom }

private fun WallDesign.highestRailTop(): Length? = rails().maxOfOrNull { it.top }
