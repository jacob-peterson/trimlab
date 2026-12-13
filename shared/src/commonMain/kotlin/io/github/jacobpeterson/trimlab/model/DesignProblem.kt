package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length

/**
 * Something wrong with a [WallDesign]. Problems are data, not exceptions, so
 * the UI can show each one as a warning next to the thing it is about.
 */
sealed interface DesignProblem {
    /** The layer the problem is about, or null if it is about the wall or the design as a whole. */
    val layerId: LayerId?

    /** The wall has no width or no height, or a negative one. */
    data class WallSizeNotPositive(val wall: Wall) : DesignProblem {
        override val layerId: LayerId? = null
    }

    /** Two or more layers share one id. Reported once per repeated id. */
    data class DuplicateLayerId(override val layerId: LayerId) : DesignProblem

    /** A trim measurement is zero or negative. */
    data class MeasurementNotPositive(override val layerId: LayerId, val measurement: Measurement) : DesignProblem

    /** A baseboard is taller than the wall it stands on. */
    data class BaseboardTallerThanWall(
        override val layerId: LayerId,
        val height: Length,
        val wallHeight: Length,
    ) : DesignProblem

    /** A chair rail reaches above the top of the wall. */
    data class RailAboveWall(
        override val layerId: LayerId,
        val railTop: Length,
        val wallHeight: Length,
    ) : DesignProblem

    /** A chair rail reaches below the floor. */
    data class RailBelowFloor(override val layerId: LayerId, val railBottom: Length) : DesignProblem

    /** A chair rail dips into the baseboard. [layerId] is the rail. */
    data class RailOverlapsBaseboard(
        override val layerId: LayerId,
        val baseboardId: LayerId,
        val railBottom: Length,
        val baseboardHeight: Length,
    ) : DesignProblem

    /** Which measurement of a layer a [MeasurementNotPositive] is about. */
    enum class Measurement {
        BASEBOARD_HEIGHT,
        RAIL_CENTER_HEIGHT,
        RAIL_HEIGHT,
    }
}
