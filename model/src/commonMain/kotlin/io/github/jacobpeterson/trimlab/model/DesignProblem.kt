package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length

sealed interface DesignProblem {
    val layerId: LayerId?

    data class WallSizeNotPositive(
        val wall: Wall,
    ) : DesignProblem {
        override val layerId: LayerId? = null
    }

    data class DuplicateLayerId(
        override val layerId: LayerId,
    ) : DesignProblem

    data class MeasurementNotPositive(
        override val layerId: LayerId,
        val measurement: Measurement,
    ) : DesignProblem

    data class LayerOutOfBounds(
        override val layerId: LayerId,
        val side: Side,
        val overshoot: Length,
    ) : DesignProblem

    data class RailOverlapsBaseboard(
        override val layerId: LayerId,
        val baseboardId: LayerId,
        val railBottom: Length,
        val baseboardHeight: Length,
    ) : DesignProblem

    data class CrownOverlaps(
        override val layerId: LayerId,
        val otherId: LayerId,
    ) : DesignProblem

    data class BoxTooSmall(
        override val layerId: LayerId,
        val moldingWidth: Length,
    ) : DesignProblem

    data class BattensDoNotFit(
        override val layerId: LayerId,
    ) : DesignProblem

    data class ShelfTooCloseToFire(
        override val layerId: LayerId,
        val clearance: Length,
    ) : DesignProblem

    data class OpeningSizeNotPositive(
        val openingId: OpeningId,
    ) : DesignProblem {
        override val layerId: LayerId? = null
    }

    data class OpeningOutsideWall(
        val openingId: OpeningId,
    ) : DesignProblem {
        override val layerId: LayerId? = null
    }

    data class OpeningsOverlap(
        val openingId: OpeningId,
        val otherId: OpeningId,
    ) : DesignProblem {
        override val layerId: LayerId? = null
    }

    enum class Side {
        TOP,
        BOTTOM,
    }
}
