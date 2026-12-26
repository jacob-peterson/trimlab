package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement

sealed interface FurnishingSpec : TrimSpec {
    val left: Length

    val bottom: Length

    val width: Length

    val height: Length

    val leastWidth: Length

    val sizeMeasurement: Measurement

    val standsOnFloor: Boolean

    val right: Length get() = left + width

    val top: Length get() = bottom + height

    val centre: Length get() = left + width / 2

    val middle: Length get() = bottom + height / 2

    val grip: Length get() = centre

    override val profile: Profile get() = Profile.FLAT

    fun movedTo(
        left: Length = this.left,
        bottom: Length = this.bottom,
    ): FurnishingSpec

    fun widenedTo(width: Length): FurnishingSpec

    fun mostWidth(headroom: Length): Length?
}
