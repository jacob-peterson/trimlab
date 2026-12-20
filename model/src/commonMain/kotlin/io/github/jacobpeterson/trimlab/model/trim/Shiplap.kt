package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

data class Shiplap(
    val boardFace: Length,
    val gap: Length,
    val balance: Balance = Balance.SPLIT,
    override val region: Region = Region.FULL_HEIGHT,
    override val profile: Profile = Profile.FLAT,
) : PanelSpec {
    override val kind: TrimKind get() = TrimKind.SHIPLAP

    override val standards: List<Standard> get() = Standards

    override fun withRegion(region: Region): Shiplap = copy(region = region)

    override val measurements: Map<Measurement, Length>
        get() = mapOf(Measurement.BOARD_FACE to boardFace, Measurement.BOARD_GAP to gap)

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): Shiplap? =
        when (measurement) {
            Measurement.BOARD_FACE -> copy(boardFace = value)
            Measurement.BOARD_GAP -> copy(gap = value)
            else -> null
        }

    companion object {
        val DefaultBoardFace = Length.inches(5, 1, 4)

        val StockGaps =
            Standard.StockSizes(
                Measurement.BOARD_GAP,
                sizes =
                    listOf(
                        Length.inches(0, 1, 16),
                        Length.inches(0, 1, 8),
                        Length.inches(0, 3, 16),
                        Length.inches(0, 1, 4),
                    ),
                default = Length.inches(0, 1, 8),
            )

        val DefaultGap = StockGaps.default

        private val Standards: List<Standard> = listOf(StockGaps)

        @Suppress("UnusedParameter")
        fun forWall(
            wall: Wall,
            region: Region = Region.FULL_HEIGHT,
            profile: Profile = Profile.FLAT,
        ): Shiplap = Shiplap(DefaultBoardFace, DefaultGap, Balance.SPLIT, region, profile)
    }
}
