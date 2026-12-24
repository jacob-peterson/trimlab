package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

data class Slats(
    val slatWidth: Length,
    val targetGap: Length,
    override val region: Region = Region.FULL_HEIGHT,
    override val profile: Profile = Profile.FLAT,
    override val top: Length? = null,
) : WainscotSpec {
    override val kind: TrimKind get() = TrimKind.SLATS

    override val standards: List<Standard> get() = Standards

    override val lowestTop: Length get() = slatWidth

    override fun withRegion(region: Region): Slats = copy(region = region)

    override fun withTop(top: Length?): Slats = copy(top = top)

    override val measurements: Map<Measurement, Length>
        get() = mapOf(Measurement.SLAT_WIDTH to slatWidth, Measurement.SLAT_GAP to targetGap)

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): Slats? =
        when (measurement) {
            Measurement.PANEL_HEIGHT -> withTop(value)
            Measurement.SLAT_WIDTH -> copy(slatWidth = value)
            Measurement.SLAT_GAP -> copy(targetGap = value)
            else -> null
        }

    fun slatCountIn(width: Length): Int = EvenSpacing(slatWidth, targetGap).countIn(width)

    companion object {
        val StockWidths =
            Standard.StockSizes(
                Measurement.SLAT_WIDTH,
                sizes =
                    listOf(
                        Length.inches(0, 3, 4),
                        Length.inches(1),
                        Lumber.ONE_BY_TWO.face,
                        Lumber.ONE_BY_THREE.face,
                    ),
                default = Lumber.ONE_BY_TWO.face,
            )

        val DefaultGap = Length.inches(0, 3, 4)

        private val Standards: List<Standard> = listOf(WainscotSpec.StandardTop, StockWidths)

        fun forWall(wall: Wall): Slats = Slats(StockWidths.valueOn(wall), DefaultGap)
    }
}
