package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.trim.Standard
import kotlin.math.absoluteValue

sealed interface Guide {
    val at: Length

    data class FromStandard(
        val standard: Standard,
        override val at: Length,
    ) : Guide

    data class FromGeometry(
        val geometry: Geometry,
        override val at: Length,
    ) : Guide
}

enum class Geometry {
    EQUAL_MARGIN_AND_GAP,
    STUD_MARK,
    STUD_SPACING,
    CENTRED,
    EQUAL_ROWS,
    EQUAL_COLUMNS,
    UPPER_THIRD,
    CEILING,
    CEILING_HEIGHT,
    CENTRE_BEAD,
    FLOOR,
    EYE_LEVEL,
    STANDING,
    WALL_EDGE,
    IN_LINE,
    SQUARE,
    FIRE_CLEARANCE,
}

val StudSpacing: Length = Length.inches(16)

internal fun studMarksIn(range: ClosedRange<Length>): List<Guide> =
    generateSequence(StudSpacing) { it + StudSpacing }
        .takeWhile { it <= range.endInclusive }
        .filter { it in range }
        .map { Guide.FromGeometry(Geometry.STUD_MARK, it) }
        .toList()

data class SnapRules(
    val grid: Precision,
    val magnets: List<Guide> = emptyList(),
    val step: Length = Length(grid.stepTicks),
) {
    fun snap(
        raw: Length,
        pull: Length,
    ): Snapped {
        val magnet =
            magnets
                .filter { distance(it.at, raw) <= pull }
                .minByOrNull { distance(it.at, raw) }
        return if (magnet != null) Snapped(magnet.at, magnet) else Snapped(raw.roundToStep(), null)
    }

    private fun Length.roundToStep(): Length {
        if (step.ticks == grid.stepTicks) return roundTo(grid)
        return Length((ticks + step.ticks / 2).floorDiv(step.ticks) * step.ticks)
    }
}

data class Snapped(
    val value: Length,
    val guide: Guide?,
)

val UnitSystem.snapGrid: Precision
    get() =
        when (this) {
            UnitSystem.IMPERIAL -> Precision.Sixteenth
            UnitSystem.METRIC -> Precision.Millimetre
        }

private fun distance(
    a: Length,
    b: Length,
): Length = Length((a.ticks - b.ticks).absoluteValue)
