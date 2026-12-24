package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.trimlab.model.PhotoLight
import kotlin.math.hypot
import kotlin.math.sqrt

data class LightDirection(
    val fromRight: Double,
    val fromAbove: Double,
) {
    internal val outOfWall: Double get() = sqrt(1 - fromRight * fromRight - fromAbove * fromAbove)

    fun chosen(light: PhotoLight): LightDirection =
        when (light) {
            PhotoLight.AUTO -> this
            PhotoLight.LEFT -> leaning(-1.0)
            PhotoLight.ABOVE -> Above
            PhotoLight.RIGHT -> leaning(1.0)
        }

    companion object {
        private const val SLANT = 0.64
        val Above = LightDirection(0.0, SLANT)

        fun leaning(right: Double): LightDirection {
            val lean = right.coerceIn(-1.0, 1.0)
            val length = hypot(lean, 1.0)
            return LightDirection(SLANT * lean / length, SLANT / length)
        }
    }
}
