package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

enum class SconceStyle(
    internal val usualHeight: Length,
    internal val slimness: Double,
) {
    SHADED(Length.inches(14), slimness = 0.56),
    GLOBE(Length.inches(12), slimness = 0.5),
    LINEAR(Length.inches(26), slimness = 0.1),
    DOME(Length.inches(13), slimness = 0.85),
}

data class Sconces(
    val style: SconceStyle,
    override val left: Length,
    override val bottom: Length,
    override val height: Length,
    val gap: Length,
    val isPair: Boolean = true,
) : FurnishingSpec {
    override val kind: TrimKind get() = TrimKind.SCONCES

    override val standards: List<Standard> get() = emptyList()

    val fixtureWidth: Length get() = height.scaledBy(style.slimness)

    override val width: Length get() = if (isPair) fixtureWidth * 2 + gap else fixtureWidth

    val lefts: List<Length> get() = if (isPair) listOf(left, right - fixtureWidth) else listOf(left)

    override val leastWidth: Length
        get() = if (isPair) fixtureWidth * 2 + LeastGap else LeastHeight.scaledBy(style.slimness)

    override val standsOnFloor: Boolean get() = false

    override val pieceWidth: Length get() = fixtureWidth

    override val leastHeight: Length get() = LeastHeight

    override val keepsShape: Boolean get() = !isPair

    override val sizeMeasurement: Measurement
        get() = if (isPair) Measurement.FURNISHING_GAP else Measurement.FURNISHING_HEIGHT

    override val measurements: Map<Measurement, Length>
        get() =
            buildMap {
                if (isPair) put(Measurement.FURNISHING_GAP, gap)
                put(Measurement.FURNISHING_HEIGHT, height)
                put(Measurement.FURNISHING_FROM_LEFT, left)
                put(Measurement.FURNISHING_FROM_FLOOR, bottom)
            }

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): Sconces? =
        when (measurement) {
            Measurement.FURNISHING_GAP -> copy(gap = value).centredOn(centre)
            Measurement.FURNISHING_HEIGHT -> copy(height = value).centredOn(centre)
            Measurement.FURNISHING_FROM_LEFT -> copy(left = value)
            Measurement.FURNISHING_FROM_FLOOR -> copy(bottom = value)
            else -> null
        }

    fun withStyle(style: SconceStyle): Sconces =
        copy(style = style, height = style.usualHeight.scaledBy(height.ratioTo(this.style.usualHeight)))

    override fun movedTo(
        left: Length,
        bottom: Length,
    ): Sconces = copy(left = left, bottom = bottom)

    override fun widenedTo(width: Length): Sconces {
        val wide = maxOf(width, leastWidth)
        val resized =
            if (isPair) {
                copy(
                    gap = wide - fixtureWidth * 2,
                )
            } else {
                copy(height = height.scaledBy(wide.ratioTo(this.width)))
            }
        return resized.centredOn(centre)
    }

    override fun mostWidth(headroom: Length): Length? = if (isPair) null else headroom.scaledBy(style.slimness)

    override fun stretchedTo(
        width: Length,
        height: Length,
    ): FurnishingSpec {
        if (!isPair) return super.stretchedTo(width, height)
        val tallest = ((width - LeastGap) / 2).scaledBy(1 / style.slimness)
        val resized = copy(height = maxOf(LeastHeight, minOf(height, tallest)))
        return resized.copy(gap = maxOf(LeastGap, width - resized.fixtureWidth * 2))
    }

    internal fun centredOn(place: Length): Sconces = copy(left = place - width / 2)

    companion object {
        private val LeastGap = Length.inches(2)
        private val LeastHeight = Length.inches(6)
        private val UsualGap = Length.inches(60)
        private val UsualMiddle = Length.inches(64)

        fun of(style: SconceStyle): Sconces =
            Sconces(
                style,
                left = Length.Zero,
                bottom = UsualMiddle - style.usualHeight / 2,
                height = style.usualHeight,
                gap = UsualGap,
            )

        fun forWall(
            wall: Wall,
            style: SconceStyle = SconceStyle.SHADED,
        ): Sconces {
            val sconces = of(style).run { widenedTo(minOf(width, wall.width)) }.centredOn(wall.width / 2)
            val highest = maxOf(Length.Zero, wall.height - sconces.height)
            return sconces.copy(bottom = minOf(sconces.bottom, highest))
        }
    }
}
