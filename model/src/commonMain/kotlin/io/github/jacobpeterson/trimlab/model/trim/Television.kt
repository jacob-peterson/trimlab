package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.math.roundToLong
import kotlin.math.sqrt

data class Television(
    val screenSize: Length,
    override val left: Length,
    override val bottom: Length,
) : FurnishingSpec {
    override val kind: TrimKind get() = TrimKind.TELEVISION

    override val standards: List<Standard> get() = listOf(StockScreens)

    override val width: Length get() = screenSize.share(ACROSS) + Bezel * 2

    override val height: Length get() = screenSize.share(UP) + Bezel * 2

    override val leastWidth: Length get() = copy(screenSize = LeastScreen).width

    override val standsOnFloor: Boolean get() = false

    override val sizeMeasurement: Measurement get() = Measurement.SCREEN_SIZE

    override val measurements: Map<Measurement, Length>
        get() =
            mapOf(
                Measurement.SCREEN_SIZE to screenSize,
                Measurement.FURNISHING_FROM_LEFT to left,
                Measurement.FURNISHING_FROM_FLOOR to bottom,
            )

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): Television? =
        when (measurement) {
            Measurement.SCREEN_SIZE -> withScreen(value)
            Measurement.FURNISHING_FROM_LEFT -> copy(left = value)
            Measurement.FURNISHING_FROM_FLOOR -> copy(bottom = value)
            else -> null
        }

    fun withScreen(size: Length): Television {
        val resized = copy(screenSize = size)
        return resized.copy(left = centre - resized.width / 2)
    }

    override fun movedTo(
        left: Length,
        bottom: Length,
    ): Television = copy(left = left, bottom = bottom)

    override fun widenedTo(width: Length): Television =
        withScreen(maxOf(LeastScreen, (width - Bezel * 2).over(ACROSS).roundTo(WholeInch)))

    internal fun widestScreenIn(width: Length): Length = (width - Bezel * 2).over(ACROSS)

    override fun mostWidth(headroom: Length): Length = copy(screenSize = tallestScreen(headroom)).width

    companion object {
        val Bezel = Length.inches(0, 1, 2)
        val LeastScreen = Length.inches(24)
        val EyeLevel = Length.inches(42)
        private val UsualScreen = Length.inches(65)
        val StockScreens =
            Standard.StockSizes(
                Measurement.SCREEN_SIZE,
                listOf<Long>(43, 50, 55, 65, 75, 85, 98).map { Length.inches(it) },
                default = UsualScreen,
            )
        private val WholeInch = Length.inches(1)
        private val Diagonal = sqrt(16.0 * 16 + 9 * 9)
        private val ACROSS = 16 / Diagonal
        private val UP = 9 / Diagonal

        fun forWall(wall: Wall): Television = fitting(wall.width, Length.Zero..wall.height).centredOn(wall.width / 2)

        internal fun fitting(
            width: Length,
            span: ClosedRange<Length>,
        ): Television {
            val headroom = span.endInclusive - span.start
            val largest = minOf(tallestScreen(headroom), (width - Bezel * 2).over(ACROSS)).roundDownTo(WholeInch)
            val stock = StockScreens.sizes.filter { it <= minOf(largest, UsualScreen) }.maxOrNull()
            val television = Television(stock ?: maxOf(LeastScreen, largest), Length.Zero, Length.Zero)
            val highest = maxOf(span.start, span.endInclusive - television.height)
            return television.copy(bottom = (EyeLevel - television.height / 2).coerceIn(span.start, highest))
        }

        internal fun tallestScreen(headroom: Length): Length = (headroom - Bezel * 2).over(UP)
    }
}

internal fun Television.centredOn(place: Length): Television = copy(left = place - width / 2)

private fun Length.share(part: Double): Length = Length((ticks * part).roundToLong()).roundTo(Precision.Sixteenth)

private fun Length.over(part: Double): Length = Length((ticks / part).toLong())

private fun Length.roundTo(step: Length): Length = Length((ticks.toDouble() / step.ticks).roundToLong() * step.ticks)

private fun Length.roundDownTo(step: Length): Length = Length(ticks / step.ticks * step.ticks)
