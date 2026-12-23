package io.github.jacobpeterson.trimlab.measure

import kotlin.math.abs

private const val MAX_DRIFT = 0.05

data class FlatSurface(
    val point: Vec3,
    val normal: Vec3,
) {
    fun distanceTo(other: Vec3): Double = abs((other - point) dot normal)
}

fun hasDrifted(
    distanceBefore: Double,
    distanceNow: Double,
): Boolean = abs(distanceNow - distanceBefore) > distanceBefore * MAX_DRIFT
