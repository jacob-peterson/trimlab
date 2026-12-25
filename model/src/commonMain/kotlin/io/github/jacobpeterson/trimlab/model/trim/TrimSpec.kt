package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

sealed interface TrimSpec {
    val kind: TrimKind

    val profile: Profile

    val section: List<SectionPoint> get() = profile.crossSection

    val standards: List<Standard>

    val measurements: Map<Measurement, Length>

    fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): TrimSpec?
}

sealed interface MoldingSpec : TrimSpec {
    val mostCommonProfiles: List<Profile> get() = Profile.entries

    fun withProfile(profile: Profile): MoldingSpec
}

sealed interface RunSpec : MoldingSpec {
    fun bottomOn(wall: Wall): Length

    fun topOn(wall: Wall): Length

    override fun withProfile(profile: Profile): RunSpec
}

sealed interface PanelSpec : TrimSpec {
    val region: Region

    fun withRegion(region: Region): PanelSpec
}

sealed interface WainscotSpec : PanelSpec {
    val top: Length?

    val lowestTop: Length

    fun withTop(top: Length?): WainscotSpec

    companion object {
        val StandardTop = Standard.WallHeightFraction(Measurement.PANEL_HEIGHT, 1, 2)
    }
}
