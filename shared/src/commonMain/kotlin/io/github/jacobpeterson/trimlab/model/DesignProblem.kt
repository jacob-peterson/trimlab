package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length

/**
 * Something wrong with a [WallDesign]. Problems are data, not exceptions, so
 * the UI can show each one as a warning next to the thing it is about.
 */
sealed interface DesignProblem {
    /** The layer the problem is about, or null if it is about the wall or the design as a whole. */
    val layerId: LayerId?

    data class WallSizeNotPositive(val wall: Wall) : DesignProblem {
        override val layerId: LayerId? = null
    }

    data class DuplicateLayerId(override val layerId: LayerId) : DesignProblem

    data class MeasurementNotPositive(override val layerId: LayerId, val measurement: Measurement) : DesignProblem

    data class BaseboardTallerThanWall(
        override val layerId: LayerId,
        val height: Length,
        val wallHeight: Length,
    ) : DesignProblem

    data class RailAboveWall(
        override val layerId: LayerId,
        val railTop: Length,
        val wallHeight: Length,
    ) : DesignProblem

    data class RailBelowFloor(override val layerId: LayerId, val railBottom: Length) : DesignProblem

    data class RailOverlapsBaseboard(
        override val layerId: LayerId,
        val baseboardId: LayerId,
        val railBottom: Length,
        val baseboardHeight: Length,
    ) : DesignProblem

    enum class Measurement {
        BASEBOARD_HEIGHT,
        RAIL_CENTER_HEIGHT,
        RAIL_HEIGHT,
    }
}
