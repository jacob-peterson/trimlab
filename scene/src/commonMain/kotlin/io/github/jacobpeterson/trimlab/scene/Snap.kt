package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.model.UnitSystem
import kotlin.math.absoluteValue

enum class GuideKind {
    ONE_THIRD_HEIGHT,
}

/** A named length that a dragged value is pulled onto. */
data class Guide(val kind: GuideKind, val at: Length)

/** Where a dragged value may land: on any [magnets] close enough, and otherwise on the [grid]. */
data class SnapRules(val grid: Precision, val magnets: List<Guide> = emptyList())

/** A snapped [value], with the [guide] it landed on, or null if it landed on the grid. */
data class Snapped(val value: Length, val guide: Guide?)

/**
 * [raw] moved onto the closest magnet no further than [pull] from it, or
 * failing that rounded to the grid. Magnets win over the grid, so a guide
 * that is off the grid still catches the value exactly.
 */
fun snap(raw: Length, rules: SnapRules, pull: Length): Snapped {
    val magnet = rules.magnets
        .filter { distance(it.at, raw) <= pull }
        .minByOrNull { distance(it.at, raw) }
    return if (magnet != null) Snapped(magnet.at, magnet) else Snapped(raw.roundTo(rules.grid), null)
}

/** The grid drags snap to: 1/16" for imperial designs and 1 mm for metric ones. */
val UnitSystem.snapGrid: Precision
    get() = when (this) {
        UnitSystem.IMPERIAL -> Precision.Sixteenth
        UnitSystem.METRIC -> Precision.Millimetre
    }

private fun distance(a: Length, b: Length): Length = Length((a.ticks - b.ticks).absoluteValue)
