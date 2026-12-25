package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Wall

data class Casing(
    val width: Length,
    override val profile: Profile = Profile.COLONIAL,
) : MoldingSpec {
    override val kind: TrimKind get() = TrimKind.CASING

    override val section: List<SectionPoint> get() = profile.casingSection

    override val standards: List<Standard> get() = Standards

    override val measurements: Map<Measurement, Length> get() = mapOf(Measurement.CASING_WIDTH to width)

    override fun withProfile(profile: Profile): Casing = copy(profile = profile)

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): Casing? =
        when (measurement) {
            Measurement.CASING_WIDTH -> copy(width = value)
            else -> null
        }

    companion object {
        val Cased: Set<OpeningKind> = setOf(OpeningKind.DOOR, OpeningKind.DOORWAY, OpeningKind.WINDOW)

        val StockWidths =
            Standard.StockSizes(
                Measurement.CASING_WIDTH,
                sizes =
                    listOf(
                        Length.inches(2, 1, 4),
                        Length.inches(2, 1, 2),
                        Length.inches(3, 1, 4),
                        Length.inches(3, 1, 2),
                    ),
                default = Length.inches(2, 1, 4),
            )

        private val Standards: List<Standard> = listOf(StockWidths)

        fun forWall(
            wall: Wall,
            profile: Profile = Profile.COLONIAL,
        ): Casing = Casing(StockWidths.valueOn(wall), profile)
    }
}
