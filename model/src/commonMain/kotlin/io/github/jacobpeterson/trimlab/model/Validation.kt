package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.DesignProblem.Measurement
import io.github.jacobpeterson.trimlab.model.DesignProblem.Side
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail

/**
 * Everything wrong with this design, or an empty list if it is sound. A design
 * with problems is still a design: nothing here throws, and the editor keeps
 * working while it shows the warnings.
 */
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

private fun TrimLayer.validateOn(wall: Wall): List<DesignProblem> = when (spec) {
    is Baseboard -> validateBaseboard(spec, wall)
    is ChairRail -> validateChairRail(spec, wall)
}

private fun TrimLayer.validateBaseboard(spec: Baseboard, wall: Wall): List<DesignProblem> = buildList {
    if (spec.height <= Length.Zero) {
        add(DesignProblem.MeasurementNotPositive(id, Measurement.BASEBOARD_HEIGHT))
    } else if (spec.height > wall.height) {
        add(DesignProblem.LayerOutOfBounds(id, Side.TOP, spec.height - wall.height))
    }
}

private fun TrimLayer.validateChairRail(spec: ChairRail, wall: Wall): List<DesignProblem> = buildList {
    if (spec.centerHeight <= Length.Zero) {
        add(DesignProblem.MeasurementNotPositive(id, Measurement.RAIL_CENTER_HEIGHT))
    }
    if (spec.railHeight <= Length.Zero) {
        add(DesignProblem.MeasurementNotPositive(id, Measurement.RAIL_HEIGHT))
        return@buildList
    }
    if (spec.top > wall.height) {
        add(DesignProblem.LayerOutOfBounds(id, Side.TOP, spec.top - wall.height))
    }
    if (spec.bottom < Length.Zero) {
        add(DesignProblem.LayerOutOfBounds(id, Side.BOTTOM, -spec.bottom))
    }
}
