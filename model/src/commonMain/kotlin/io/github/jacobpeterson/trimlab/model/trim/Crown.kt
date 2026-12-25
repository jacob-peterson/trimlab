package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

data class Crown(
    val drop: Length,
    override val profile: Profile = Profile.COLONIAL,
) : RunSpec {
    override val kind: TrimKind get() = TrimKind.CROWN

    override val section: List<SectionPoint> get() = profile.crownSection

    override val mostCommonProfiles: List<Profile> get() =
        (
            listOf(
                Profile.COLONIAL,
                Profile.COVE,
            ) + Profile.entries
        ).distinct()

    override val standards: List<Standard> get() = Standards

    override fun bottomOn(wall: Wall): Length = wall.height - drop

    override fun topOn(wall: Wall): Length = wall.height

    override val measurements: Map<Measurement, Length> get() = mapOf(Measurement.CROWN_DROP to drop)

    override fun withProfile(profile: Profile): Crown = copy(profile = profile)

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): Crown? =
        when (measurement) {
            Measurement.CROWN_DROP -> copy(drop = value)
            else -> null
        }

    companion object {
        val StockDrops =
            Standard.StockSizes(
                Measurement.CROWN_DROP,
                sizes =
                    listOf(
                        Length.inches(2, 1, 4),
                        Length.inches(3, 1, 4),
                        Length.inches(3, 5, 8),
                        Length.inches(4, 1, 4),
                        Length.inches(4, 5, 8),
                        Length.inches(5, 1, 4),
                        Length.inches(6, 5, 8),
                        Length.inches(7, 1, 4),
                    ),
                default = Length.inches(3, 5, 8),
            )

        private val Standards: List<Standard> = listOf(StockDrops)

        fun forWall(
            wall: Wall,
            profile: Profile = Profile.COLONIAL,
        ): Crown = Crown(StockDrops.valueOn(wall), profile)
    }
}
