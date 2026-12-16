package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId

sealed interface HandleId {
    data class ChairRailHeight(val layer: LayerId) : HandleId
}

data class Handle(
    val id: HandleId,
    val axis: Axis,
    val at: Point,
    val value: Length,
    val range: ClosedRange<Length>,
    val rules: SnapRules,
) {
    fun snap(raw: Length, pull: Length): Snapped {
        val snapped = snap(raw.coerceIn(range), rules, pull)
        return if (snapped.value in range) snapped else Snapped(snapped.value.coerceIn(range), null)
    }
}
