package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.beadSpacingHandles(grid: Precision): List<Handle> =
    pieces
        .filter { it.part == Part.BEADED_BOARD }
        .groupBy { it.layer }
        .mapNotNull { (layer, boards) ->
            val spec = layer.spec as? BeadBoard ?: return@mapNotNull null
            val full = boards.filter { it.bounds.width == spec.boardWidth && it.notches.isEmpty() }
            val board = (full.maxByOrNull { it.bounds.height } ?: boards.last()).bounds
            if (spec.beadSpacing >= board.width) return@mapNotNull null
            val step = Length(grid.stepTicks)
            val range = step..maxOf(step, spec.boardWidth - step)
            Handle(
                id = HandleId.Of(layer.id, Measurement.BEAD_SPACING),
                axis = Axis.HORIZONTAL,
                at = Point(board.left + spec.beadSpacing, board.bottom + board.height / 2),
                value = spec.beadSpacing,
                range = range,
                rules =
                    SnapRules(
                        grid,
                        listOf(Guide.FromGeometry(Geometry.CENTRE_BEAD, spec.boardWidth / 2)).filter {
                            it.at in
                                range
                        },
                    ),
                span = board.bottom..board.top,
            )
        }
