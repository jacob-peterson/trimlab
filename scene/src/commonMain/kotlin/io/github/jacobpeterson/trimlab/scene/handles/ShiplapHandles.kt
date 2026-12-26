package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.boardFaceHandles(grid: Precision): List<Handle> =
    pieces
        .filter { it.part == Part.BOARD }
        .groupBy { it.layer }
        .mapNotNull { (layer, boards) ->
            val spec = layer.spec as? Shiplap ?: return@mapNotNull null
            val full = boards.firstOrNull { it.bounds.height == spec.boardFace }?.bounds ?: return@mapNotNull null
            val step = Length(grid.stepTicks)
            Handle(
                id = HandleId.Of(layer.id, Measurement.BOARD_FACE),
                axis = Axis.VERTICAL,
                at = Point(full.left + full.width / 2, full.top),
                value = spec.boardFace,
                range = step..maxOf(step, boards.last().bounds.top - boards.first().bounds.bottom),
                rules = SnapRules(grid),
            )
        }
