package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length

internal fun Length.scaledBy(ratio: Double): Length {
    val step = Length.inches(0, 1, 16).ticks
    return Length((ticks * ratio / step + ROUNDING_SLACK).toLong() * step)
}

internal fun Length.ratioTo(other: Length): Double = if (other <= Length.Zero) 1.0 else ticks.toDouble() / other.ticks

private const val ROUNDING_SLACK = 1e-6
