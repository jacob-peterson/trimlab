package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.math.abs
import kotlin.math.sign

data class PictureFrame(
    val boxCount: Int,
    val sideMargin: Length,
    val gap: Length,
    val topMargin: Length,
    val bottomMargin: Length,
    val moldingWidth: Length,
    override val region: Region = Region.BELOW_RAIL,
    override val profile: Profile = Profile.FLAT,
    val upperBoxHeight: Length? = null,
) : PanelSpec {
    init {
        require(boxCount >= 1) { "a picture frame needs at least one box, was $boxCount" }
    }

    override val kind: TrimKind get() = TrimKind.PICTURE_FRAME

    override val standards: List<Standard> get() = emptyList()

    override val measurements: Map<Measurement, Length>
        get() = mapOf(
            Measurement.SIDE_MARGIN to sideMargin,
            Measurement.BOX_GAP to gap,
            Measurement.TOP_MARGIN to topMargin,
            Measurement.BOTTOM_MARGIN to bottomMargin,
            Measurement.MOLDING_WIDTH to moldingWidth,
        ) + listOfNotNull(upperBoxHeight?.let { Measurement.UPPER_BOX_HEIGHT to it })

    override fun withMeasurement(measurement: Measurement, value: Length): PictureFrame? = when (measurement) {
        Measurement.SIDE_MARGIN -> copy(sideMargin = value)
        Measurement.BOX_GAP -> copy(gap = value)
        Measurement.TOP_MARGIN -> copy(topMargin = value)
        Measurement.BOTTOM_MARGIN -> copy(bottomMargin = value)
        Measurement.MOLDING_WIDTH -> copy(moldingWidth = value)
        Measurement.UPPER_BOX_HEIGHT -> upperBoxHeight?.let { copy(upperBoxHeight = value) }
        else -> null
    }

    fun boxWidthIn(width: Length): Length = (width - sideMargin * 2 - gap * (boxCount - 1)) / boxCount

    val rows: Int get() = if (upperBoxHeight == null) 1 else 2

    fun boxHeightIn(height: Length): Length = height - topMargin - bottomMargin

    fun boxHeightsIn(height: Length): List<Length> {
        val upper = upperBoxHeight ?: return listOf(boxHeightIn(height))
        return listOf(boxHeightIn(height) - gap - upper, upper)
    }

    fun withRows(rows: Int, height: Length): PictureFrame = when {
        rows <= 1 -> copy(upperBoxHeight = null)
        upperBoxHeight != null -> this
        else -> copy(upperBoxHeight = (boxHeightIn(height) - gap) / 3)
    }

    fun mostBoxesIn(width: Length): Int {
        val pitch = (moldingWidth * SMALLEST_BOX_IN_MOLDINGS + gap).ticks
        if (pitch <= 0) return boxCount
        return ((width - sideMargin * 2 + gap).ticks / pitch).toInt().coerceAtLeast(1)
    }

    fun widenedBy(distance: Length, width: Length): PictureFrame {
        val box = boxWidthIn(width).ticks
        if (box <= 0) return this
        val steps = ((abs(distance.ticks) + box / 2 - 1) / box).toInt() * distance.ticks.sign
        val count = (boxCount - steps).coerceIn(1, maxOf(boxCount, mostBoxesIn(width)))
        return copy(boxCount = count)
    }

    companion object {
        val DefaultMargin = Length.inches(4)

        val DefaultMoldingWidth = Length.inches(1, 1, 4)

        val TargetBoxWidth = Length.inches(30)

        const val SMALLEST_BOX_IN_MOLDINGS = 3

        fun forWall(wall: Wall, region: Region = Region.BELOW_RAIL, profile: Profile = Profile.FLAT): PictureFrame =
            PictureFrame(
                boxCount = countNearest(wall.width, DefaultMargin, DefaultMargin),
                sideMargin = DefaultMargin,
                gap = DefaultMargin,
                topMargin = DefaultMargin,
                bottomMargin = DefaultMargin,
                moldingWidth = DefaultMoldingWidth,
                region = region,
                profile = profile,
            )

        private fun countNearest(width: Length, sideMargin: Length, gap: Length): Int {
            val pitch = (TargetBoxWidth + gap).ticks
            val room = (width - sideMargin * 2 + gap).ticks
            return ((room + pitch / 2) / pitch).toInt().coerceAtLeast(1)
        }
    }
}
