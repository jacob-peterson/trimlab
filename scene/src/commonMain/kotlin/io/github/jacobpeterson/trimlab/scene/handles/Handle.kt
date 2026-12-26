package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

sealed interface HandleId {
    val layer: LayerId?

    data object WallWidth : HandleId {
        override val layer: LayerId? get() = null
    }

    data object WallHeight : HandleId {
        override val layer: LayerId? get() = null
    }

    data class BaseboardHeight(
        override val layer: LayerId,
    ) : HandleId

    data class ChairRailHeight(
        override val layer: LayerId,
    ) : HandleId

    data class CrownDrop(
        override val layer: LayerId,
    ) : HandleId

    data class BoxCount(
        override val layer: LayerId,
    ) : HandleId

    data class SideMargin(
        override val layer: LayerId,
    ) : HandleId

    data class BoxGap(
        override val layer: LayerId,
    ) : HandleId

    data class TopMargin(
        override val layer: LayerId,
    ) : HandleId

    data class BottomMargin(
        override val layer: LayerId,
    ) : HandleId

    data class RowSplit(
        override val layer: LayerId,
        val split: Int,
    ) : HandleId

    data class PanelTop(
        override val layer: LayerId,
    ) : HandleId

    data class BattenSpacing(
        override val layer: LayerId,
    ) : HandleId

    data class RowSpacing(
        override val layer: LayerId,
    ) : HandleId

    data class SlatGap(
        override val layer: LayerId,
    ) : HandleId

    data class BoardFace(
        override val layer: LayerId,
    ) : HandleId

    data class MantelShelf(
        override val layer: LayerId,
    ) : HandleId

    data class ShelvesPosition(
        override val layer: LayerId,
    ) : HandleId

    data class ShelvesHeight(
        override val layer: LayerId,
    ) : HandleId

    data class ShelfWidth(
        override val layer: LayerId,
    ) : HandleId

    data class ShelfGap(
        override val layer: LayerId,
    ) : HandleId

    data class BuiltInPosition(
        override val layer: LayerId,
    ) : HandleId

    data class BuiltInWidth(
        override val layer: LayerId,
    ) : HandleId

    data class BuiltInHeight(
        override val layer: LayerId,
    ) : HandleId

    data class CabinetHeight(
        override val layer: LayerId,
    ) : HandleId

    data class FurnishingPosition(
        override val layer: LayerId,
    ) : HandleId

    data class FurnishingHeight(
        override val layer: LayerId,
    ) : HandleId

    data class FurnishingWidth(
        override val layer: LayerId,
    ) : HandleId

    data class BeadSpacing(
        override val layer: LayerId,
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
    val gripClearance: Length? = null,
) {
    fun snap(
        raw: Length,
        pull: Length,
    ): Snapped {
        val snapped = rules.snap(raw.coerceIn(range), minOf(pull, (range.endInclusive - range.start) / MOST_PULL_SHARE))
        return if (snapped.value in range) snapped else Snapped(snapped.value.coerceIn(range), null)
    }
}

private const val MOST_PULL_SHARE = 8
