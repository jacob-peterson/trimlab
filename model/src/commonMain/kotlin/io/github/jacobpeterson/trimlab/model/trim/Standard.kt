package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

sealed interface Standard {
    val measurement: Measurement

    fun valueOn(wall: Wall): Length

    data class WallHeightFraction(
        override val measurement: Measurement,
        val numerator: Int,
        val denominator: Int,
    ) : Standard {
        override fun valueOn(wall: Wall): Length = wall.height * numerator / denominator
    }

    data class StockSizes(
        override val measurement: Measurement,
        val sizes: List<Length>,
        val default: Length,
    ) : Standard {
        init {
            require(default in sizes) { "default $default is not one of the sizes $sizes" }
        }

        override fun valueOn(wall: Wall): Length = default
    }
}
