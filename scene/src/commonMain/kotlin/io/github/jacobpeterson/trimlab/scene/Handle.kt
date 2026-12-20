package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId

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

    data class BattenSpacing(
        override val layer: LayerId,
    ) : HandleId

    data class BoardFace(
        override val layer: LayerId,
    ) : HandleId

    data class BeadSpacing(
        override val layer: LayerId,
    ) : HandleId
}

data class Handle(
    val id: HandleId,
    val axis: Axis,
    val at: Point,
    val value: Length,
    val range: ClosedRange<Length>,
    val rules: SnapRules,
    val span: ClosedRange<Length>? = null,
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
