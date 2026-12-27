package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement

sealed interface HungLook {
    val usualWidth: Length

    val usualHeight: Length
}

fun HungLook.hung(hanging: Hanging): HungSpec =
    when (this) {
        is ArtPicture -> WallArt(this, hanging)
        is MirrorShape -> Mirror(this, hanging)
    }

internal fun HungLook.hung(arrangement: ArtArrangement): HungSpec = hung(Hanging.of(this, arrangement))

sealed interface HungSpec : FurnishingSpec {
    val look: HungLook

    val hanging: Hanging

    val arrangement: ArtArrangement get() = hanging.arrangement

    val frameWidth: Length get() = hanging.frameWidth

    val frameHeight: Length get() = hanging.frameHeight

    val gap: Length get() = hanging.gap

    override val standards: List<Standard> get() = emptyList()

    override val left: Length get() = hanging.left

    override val bottom: Length get() = hanging.bottom

    override val width: Length get() = hanging.width

    override val height: Length get() = hanging.height

    override val leastWidth: Length get() = if (keepsShape) hanging.leastInShape.width else hanging.leastWidth

    override val leastHeight: Length get() = hanging.leastHeight

    override val keepsShape: Boolean get() = false

    override val standsOnFloor: Boolean get() = false

    override val sizeMeasurement: Measurement get() = Measurement.FURNISHING_WIDTH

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
    ): HungSpec? =
        when (measurement) {
            Measurement.FURNISHING_WIDTH -> hanging.copy(frameWidth = value).centredOn(centre)
            Measurement.FURNISHING_HEIGHT -> hanging.copy(frameHeight = value)
            Measurement.FURNISHING_GAP -> hanging.copy(gap = value).centredOn(centre)
            Measurement.FURNISHING_FROM_LEFT -> hanging.copy(left = value)
            Measurement.FURNISHING_FROM_FLOOR -> hanging.copy(bottom = value)
            else -> null
        }?.let(look::hung)

    fun withArrangement(arrangement: ArtArrangement): HungSpec = look.hung(hanging.arranged(arrangement))

    override fun movedTo(
        left: Length,
        bottom: Length,
    ): HungSpec = look.hung(hanging.copy(left = left, bottom = bottom))

    override fun widenedTo(width: Length): HungSpec = look.hung(hanging.widenedTo(maxOf(width, leastWidth)))

    override fun mostWidth(headroom: Length): Length = hanging.mostWidth(headroom)

    override fun stretchedTo(
        width: Length,
        height: Length,
    ): FurnishingSpec =
        if (keepsShape) super.stretchedTo(width, height) else look.hung(hanging.stretchedTo(width, height))

    companion object {
        val GalleryHeight = Length.inches(60)
    }
}
