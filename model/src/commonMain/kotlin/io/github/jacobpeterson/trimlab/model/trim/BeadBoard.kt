package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

data class BeadBoard(
    val beadSpacing: Length,
    val boardWidth: Length,
    val capHeight: Length,
    override val region: Region = Region.BELOW_RAIL,
    override val profile: Profile = Profile.FLAT,
    override val top: Length? = null,
) : WainscotSpec {
    override val kind: TrimKind get() = TrimKind.BEAD_BOARD

    override val standards: List<Standard> get() = Standards

    override fun withRegion(region: Region): BeadBoard = copy(region = region)

    override fun withTop(top: Length?): BeadBoard = copy(top = top)

    override val lowestTop: Length get() = capHeight + DefaultBoardWidth

    override val measurements: Map<Measurement, Length>
        get() =
            mapOf(
                Measurement.BEAD_SPACING to beadSpacing,
                Measurement.BOARD_WIDTH to boardWidth,
                Measurement.CAP_HEIGHT to capHeight,
            )

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): BeadBoard? =
        when (measurement) {
            Measurement.PANEL_HEIGHT -> withTop(value)
            Measurement.BEAD_SPACING -> copy(beadSpacing = value)
            Measurement.BOARD_WIDTH -> copy(boardWidth = value)
            Measurement.CAP_HEIGHT -> copy(capHeight = value)
            else -> null
        }

    companion object {
        val DefaultBeadSpacing = Length.inches(1, 3, 4)

        val DefaultBoardWidth = Length.inches(3, 1, 2)

        val StockCaps =
            Standard.StockSizes(
                Measurement.CAP_HEIGHT,
                sizes = CapHeights,
                default = Length.inches(1, 1, 2),
            )

        val DefaultCapHeight = StockCaps.default

        private val Standards: List<Standard> = listOf(WainscotSpec.StandardTop, StockCaps)

        fun forWall(
            wall: Wall,
            region: Region = Region.BELOW_RAIL,
            profile: Profile = Profile.FLAT,
        ): BeadBoard =
            BeadBoard(
                DefaultBeadSpacing,
                DefaultBoardWidth,
                DefaultCapHeight,
                region,
                profile,
                top = WainscotSpec.StandardTop.valueOn(wall),
            )
    }
}
