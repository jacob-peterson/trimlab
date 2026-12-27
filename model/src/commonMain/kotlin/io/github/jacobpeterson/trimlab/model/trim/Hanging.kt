package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Wall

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

data class Hanging(
    val arrangement: ArtArrangement,
    val left: Length,
    val bottom: Length,
    val frameWidth: Length,
    val frameHeight: Length,
    val gap: Length,
) {
    val width: Length get() = frameWidth * arrangement.columns + gapsAcross

    val height: Length get() = frameHeight * arrangement.rows + gapsUp

    val centre: Length get() = left + width / 2

    val gapsAcross: Length get() = gap * (arrangement.columns - 1)

    val gapsUp: Length get() = gap * (arrangement.rows - 1)

    internal val leastWidth: Length get() = LeastFrame * arrangement.columns + gapsAcross

    internal val leastHeight: Length get() = LeastFrame * arrangement.rows + gapsUp

    internal val leastInShape: Hanging get() = scaledBy(LeastFrame.ratioTo(minOf(frameWidth, frameHeight)))

    internal fun centredOn(place: Length): Hanging = copy(left = place - width / 2)

    internal fun widenedTo(width: Length): Hanging =
        scaledBy((width - gapsAcross).ratioTo(this.width - gapsAcross)).centredOn(centre)

    internal fun mostWidth(headroom: Length): Length =
        scaledBy((headroom - gapsUp).ratioTo(height - gapsUp).coerceAtLeast(0.0)).width

    internal fun stretchedTo(
        width: Length,
        height: Length,
    ): Hanging =
        copy(
            frameWidth = (maxOf(width, leastWidth) - gapsAcross) / arrangement.columns,
            frameHeight = (maxOf(height, leastHeight) - gapsUp) / arrangement.rows,
        )

    internal fun fitting(
        width: Length,
        height: Length,
    ): Hanging {
        val across = (width - gapsAcross).ratioTo(this.width - gapsAcross)
        val up = (height - gapsUp).ratioTo(this.height - gapsUp)
        return scaledBy(minOf(across, up, 1.0).coerceAtLeast(0.0))
    }

    internal fun arranged(arrangement: ArtArrangement): Hanging =
        scaledBy(arrangement.sizeOfEach / this.arrangement.sizeOfEach).copy(arrangement = arrangement)

    internal fun inShapeOf(look: HungLook): Hanging {
        val usual = of(look, arrangement)
        return usual.scaledBy(frameHeight.ratioTo(usual.frameHeight)).copy(left = left, bottom = bottom)
    }

    private fun scaledBy(ratio: Double): Hanging =
        copy(frameWidth = frameWidth.scaledBy(ratio), frameHeight = frameHeight.scaledBy(ratio))

    companion object {
        private val LeastFrame = Length.inches(2)
        private val UsualGap = Length.inches(3)

        internal fun of(
            look: HungLook,
            arrangement: ArtArrangement,
        ): Hanging =
            Hanging(
                arrangement,
                left = Length.Zero,
                bottom = Length.Zero,
                frameWidth = look.usualWidth.scaledBy(arrangement.sizeOfEach),
                frameHeight = look.usualHeight.scaledBy(arrangement.sizeOfEach),
                gap = UsualGap,
            )

        internal fun forWall(
            look: HungLook,
            wall: Wall,
        ): Hanging {
            val hung = of(look, ArtArrangement.SINGLE).fitting(wall.width, wall.height).centredOn(wall.width / 2)
            val highest = maxOf(Length.Zero, wall.height - hung.height)
            return hung.copy(bottom = (HungSpec.GalleryHeight - hung.height / 2).coerceIn(Length.Zero, highest))
        }
    }
}
