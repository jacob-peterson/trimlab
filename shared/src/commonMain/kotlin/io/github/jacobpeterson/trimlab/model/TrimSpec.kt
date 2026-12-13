package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length

/** The cross-section of a piece of trim. Profiles only change shading for now. */
enum class Profile {
    FLAT,
    BEVELED,
    ROUNDED,
    COLONIAL,
}

/** What a [TrimLayer] is made of, and the measurements that place it on the wall. */
sealed interface TrimSpec {
    val profile: Profile
}

/** Trim along the floor, from the floor up to [height]. */
data class Baseboard(val height: Length, override val profile: Profile = Profile.FLAT) : TrimSpec

/**
 * A rail running level around the wall, [railHeight] tall and centred
 * [centerHeight] above the floor.
 */
data class ChairRail(
    val centerHeight: Length,
    val railHeight: Length,
    override val profile: Profile = Profile.FLAT,
) : TrimSpec {
    /** The height of the underside of the rail. */
    val bottom: Length get() = centerHeight - railHeight / 2

    /** The height of the top of the rail. */
    val top: Length get() = bottom + railHeight

    companion object {
        /** A chair rail centred a third of the way up [wall], the usual spot. */
        fun forWall(wall: Wall, railHeight: Length, profile: Profile = Profile.FLAT): ChairRail =
            ChairRail(wall.height / 3, railHeight, profile)
    }
}
