package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.measure.WallMeasurement
import io.github.jacobpeterson.trimlab.model.UnitSystem

fun WallMeasurement.roundedFor(units: UnitSystem): WallMeasurement {
    val precision =
        when (units) {
            UnitSystem.IMPERIAL -> Precision.Sixteenth
            UnitSystem.METRIC -> Precision.Millimetre
        }
    return WallMeasurement(width.roundTo(precision), height.roundTo(precision))
}
