package io.github.jacobpeterson.trimlab.measure

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.UnitSystem
import kotlin.math.roundToLong

data class MeasuredOpening(
    val left: Length,
    val bottom: Length,
    val width: Length,
    val height: Length,
) {
    val top: Length get() = bottom + height

    val reachesFloor: Boolean get() = bottom <= FloorReach

    internal val isSpeck: Boolean get() = width < SpeckSize || height < SpeckSize

    fun snappedFor(units: UnitSystem): MeasuredOpening {
        val step =
            when (units) {
                UnitSystem.IMPERIAL -> Inch
                UnitSystem.METRIC -> Centimetre
            }
        return MeasuredOpening(
            left = left.toNearest(step),
            bottom = if (reachesFloor) Length.Zero else bottom.toNearest(step),
            width = width.toNearest(step),
            height = height.toNearest(step),
        )
    }

    fun keptOn(
        wallWidth: Length,
        wallHeight: Length,
    ): MeasuredOpening {
        val fittedWidth = minOf(width, wallWidth)
        val fittedHeight = minOf(height, wallHeight)
        return MeasuredOpening(
            left = left.coerceIn(Length.Zero, wallWidth - fittedWidth),
            bottom = bottom.coerceIn(Length.Zero, wallHeight - fittedHeight),
            width = fittedWidth,
            height = fittedHeight,
        )
    }

    private companion object {
        val Inch = Length.inches(1)
        val Centimetre = Length.millimetres(10)
        val SpeckSize = Length.inches(2)
        val FloorReach = Length.inches(6)
    }
}

private fun Length.toNearest(step: Length): Length = step * (ticks.toDouble() / step.ticks).roundToLong().toInt()
