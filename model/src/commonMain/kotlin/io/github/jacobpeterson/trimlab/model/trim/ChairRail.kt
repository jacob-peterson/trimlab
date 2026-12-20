package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

data class ChairRail(
    val centerHeight: Length,
    val railHeight: Length,
    override val profile: Profile = Profile.COLONIAL,
) : RunSpec {
    override val kind: TrimKind get() = TrimKind.CHAIR_RAIL

    override val standards: List<Standard> get() = Standards

    val bottom: Length get() = centerHeight - railHeight / 2

    val top: Length get() = bottom + railHeight

    override fun bottomOn(wall: Wall): Length = bottom

    override fun topOn(wall: Wall): Length = top

    override val measurements: Map<Measurement, Length>
        get() = mapOf(Measurement.RAIL_CENTER_HEIGHT to centerHeight, Measurement.RAIL_HEIGHT to railHeight)

    override fun withProfile(profile: Profile): ChairRail = copy(profile = profile)

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): ChairRail? =
        when (measurement) {
            Measurement.RAIL_CENTER_HEIGHT -> copy(centerHeight = value)
            Measurement.RAIL_HEIGHT -> copy(railHeight = value)
            else -> null
        }

    companion object {
        val StandardCenterHeight = Standard.WallHeightFraction(Measurement.RAIL_CENTER_HEIGHT, 1, 3)

        val DefaultRailHeight = Length.inches(2, 1, 2)

        private val Standards: List<Standard> = listOf(StandardCenterHeight)

        fun forWall(
            wall: Wall,
            railHeight: Length = DefaultRailHeight,
            profile: Profile = Profile.COLONIAL,
        ): ChairRail = ChairRail(StandardCenterHeight.valueOn(wall), railHeight, profile)
    }
}
