package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

data class Baseboard(val height: Length, override val profile: Profile = Profile.FLAT) : TrimSpec {
    override val standards: List<Standard> get() = Standards

    companion object {
        val StockHeights = Standard.StockSizes(
            Measurement.BASEBOARD_HEIGHT,
            sizes = listOf(
                Length.inches(3, 1, 4),
                Length.inches(4, 1, 4),
                Length.inches(5, 1, 4),
                Length.inches(7, 1, 4),
            ),
            default = Length.inches(4, 1, 4),
        )

        val Standards: List<Standard> = listOf(StockHeights)

        fun forWall(wall: Wall, profile: Profile = Profile.FLAT): Baseboard =
            Baseboard(StockHeights.valueOn(wall), profile)
    }
}
