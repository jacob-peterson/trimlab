package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId

/** The measurement a [Handle] changes. */
sealed interface HandleId {
    data class ChairRailHeight(val layer: LayerId) : HandleId
}

/**
 * A grip at [at] that is dragged along [axis] to set [value], a length kept
 * within [range] so that dragging alone never makes the design invalid.
 * Dragged values land where its [rules] say.
 */
data class Handle(
    val id: HandleId,
    val axis: Axis,
    val at: Point,
    val value: Length,
    val range: ClosedRange<Length>,
    val rules: SnapRules,
) {
    /** Where a drag to [raw] lands: snapped by the [rules] with magnets reaching [pull], and never outside the [range]. */
    fun snap(raw: Length, pull: Length): Snapped {
        val snapped = snap(raw.coerceIn(range), rules, pull)
        return if (snapped.value in range) snapped else Snapped(snapped.value.coerceIn(range), null)
    }
}
