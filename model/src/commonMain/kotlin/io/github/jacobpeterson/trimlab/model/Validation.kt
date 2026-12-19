package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.DesignProblem.Side
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail

fun WallDesign.validate(): List<DesignProblem> = buildList {
    if (wall.width <= Length.Zero || wall.height <= Length.Zero) {
        add(DesignProblem.WallSizeNotPositive(wall))
    }
    layers.groupBy { it.id }
        .filterValues { it.size > 1 }
        .keys
        .forEach { add(DesignProblem.DuplicateLayerId(it)) }
    layers.forEach { addAll(it.validateOn(wall)) }
    addAll(railOverlaps())
}

private fun WallDesign.railOverlaps(): List<DesignProblem> {
    val boards = layers.mapNotNull { layer ->
        (layer.spec as? Baseboard)?.takeIf { it.height > Length.Zero }?.let { layer.id to it }
    }
    return layers.flatMap { layer ->
        val rail = layer.spec as? ChairRail
        if (rail == null || rail.railHeight <= Length.Zero) return@flatMap emptyList()
        boards.filter { (_, board) -> rail.bottom < board.height && rail.top > Length.Zero }
            .map { (boardId, board) ->
                DesignProblem.RailOverlapsBaseboard(layer.id, boardId, rail.bottom, board.height)
            }
    }
}

private fun TrimLayer.validateOn(wall: Wall): List<DesignProblem> = buildList {
    spec.measurements.forEach { (measurement, value) ->
        if (value <= Length.Zero) add(DesignProblem.MeasurementNotPositive(id, measurement))
    }
    if (spec.top <= spec.bottom) return@buildList
    if (spec.top > wall.height) {
        add(DesignProblem.LayerOutOfBounds(id, Side.TOP, spec.top - wall.height))
    }
    if (spec.bottom < Length.Zero) {
        add(DesignProblem.LayerOutOfBounds(id, Side.BOTTOM, -spec.bottom))
    }
}
