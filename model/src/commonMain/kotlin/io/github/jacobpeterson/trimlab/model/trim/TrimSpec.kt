package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement

sealed interface TrimSpec {
    val kind: TrimKind

    val profile: Profile

    val standards: List<Standard>

    val bottom: Length

    val top: Length

    val measurements: Map<Measurement, Length>

    fun withMeasurement(measurement: Measurement, value: Length): TrimSpec?
}
