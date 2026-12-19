package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId

sealed interface HandleId {
    val layer: LayerId

    data class ChairRailHeight(override val layer: LayerId) : HandleId

    data class BoxCount(override val layer: LayerId) : HandleId

    data class SideMargin(override val layer: LayerId) : HandleId

    data class BoxGap(override val layer: LayerId) : HandleId

    data class RowSplit(override val layer: LayerId, val split: Int) : HandleId

    data class BattenSpacing(override val layer: LayerId) : HandleId

    data class BoardFace(override val layer: LayerId) : HandleId

    data class BeadSpacing(override val layer: LayerId) : HandleId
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
    fun snap(raw: Length, pull: Length): Snapped {
        val snapped = rules.snap(raw.coerceIn(range), pull)
        return if (snapped.value in range) snapped else Snapped(snapped.value.coerceIn(range), null)
    }
}
