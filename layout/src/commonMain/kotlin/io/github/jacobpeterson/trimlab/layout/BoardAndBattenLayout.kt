package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten

internal fun BoardAndBatten.partsIn(region: Rect): List<Pair<Rect, Part>> {
    val capBottom = (region.top - capHeight).coerceAtLeast(region.bottom)
    val railBottom = (capBottom - topRailHeight).coerceAtLeast(region.bottom)
    val board = region.copy(top = railBottom)
    val count = battenCountIn(region.width)
    val battens =
        if (board.isEmpty || count < 2) {
            emptyList()
        } else {
            val spacings = (region.width - battenWidth * count).splitFromCentre(count - 1)
            val lefts = spacings.runningFold(region.left) { left, spacing -> left + battenWidth + spacing }
            List(count) { board.copy(left = lefts[it], right = lefts[it] + battenWidth) to Part.BATTEN }
        }
    return listOfNotNull(
        (board to Part.BACKING).takeUnless { board.isEmpty },
    ) + battens +
        listOf(
            region.copy(bottom = railBottom, top = capBottom) to Part.RAIL,
            region.copy(bottom = capBottom) to Part.RAIL,
        ).filterNot { it.first.isEmpty }
}
