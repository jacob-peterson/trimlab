package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.Point
import kotlin.math.roundToLong

sealed interface HandleId {
    val layer: LayerId?

    val measurement: Measurement? get() = null

    data object WallWidth : HandleId {
        override val layer: LayerId? get() = null
    }

    data object WallHeight : HandleId {
        override val layer: LayerId? get() = null
    }

    data class Of(
        override val layer: LayerId,
        override val measurement: Measurement,
    ) : HandleId

    data class CrownDrop(
        override val layer: LayerId,
    ) : HandleId {
        override val measurement: Measurement get() = Measurement.CROWN_DROP
    }

    data class BoxCount(
        override val layer: LayerId,
    ) : HandleId

    sealed interface Corner : HandleId {
        override val layer: LayerId

        val onLeft: Boolean

        val onTop: Boolean
    }

    data class FrameCorner(
        override val layer: LayerId,
        override val onLeft: Boolean,
        override val onTop: Boolean,
    ) : Corner {
        override val measurement: Measurement get() = Measurement.FRAMES_WIDTH
    }

    data class WideColumn(
        override val layer: LayerId,
    ) : HandleId {
        override val measurement: Measurement get() = Measurement.WIDE_COLUMN_WIDTH
    }

    data class TopMargin(
        override val layer: LayerId,
    ) : HandleId {
        override val measurement: Measurement get() = Measurement.TOP_MARGIN
    }

    data class RowSplit(
        override val layer: LayerId,
        val split: Int,
    ) : HandleId

    data class MantelShelf(
        override val layer: LayerId,
    ) : HandleId {
        override val measurement: Measurement get() = Measurement.MANTEL_RISE
    }

    data class ShelvesPosition(
        override val layer: LayerId,
    ) : HandleId {
        override val measurement: Measurement get() = Measurement.SHELVES_FROM_FLOOR
    }

    data class ShelfWidth(
        override val layer: LayerId,
    ) : HandleId {
        override val measurement: Measurement get() = Measurement.SHELF_WIDTH
    }

    data class ShelfGap(
        override val layer: LayerId,
    ) : HandleId {
        override val measurement: Measurement get() = Measurement.SHELF_GAP
    }

    data class BuiltInPosition(
        override val layer: LayerId,
    ) : HandleId {
        override val measurement: Measurement get() = Measurement.BUILT_IN_FROM_LEFT
    }

    data class BuiltInWidth(
        override val layer: LayerId,
    ) : HandleId {
        override val measurement: Measurement get() = Measurement.BUILT_IN_WIDTH
    }

    data class FurnishingPosition(
        override val layer: LayerId,
    ) : HandleId

    data class FurnishingHeight(
        override val layer: LayerId,
    ) : HandleId

    data class FurnishingCorner(
        override val layer: LayerId,
        override val onLeft: Boolean,
        override val onTop: Boolean,
    ) : Corner

    data class FurnishingEdge(
        override val layer: LayerId,
        val onTop: Boolean,
    ) : HandleId

    sealed interface OfOpening : HandleId {
        val opening: OpeningId

        override val layer: LayerId? get() = null
    }

    data class OpeningPosition(
        override val opening: OpeningId,
    ) : OfOpening

    data class OpeningSill(
        override val opening: OpeningId,
    ) : OfOpening

    data class OpeningWidth(
        override val opening: OpeningId,
    ) : OfOpening

    data class OpeningHeight(
        override val opening: OpeningId,
    ) : OfOpening

    data class TileWidth(
        override val opening: OpeningId,
    ) : OfOpening
}

data class Handle(
    val id: HandleId,
    val axis: Axis,
    val at: Point,
    val value: Length,
    val range: ClosedRange<Length>,
    val rules: SnapRules,
    val span: ClosedRange<Length>? = null,
    val crossing: HandleId? = null,
    val gripped: Boolean = true,
    val place: GripPlace = GripPlace.OnHandle,
    val diagonal: Double? = null,
) {
    fun movedBy(travel: Point): Length {
        val along = if (axis == Axis.HORIZONTAL) travel.x else travel.y
        val slope = diagonal ?: return value + along
        val projected = (travel.x.ticks + travel.y.ticks * slope) / (1 + slope * slope)
        return value + Length(projected.roundToLong())
    }

    fun snap(
        raw: Length,
        pull: Length,
    ): Snapped {
        val snapped = rules.snap(raw.coerceIn(range), minOf(pull, (range.endInclusive - range.start) / MOST_PULL_SHARE))
        return if (snapped.value in range) snapped else Snapped(snapped.value.coerceIn(range), null)
    }
}

private const val MOST_PULL_SHARE = 8

val HandleId.dimension: Dimension?
    get() =
        when (this) {
            HandleId.WallWidth -> Dimension.WallWidth
            HandleId.WallHeight -> Dimension.WallHeight
            else -> layer?.let { on -> measurement?.let { Dimension.Of(on, it) } }
        }
