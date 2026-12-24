package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.trimlab.model.trim.GridPanel

internal fun GridPanel.partsIn(
    region: Rect,
    stops: List<Rect>,
): List<Pair<Rect, Part>> {
    val rails = railsIn(region).flatMap { it.between(stops) }
    val areas = region.around(stops)
    val battens =
        areas
            .flatMap { it.uprightsWithin(region, battenWidth, ::battenCountIn) }
            .flatMap { batten -> batten.stackedBetween(rails.mapNotNull { it.intersect(batten) }) }
    return areas.map { it to Part.BACKING } + battens.map { it to Part.BATTEN } + rails.map { it to Part.RAIL }
}

private fun GridPanel.railsIn(region: Rect): List<Rect> {
    val count = railCountIn(region.height)
    if (count < 2) return emptyList()
    return (region.height - battenWidth * count)
        .splitFromCentre(count - 1)
        .runningFold(region.bottom) { at, spacing -> at + battenWidth + spacing }
        .map { region.copy(bottom = it, top = it + battenWidth) }
}
