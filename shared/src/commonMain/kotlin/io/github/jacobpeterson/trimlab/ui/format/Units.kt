package io.github.jacobpeterson.trimlab.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.tapeline.UnitSystem as TapelineUnits

internal val UnitSystem.displayName: String
    get() =
        when (this) {
            UnitSystem.IMPERIAL -> "Inches"
            UnitSystem.METRIC -> "Millimetres"
        }

@Composable
internal fun rememberFormat(units: UnitSystem): MeasurementFormat =
    remember(units) { MeasurementFormat(system = units.toTapeline()) }

private fun UnitSystem.toTapeline(): TapelineUnits =
    when (this) {
        UnitSystem.IMPERIAL -> TapelineUnits.Imperial
        UnitSystem.METRIC -> TapelineUnits.Metric
    }
