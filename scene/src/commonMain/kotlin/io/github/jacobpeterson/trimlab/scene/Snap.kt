package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.trim.Standard
import kotlin.math.absoluteValue

sealed interface Guide {
    val at: Length

    data class FromStandard(val standard: Standard, override val at: Length) : Guide

    data class FromGeometry(val geometry: Geometry, override val at: Length) : Guide
}

enum class Geometry {
    EQUAL_MARGIN_AND_GAP,
}

data class SnapRules(val grid: Precision, val magnets: List<Guide> = emptyList()) {
    fun snap(raw: Length, pull: Length): Snapped {
        val magnet = magnets
            .filter { distance(it.at, raw) <= pull }
            .minByOrNull { distance(it.at, raw) }
        return if (magnet != null) Snapped(magnet.at, magnet) else Snapped(raw.roundTo(grid), null)
    }
}

data class Snapped(val value: Length, val guide: Guide?)

val UnitSystem.snapGrid: Precision
    get() = when (this) {
        UnitSystem.IMPERIAL -> Precision.Sixteenth
        UnitSystem.METRIC -> Precision.Millimetre
    }

private fun distance(a: Length, b: Length): Length = Length((a.ticks - b.ticks).absoluteValue)
