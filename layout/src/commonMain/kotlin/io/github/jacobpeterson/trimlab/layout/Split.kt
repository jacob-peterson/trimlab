package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import kotlin.math.abs

internal fun Length.splitFromCentre(parts: Int): List<Length> {
    require(parts > 0) { "cannot split into $parts parts" }
    val base = ticks.floorDiv(parts)
    val leftover = ticks.mod(parts)
    val widened = (0 until parts).sortedBy { abs(2 * it - (parts - 1)) }.take(leftover).toSet()
    return List(parts) { Length(base + if (it in widened) 1 else 0) }
}
