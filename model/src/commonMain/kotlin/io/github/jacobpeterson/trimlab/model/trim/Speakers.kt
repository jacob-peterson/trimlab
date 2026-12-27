package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

enum class SpeakerStyle {
    SOUNDBAR,
    BOOKSHELF,
    TOWERS,
}

data class Speakers(
    val style: SpeakerStyle,
    override val left: Length,
    override val bottom: Length,
    val speakerWidth: Length,
    override val height: Length,
    val gap: Length,
) : FurnishingSpec {
    override val kind: TrimKind get() = TrimKind.SPEAKERS

    override val standards: List<Standard> get() = emptyList()

    val isPair: Boolean get() = style != SpeakerStyle.SOUNDBAR

    override val width: Length get() = if (isPair) speakerWidth * 2 + gap else speakerWidth

    val lefts: List<Length> get() = if (isPair) listOf(left, right - speakerWidth) else listOf(left)

    override val leastWidth: Length get() = if (isPair) speakerWidth * 2 + LeastGap else LeastSoundbar

    override val standsOnFloor: Boolean get() = style == SpeakerStyle.TOWERS

    override val pieceWidth: Length get() = speakerWidth

    override val leastHeight: Length get() = LeastHeight

    override val keepsShape: Boolean get() = false

    override val sizeMeasurement: Measurement
        get() = if (isPair) Measurement.FURNISHING_GAP else Measurement.FURNISHING_WIDTH

    override val measurements: Map<Measurement, Length>
        get() =
            buildMap {
                if (isPair) put(Measurement.FURNISHING_GAP, gap)
                put(Measurement.FURNISHING_WIDTH, speakerWidth)
                put(Measurement.FURNISHING_HEIGHT, height)
                put(Measurement.FURNISHING_FROM_LEFT, left)
                if (!standsOnFloor) put(Measurement.FURNISHING_FROM_FLOOR, bottom)
            }

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): Speakers? =
        when (measurement) {
            Measurement.FURNISHING_GAP -> copy(gap = value).centredOn(centre)
            Measurement.FURNISHING_WIDTH -> copy(speakerWidth = value).centredOn(centre)
            Measurement.FURNISHING_HEIGHT -> copy(height = value)
            Measurement.FURNISHING_FROM_LEFT -> copy(left = value)
            Measurement.FURNISHING_FROM_FLOOR -> copy(bottom = value)
            else -> null
        }

    override fun movedTo(
        left: Length,
        bottom: Length,
    ): Speakers = copy(left = left, bottom = bottom)

    override fun widenedTo(width: Length): Speakers {
        val wide = maxOf(width, leastWidth)
        return (if (isPair) copy(gap = wide - speakerWidth * 2) else copy(speakerWidth = wide)).centredOn(centre)
    }

    override fun mostWidth(headroom: Length): Length? = null

    override fun stretchedTo(
        width: Length,
        height: Length,
    ): Speakers = widenedTo(width).copy(height = maxOf(LeastHeight, height))

    internal fun centredOn(place: Length): Speakers = copy(left = place - width / 2)

    companion object {
        private val LeastGap = Length.inches(1)
        private val LeastHeight = Length.inches(1)
        private val LeastSoundbar = Length.inches(12)
        private val UsualGap = Length.inches(60)
        private val Soundbar =
            Speakers(
                SpeakerStyle.SOUNDBAR,
                left = Length.Zero,
                bottom = Length.inches(24),
                speakerWidth = Length.inches(45),
                height = Length.inches(2, 1, 2),
                gap = UsualGap,
            )
        private val Bookshelf =
            Speakers(
                SpeakerStyle.BOOKSHELF,
                left = Length.Zero,
                bottom = Length.inches(36),
                speakerWidth = Length.inches(7),
                height = Length.inches(12),
                gap = UsualGap,
            )
        private val Towers =
            Speakers(
                SpeakerStyle.TOWERS,
                left = Length.Zero,
                bottom = Length.Zero,
                speakerWidth = Length.inches(9),
                height = Length.inches(40),
                gap = UsualGap,
            )

        fun of(style: SpeakerStyle): Speakers =
            when (style) {
                SpeakerStyle.SOUNDBAR -> Soundbar
                SpeakerStyle.BOOKSHELF -> Bookshelf
                SpeakerStyle.TOWERS -> Towers
            }

        fun forWall(
            wall: Wall,
            style: SpeakerStyle = SpeakerStyle.SOUNDBAR,
        ): Speakers = of(style).run { widenedTo(minOf(width, wall.width)) }.centredOn(wall.width / 2)
    }
}
