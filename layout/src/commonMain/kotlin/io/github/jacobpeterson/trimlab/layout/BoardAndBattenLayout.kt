package io.github.jacobpeterson.trimlab.layout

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
    return areas.flatMap { area ->
        listOf(area to Part.BACKING) +
            area.uprightsWithin(board, battenWidth, ::battenCountIn).map { it to Part.BATTEN }
    } + rails.map { it to Part.RAIL }
}
