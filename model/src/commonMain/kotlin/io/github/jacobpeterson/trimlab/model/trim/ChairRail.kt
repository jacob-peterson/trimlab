package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

data class ChairRail(
    val centerHeight: Length,
    val railHeight: Length,
    override val profile: Profile = Profile.FLAT,
) : TrimSpec {
    val bottom: Length get() = centerHeight - railHeight / 2

    val top: Length get() = bottom + railHeight

    override val standards: List<Standard> get() = Standards

    companion object {
        val StandardCenterHeight = Standard.WallHeightFraction(Measurement.RAIL_CENTER_HEIGHT, 1, 3)

        val Standards: List<Standard> = listOf(StandardCenterHeight)

        fun forWall(wall: Wall, railHeight: Length, profile: Profile = Profile.FLAT): ChairRail =
            ChairRail(StandardCenterHeight.valueOn(wall), railHeight, profile)
    }
}
