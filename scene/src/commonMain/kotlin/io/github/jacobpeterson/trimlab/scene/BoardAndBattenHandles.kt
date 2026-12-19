package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten

internal fun Layout.battenSpacingHandles(grid: Precision): List<Handle> = pieces
    .filter { it.part == Part.BATTEN }
    .groupBy { it.layer }
    .mapNotNull { (layer, battens) ->
        val spec = layer.spec as? BoardAndBatten ?: return@mapNotNull null
        val second = battens.getOrNull(1)?.bounds ?: return@mapNotNull null
        val step = Length(grid.stepTicks)
        Handle(
            id = HandleId.BattenSpacing(layer.id),
            axis = Axis.HORIZONTAL,
            at = Point(second.left, second.bottom + second.height / 2),
            value = spec.targetSpacing,
            range = step..maxOf(step, bounds.width - spec.battenWidth * 2),
            rules = SnapRules(grid),
            span = second.bottom..second.top,
        )
    }
