package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.battenSpacingHandles(grid: Precision): List<Handle> =
    pieces
        .filter { it.part == Part.BATTEN }
        .groupBy { it.layer }
        .mapNotNull { (layer, battens) ->
            val spec = layer.spec as? BoardAndBatten ?: return@mapNotNull null
            val second = battens.getOrNull(1)?.bounds ?: return@mapNotNull null
            val step = Length(grid.stepTicks)
            val range = step..maxOf(step, bounds.width - spec.battenWidth * 2)
            val onStuds = Guide.FromGeometry(Geometry.STUD_SPACING, StudSpacing - spec.battenWidth)
            Handle(
                id = HandleId.BattenSpacing(layer.id),
                axis = Axis.HORIZONTAL,
                at = Point(second.left, second.bottom + second.height / 2),
                value = spec.targetSpacing,
                range = range,
                rules = SnapRules(grid, listOf(onStuds).filter { it.at in range }),
                span = second.bottom..second.top,
            )
        }
