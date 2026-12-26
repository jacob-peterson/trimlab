package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.GridPanel
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.rowSpacingHandles(grid: Precision): List<Handle> =
    pieces
        .groupBy { it.layer }
        .mapNotNull { (layer, parts) ->
            val spec = layer.spec as? GridPanel ?: return@mapNotNull null
            val rails = parts.filter { it.part == Part.RAIL }.map { it.bounds }
            val lowest = rails.minOfOrNull { it.bottom } ?: return@mapNotNull null
            val highest = rails.maxOf { it.top }
            val secondRow = rails.filter { it.bottom > lowest }.minOfOrNull { it.bottom } ?: return@mapNotNull null
            val second = rails.filter { it.bottom == secondRow }.maxBy { it.width }
            val step = Length(grid.stepTicks)
            val range = step..maxOf(step, highest - lowest - spec.battenWidth * 2)
            val battens = parts.filter { it.part == Part.BATTEN }.map { it.bounds }
            val square =
                battens.secondAcross()?.let {
                    Guide.FromGeometry(Geometry.SQUARE, it.left - battens.first().right)
                }
            Handle(
                id = HandleId.Of(layer.id, Measurement.ROW_SPACING),
                axis = Axis.VERTICAL,
                at = Point(second.left + second.width / 2, second.bottom),
                value = spec.targetRowSpacing,
                range = range,
                rules = SnapRules(grid, listOfNotNull(square).filter { it.at in range }),
                span = second.left..second.right,
            )
        }
