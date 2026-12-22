package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten

internal fun BoardAndBatten.partsIn(
    region: Rect,
    stops: List<Rect>,
): List<Pair<Rect, Part>> {
    val capBottom = (region.top - capHeight).coerceAtLeast(region.bottom)
    val railBottom = (capBottom - topRailHeight).coerceAtLeast(region.bottom)
    val board = region.copy(top = railBottom)
    val areas = if (board.isEmpty) emptyList() else board.around(stops)
    val rails =
        listOf(region.copy(bottom = railBottom, top = capBottom), region.copy(bottom = capBottom))
            .filterNot { it.isEmpty }
            .flatMap { it.between(stops) }
    return areas.flatMap { area -> listOf(area to Part.BACKING) + battensIn(area, board).map { it to Part.BATTEN } } +
        rails.map { it to Part.RAIL }
}

private fun BoardAndBatten.battensIn(
    area: Rect,
    board: Rect,
): List<Rect> {
    val cutShort = area.height < board.height
    val besideLeft = cutShort && area.left > board.left
    val besideRight = cutShort && area.right < board.right
    val left = if (besideLeft) area.left - battenWidth else area.left
    val right = if (besideRight) area.right + battenWidth else area.right
    val count = battenCountIn(right - left)
    if (count < 2) return emptyList()
    val spacings = (right - left - battenWidth * count).splitFromCentre(count - 1)
    val lefts = spacings.runningFold(left) { at, spacing -> at + battenWidth + spacing }
    return lefts
        .map { area.copy(left = it, right = it + battenWidth) }
        .drop(if (besideLeft) 1 else 0)
        .dropLast(if (besideRight) 1 else 0)
}
