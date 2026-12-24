package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

data class GridPanel(
    val battenWidth: Length,
    val targetSpacing: Length,
    val targetRowSpacing: Length,
    override val region: Region = Region.FULL_HEIGHT,
    override val profile: Profile = Profile.FLAT,
    override val top: Length? = null,
) : WainscotSpec {
    override val kind: TrimKind get() = TrimKind.GRID_PANEL

    override val standards: List<Standard> get() = Standards

    override val lowestTop: Length get() = battenWidth * 3

    override fun withRegion(region: Region): GridPanel = copy(region = region)

    override fun withTop(top: Length?): GridPanel = copy(top = top)

    override val measurements: Map<Measurement, Length>
        get() =
            mapOf(
                Measurement.BATTEN_WIDTH to battenWidth,
                Measurement.BATTEN_SPACING to targetSpacing,
                Measurement.ROW_SPACING to targetRowSpacing,
            )

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): GridPanel? =
        when (measurement) {
            Measurement.PANEL_HEIGHT -> withTop(value)
            Measurement.BATTEN_WIDTH -> copy(battenWidth = value)
            Measurement.BATTEN_SPACING -> copy(targetSpacing = value)
            Measurement.ROW_SPACING -> copy(targetRowSpacing = value)
            else -> null
        }

    fun battenCountIn(width: Length): Int = EvenSpacing(battenWidth, targetSpacing).countIn(width)

    fun railCountIn(height: Length): Int = EvenSpacing(battenWidth, targetRowSpacing).countIn(height)

    companion object {
        val DefaultSpacing = Length.inches(20)

        private val Standards: List<Standard> = listOf(WainscotSpec.StandardTop, BoardAndBatten.StockBattenWidths)

        fun forWall(wall: Wall): GridPanel =
            GridPanel(BoardAndBatten.StockBattenWidths.valueOn(wall), DefaultSpacing, DefaultSpacing)
    }
}
