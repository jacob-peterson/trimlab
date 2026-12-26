package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.Slats
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.slatGapHandles(grid: Precision): List<Handle> =
    pieces
        .filter { it.part == Part.SLAT }
        .groupBy { it.layer }
        .mapNotNull { (layer, slats) ->
            val spec = layer.spec as? Slats ?: return@mapNotNull null
            val second = slats.map { it.bounds }.secondAcross() ?: return@mapNotNull null
            val step = Length(grid.stepTicks)
            Handle(
                id = HandleId.Of(layer.id, Measurement.SLAT_GAP),
                axis = Axis.HORIZONTAL,
                at = Point(second.left, second.bottom + second.height / 2),
                value = spec.targetGap,
                range = step..maxOf(step, bounds.width - spec.slatWidth * 2),
                rules = SnapRules(grid),
                span = second.bottom..second.top,
            )
        }
