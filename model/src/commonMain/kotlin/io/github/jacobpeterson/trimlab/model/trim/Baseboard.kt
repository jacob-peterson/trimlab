package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

data class Baseboard(
    val height: Length,
    override val profile: Profile = Profile.COLONIAL,
) : RunSpec {
    override val kind: TrimKind get() = TrimKind.BASEBOARD

    override val standards: List<Standard> get() = Standards

    override val section: List<SectionPoint> get() = profile.baseboardSection

    override fun bottomOn(wall: Wall): Length = Length.Zero

    override fun topOn(wall: Wall): Length = height

    override val measurements: Map<Measurement, Length> get() = mapOf(Measurement.BASEBOARD_HEIGHT to height)

    override fun withProfile(profile: Profile): Baseboard = copy(profile = profile)

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): Baseboard? =
        when (measurement) {
            Measurement.BASEBOARD_HEIGHT -> copy(height = value)
            else -> null
        }

    companion object {
        val StockHeights =
            Standard.StockSizes(
                Measurement.BASEBOARD_HEIGHT,
                sizes =
                    listOf(
                        Length.inches(3, 1, 4),
                        Length.inches(4, 1, 4),
                        Length.inches(5, 1, 4),
                        Length.inches(7, 1, 4),
                    ),
                default = Length.inches(4, 1, 4),
            )

        private val Standards: List<Standard> = listOf(StockHeights)

        fun forWall(
            wall: Wall,
            profile: Profile = Profile.COLONIAL,
        ): Baseboard = Baseboard(StockHeights.valueOn(wall), profile)
    }
}
