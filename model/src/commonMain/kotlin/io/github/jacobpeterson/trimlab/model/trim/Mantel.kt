package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement

enum class MantelStyle {
    SURROUND,
    BEAM,
}

data class Mantel(
    val style: MantelStyle,
    val legWidth: Length,
    val rise: Length,
    val shelfThickness: Length,
    val shelfOverhang: Length,
    val shelfDepth: Length,
    override val profile: Profile = Profile.FLAT,
) : MoldingSpec {
    override val kind: TrimKind get() = TrimKind.MANTEL

    override val section: List<SectionPoint> get() = profile.casingSection

    override val standards: List<Standard> get() = emptyList()

    val reach: Length
        get() =
            when (style) {
                MantelStyle.SURROUND -> legWidth + shelfOverhang
                MantelStyle.BEAM -> shelfOverhang
            }

    val height: Length get() = rise + shelfThickness

    override val measurements: Map<Measurement, Length>
        get() {
            val shelf =
                mapOf(
                    Measurement.MANTEL_RISE to rise,
                    Measurement.SHELF_THICKNESS to shelfThickness,
                    Measurement.SHELF_OVERHANG to shelfOverhang,
                    Measurement.SHELF_DEPTH to shelfDepth,
                )
            return when (style) {
                MantelStyle.SURROUND -> mapOf(Measurement.MANTEL_LEG_WIDTH to legWidth) + shelf
                MantelStyle.BEAM -> shelf
            }
        }

    fun withStyle(style: MantelStyle): Mantel = of(style, profile)

    override fun withProfile(profile: Profile): Mantel = copy(profile = profile)

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): Mantel? =
        when (measurement) {
            Measurement.MANTEL_LEG_WIDTH -> copy(legWidth = value)
            Measurement.MANTEL_RISE -> copy(rise = value)
            Measurement.SHELF_THICKNESS -> copy(shelfThickness = value)
            Measurement.SHELF_OVERHANG -> copy(shelfOverhang = value)
            Measurement.SHELF_DEPTH -> copy(shelfDepth = value)
            else -> null
        }

    companion object {
        val ShelfClearance = Length.inches(12)

        private val BeamRise = Length.inches(10)
        private val BeamThickness = Length.inches(5, 1, 2)
        private val BeamOverhang = Length.inches(6)

        fun of(
            style: MantelStyle,
            profile: Profile = Profile.FLAT,
        ): Mantel =
            when (style) {
                MantelStyle.SURROUND -> {
                    Mantel(
                        style,
                        legWidth = Lumber.ONE_BY_SIX.face,
                        rise = Lumber.ONE_BY_EIGHT.face,
                        shelfThickness = Length.inches(1, 1, 2),
                        shelfOverhang = Length.inches(2),
                        shelfDepth = Lumber.ONE_BY_EIGHT.face,
                        profile,
                    )
                }

                MantelStyle.BEAM -> {
                    Mantel(
                        style,
                        legWidth = Lumber.ONE_BY_SIX.face,
                        rise = BeamRise,
                        shelfThickness = BeamThickness,
                        shelfOverhang = BeamOverhang,
                        shelfDepth = Lumber.ONE_BY_EIGHT.face,
                        profile,
                    )
                }
            }
    }
}
