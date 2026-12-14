package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length

enum class Profile {
    FLAT,
    BEVELED,
    ROUNDED,
    COLONIAL,
}

sealed interface TrimSpec {
    val profile: Profile
}

data class Baseboard(val height: Length, override val profile: Profile = Profile.FLAT) : TrimSpec

data class ChairRail(
    val centerHeight: Length,
    val railHeight: Length,
    override val profile: Profile = Profile.FLAT,
) : TrimSpec {
    val bottom: Length get() = centerHeight - railHeight / 2

    val top: Length get() = bottom + railHeight

    companion object {
        fun forWall(wall: Wall, railHeight: Length, profile: Profile = Profile.FLAT): ChairRail =
            ChairRail(wall.height / 3, railHeight, profile)
    }
}
