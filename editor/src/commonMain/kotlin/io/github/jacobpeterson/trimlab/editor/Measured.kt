package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.measure.MeasuredOpening
import io.github.jacobpeterson.trimlab.measure.WallMeasurement
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.freshOpeningId
import io.github.jacobpeterson.trimlab.model.overlaps

val MeasuredOpening.kind: OpeningKind get() = if (reachesFloor) OpeningKind.DOOR else OpeningKind.WINDOW

fun WallMeasurement.roundedFor(units: UnitSystem): WallMeasurement {
    val precision =
        when (units) {
            UnitSystem.IMPERIAL -> Precision.Sixteenth
            UnitSystem.METRIC -> Precision.Millimetre
        }
    val wallWidth = width.roundTo(precision)
    val wallHeight = height.roundTo(precision)
    return WallMeasurement(
        wallWidth,
        wallHeight,
        openings.map { it.snappedFor(units).keptOn(wallWidth, wallHeight) },
    )
}

fun WallDesign.measuredAs(measurement: WallMeasurement): WallDesign {
    val rounded = measurement.roundedFor(units)
    val resized = copy(wall = Wall(rounded.width, rounded.height)).withoutOpeningsAt(rounded.openings)
    return rounded.openings.fold(resized) { design, opening ->
        design.copy(openings = design.openings + opening.placedOn(design))
    }
}

private fun WallDesign.withoutOpeningsAt(measured: List<MeasuredOpening>): WallDesign {
    val scanned = measured.map { it.placedOn(this) }
    val replaced = openings.filter { old -> old.kind != OpeningKind.OUTLET && scanned.any { it.overlaps(old) } }
    return copy(openings = openings - replaced.toSet())
}

private fun MeasuredOpening.placedOn(design: WallDesign) =
    Opening(design.freshOpeningId(kind), kind, left = left, width = width, height = height, bottom = bottom)
