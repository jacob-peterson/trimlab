package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.model.UnitSystem
import kotlin.math.absoluteValue

enum class GuideKind {
    ONE_THIRD_HEIGHT,
}

data class Guide(val kind: GuideKind, val at: Length)

data class SnapRules(val grid: Precision, val magnets: List<Guide> = emptyList())

data class Snapped(val value: Length, val guide: Guide?)

fun snap(raw: Length, rules: SnapRules, pull: Length): Snapped {
    val magnet = rules.magnets
        .filter { distance(it.at, raw) <= pull }
        .minByOrNull { distance(it.at, raw) }
    return if (magnet != null) Snapped(magnet.at, magnet) else Snapped(raw.roundTo(rules.grid), null)
}

val UnitSystem.snapGrid: Precision
    get() = when (this) {
        UnitSystem.IMPERIAL -> Precision.Sixteenth
        UnitSystem.METRIC -> Precision.Millimetre
    }

private fun distance(a: Length, b: Length): Length = Length((a.ticks - b.ticks).absoluteValue)
