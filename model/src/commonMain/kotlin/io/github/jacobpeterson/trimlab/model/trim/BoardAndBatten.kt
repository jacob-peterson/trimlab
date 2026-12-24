package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.math.abs

data class BoardAndBatten(
    val battenWidth: Length,
    val targetSpacing: Length,
    val topRailHeight: Length,
    val capHeight: Length,
    override val region: Region = Region.BELOW_RAIL,
    override val profile: Profile = Profile.FLAT,
    override val top: Length? = null,
) : WainscotSpec {
    override val kind: TrimKind get() = TrimKind.BOARD_AND_BATTEN

    override val standards: List<Standard> get() = Standards

    override fun withRegion(region: Region): BoardAndBatten = copy(region = region)

    override fun withTop(top: Length?): BoardAndBatten = copy(top = top)

    override val measurements: Map<Measurement, Length>
        get() =
            mapOf(
                Measurement.BATTEN_WIDTH to battenWidth,
                Measurement.BATTEN_SPACING to targetSpacing,
                Measurement.TOP_RAIL_HEIGHT to topRailHeight,
                Measurement.CAP_HEIGHT to capHeight,
            )

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): BoardAndBatten? =
        when (measurement) {
            Measurement.PANEL_HEIGHT -> withTop(value)
            Measurement.BATTEN_WIDTH -> copy(battenWidth = value)
            Measurement.BATTEN_SPACING -> copy(targetSpacing = value)
            Measurement.TOP_RAIL_HEIGHT -> copy(topRailHeight = value)
            Measurement.CAP_HEIGHT -> copy(capHeight = value)
            else -> null
        }

    override val lowestTop: Length get() = topRailHeight + capHeight + battenWidth

    fun battenCountIn(width: Length): Int {
        if (battenWidth <= Length.Zero) return 0
        val most = width.ticks / battenWidth.ticks
        if (most < 2) return 0
        val guess = (width + targetSpacing).ticks / (battenWidth + targetSpacing).ticks.coerceAtLeast(1)
        return listOf(guess, guess + 1)
            .map { it.coerceIn(2, most) }
            .distinct()
            .minWith(compareBy<Long> { missFor(it, width) }.thenBy { it })
            .toInt()
    }

    private fun missFor(
        count: Long,
        width: Length,
    ): Double {
        val spacing = (width.ticks - count * battenWidth.ticks).toDouble() / (count - 1)
        return abs(spacing - targetSpacing.ticks)
    }

    companion object {
        val StockBattenWidths =
            Standard.StockSizes(
                Measurement.BATTEN_WIDTH,
                sizes = listOf(Lumber.ONE_BY_TWO.face, Lumber.ONE_BY_THREE.face, Lumber.ONE_BY_FOUR.face),
                default = Lumber.ONE_BY_THREE.face,
            )

        val StockTopRails =
            Standard.StockSizes(
                Measurement.TOP_RAIL_HEIGHT,
                sizes = listOf(Lumber.ONE_BY_THREE.face, Lumber.ONE_BY_FOUR.face, Lumber.ONE_BY_SIX.face),
                default = Lumber.ONE_BY_FOUR.face,
            )

        val StockCaps =
            Standard.StockSizes(
                Measurement.CAP_HEIGHT,
                sizes = CapHeights,
                default = Length.inches(0, 3, 4),
            )

        val DefaultBattenWidth = StockBattenWidths.default

        val DefaultSpacing = Length.inches(16)

        val DefaultTopRailHeight = StockTopRails.default

        val DefaultCapHeight = StockCaps.default

        private val Standards: List<Standard> =
            listOf(WainscotSpec.StandardTop, StockBattenWidths, StockTopRails, StockCaps)

        fun forWall(
            wall: Wall,
            region: Region = Region.BELOW_RAIL,
            profile: Profile = Profile.FLAT,
        ): BoardAndBatten =
            BoardAndBatten(
                DefaultBattenWidth,
                DefaultSpacing,
                DefaultTopRailHeight,
                DefaultCapHeight,
                region,
                profile,
                top = WainscotSpec.StandardTop.valueOn(wall),
            )
    }
}
