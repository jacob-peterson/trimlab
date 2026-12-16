package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.oneThirdHeight

data class ChairRail(
    val centerHeight: Length,
    val railHeight: Length,
    override val profile: Profile = Profile.FLAT,
) : TrimSpec {
    val bottom: Length get() = centerHeight - railHeight / 2

    val top: Length get() = bottom + railHeight

    companion object {
        fun forWall(wall: Wall, railHeight: Length, profile: Profile = Profile.FLAT): ChairRail =
            ChairRail(wall.oneThirdHeight, railHeight, profile)
    }
}
