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
 */
data class Handle(
    val id: HandleId,
    val axis: Axis,
    val at: Point,
    val value: Length,
    val range: ClosedRange<Length>,
)
