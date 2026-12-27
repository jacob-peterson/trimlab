package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement

sealed interface FurnishingSpec : TrimSpec {
    val left: Length

    val bottom: Length

    val width: Length

    val height: Length

    val leastWidth: Length

    val leastHeight: Length get() = leastWidth.scaledBy(steepness)

    val steepness: Double get() = height.ratioTo(width)

    val keepsShape: Boolean get() = true

    val sizeMeasurement: Measurement

    val standsOnFloor: Boolean

    val pieceWidth: Length get() = width

    val right: Length get() = left + width

    val top: Length get() = bottom + height

    val centre: Length get() = left + width / 2

    val middle: Length get() = bottom + height / 2

    override val profile: Profile get() = Profile.FLAT

    fun movedTo(
        left: Length = this.left,
        bottom: Length = this.bottom,
    ): FurnishingSpec

    fun widenedTo(width: Length): FurnishingSpec

    fun mostWidth(headroom: Length): Length?

    fun stretchedTo(
        width: Length,
        height: Length,
    ): FurnishingSpec = widenedTo(minOf(width, mostWidth(height) ?: width))
}
