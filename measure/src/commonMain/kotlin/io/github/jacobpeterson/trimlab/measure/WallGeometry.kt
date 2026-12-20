package io.github.jacobpeterson.trimlab.measure

import io.github.jacobpeterson.tapeline.Length
import kotlin.math.abs
import kotlin.math.roundToLong

data class WallMeasurement(
    val width: Length,
    val height: Length,
)

object WallGeometry {
    fun measure(points: WallPoints): WallMeasurement {
        val axes = WallAxes(points.wallNormal)
        return WallMeasurement(
            width = metres(abs((points.right - points.left) dot axes.across)),
            height = metres(abs((points.ceiling - points.floor) dot axes.up)),
        )
    }

    fun metres(value: Double): Length = Length((value * TICKS_PER_METRE).roundToLong())

    private const val TICKS_PER_METRE = 320_000
}

internal class WallAxes(
    normal: Vec3,
) {
    val across: Vec3
    val up: Vec3

    init {
        val facing = normal.normalized()
        val level = Vec3.Up cross facing
        require(level.length > MIN_TILT) { "a wall's normal can't point up or down, was $normal" }
        across = level.normalized()
        up = (facing cross across).normalized()
    }

    private companion object {
        const val MIN_TILT = 0.1
    }
}
