package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

enum class ArtPicture(
    internal val usualWidth: Length,
    internal val usualHeight: Length,
) {
    ABSTRACT(Length.inches(36), Length.inches(44)),
    LANDSCAPE(Length.inches(48), Length.inches(34)),
    BOTANICAL(Length.inches(32), Length.inches(42)),
    LINES(Length.inches(32), Length.inches(42)),
    ARCHED_MIRROR(Length.inches(30), Length.inches(44)),
    ROUND_MIRROR(Length.inches(34), Length.inches(34)),
    ;

    val isMirror: Boolean get() = this == ARCHED_MIRROR || this == ROUND_MIRROR
}

enum class ArtArrangement(
    val columns: Int,
    val rows: Int,
    internal val sizeOfEach: Double,
) {
    SINGLE(columns = 1, rows = 1, sizeOfEach = 1.0),
    PAIR(columns = 2, rows = 1, sizeOfEach = 0.75),
    TRIO(columns = 3, rows = 1, sizeOfEach = 0.6),
    GRID(columns = 3, rows = 2, sizeOfEach = 0.5),
}

data class WallArt(
    val picture: ArtPicture,
    val arrangement: ArtArrangement,
    override val left: Length,
    override val bottom: Length,
    val frameWidth: Length,
    val frameHeight: Length,
    val gap: Length,
) : FurnishingSpec {
    override val kind: TrimKind get() = TrimKind.WALL_ART

    override val standards: List<Standard> get() = emptyList()

    override val width: Length get() = frameWidth * arrangement.columns + gapsAcross

    override val height: Length get() = frameHeight * arrangement.rows + gapsUp

    override val leastWidth: Length
        get() =
            if (keepsShape) {
                scaledBy(LeastFrame.ratioTo(minOf(frameWidth, frameHeight))).width
            } else {
                LeastFrame * arrangement.columns + gapsAcross
            }

    override val leastHeight: Length get() = LeastFrame * arrangement.rows + gapsUp

    override val keepsShape: Boolean get() = picture == ArtPicture.ROUND_MIRROR

    override val standsOnFloor: Boolean get() = false

    override val sizeMeasurement: Measurement get() = Measurement.FURNISHING_WIDTH

    val gapsAcross: Length get() = gap * (arrangement.columns - 1)

    val gapsUp: Length get() = gap * (arrangement.rows - 1)

    override val measurements: Map<Measurement, Length>
        get() =
            buildMap {
                put(Measurement.FURNISHING_WIDTH, frameWidth)
                put(Measurement.FURNISHING_HEIGHT, frameHeight)
                if (arrangement != ArtArrangement.SINGLE) put(Measurement.FURNISHING_GAP, gap)
                put(Measurement.FURNISHING_FROM_LEFT, left)
                put(Measurement.FURNISHING_FROM_FLOOR, bottom)
            }

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): WallArt? =
        when (measurement) {
            Measurement.FURNISHING_WIDTH -> copy(frameWidth = value).centredOn(centre)
            Measurement.FURNISHING_HEIGHT -> copy(frameHeight = value)
            Measurement.FURNISHING_GAP -> copy(gap = value).centredOn(centre)
            Measurement.FURNISHING_FROM_LEFT -> copy(left = value)
            Measurement.FURNISHING_FROM_FLOOR -> copy(bottom = value)
            else -> null
        }

    fun withPicture(picture: ArtPicture): WallArt {
        val usual = of(picture, arrangement)
        return usual.scaledBy(frameHeight.ratioTo(usual.frameHeight)).copy(left = left, bottom = bottom)
    }

    fun withArrangement(arrangement: ArtArrangement): WallArt {
        val share = arrangement.sizeOfEach / this.arrangement.sizeOfEach
        return scaledBy(share).copy(arrangement = arrangement)
    }

    override fun movedTo(
        left: Length,
        bottom: Length,
    ): WallArt = copy(left = left, bottom = bottom)

    override fun widenedTo(width: Length): WallArt {
        val frames = maxOf(width, leastWidth) - gapsAcross
        return scaledBy(frames.ratioTo(this.width - gapsAcross)).centredOn(centre)
    }

    override fun mostWidth(headroom: Length): Length =
        scaledBy((headroom - gapsUp).ratioTo(height - gapsUp).coerceAtLeast(0.0)).width

    override fun stretchedTo(
        width: Length,
        height: Length,
    ): FurnishingSpec {
        if (keepsShape) return super.stretchedTo(width, height)
        return copy(
            frameWidth = (maxOf(width, leastWidth) - gapsAcross) / arrangement.columns,
            frameHeight = (maxOf(height, leastHeight) - gapsUp) / arrangement.rows,
        )
    }

    internal fun centredOn(place: Length): WallArt = copy(left = place - width / 2)

    internal fun fitting(
        width: Length,
        height: Length,
    ): WallArt {
        val across = (width - gapsAcross).ratioTo(this.width - gapsAcross)
        val up = (height - gapsUp).ratioTo(this.height - gapsUp)
        return scaledBy(minOf(across, up, 1.0).coerceAtLeast(0.0))
    }

    private fun scaledBy(ratio: Double): WallArt =
        copy(frameWidth = frameWidth.scaledBy(ratio), frameHeight = frameHeight.scaledBy(ratio))

    companion object {
        val GalleryHeight = Length.inches(60)
        private val LeastFrame = Length.inches(2)
        private val UsualGap = Length.inches(3)

        fun of(
            picture: ArtPicture,
            arrangement: ArtArrangement = ArtArrangement.SINGLE,
        ): WallArt =
            WallArt(
                picture,
                arrangement,
                left = Length.Zero,
                bottom = Length.Zero,
                frameWidth = picture.usualWidth.scaledBy(arrangement.sizeOfEach),
                frameHeight = picture.usualHeight.scaledBy(arrangement.sizeOfEach),
                gap = UsualGap,
            )

        fun forWall(wall: Wall): WallArt {
            val art = of(ArtPicture.ABSTRACT).fitting(wall.width, wall.height).centredOn(wall.width / 2)
            val highest = maxOf(Length.Zero, wall.height - art.height)
            return art.copy(bottom = (GalleryHeight - art.height / 2).coerceIn(Length.Zero, highest))
        }
    }
}
