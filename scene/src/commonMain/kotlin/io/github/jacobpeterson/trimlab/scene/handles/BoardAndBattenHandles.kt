package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.GridPanel
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.battenSpacingHandles(grid: Precision): List<Handle> =
    pieces
        .filter { it.part == Part.BATTEN }
        .groupBy { it.layer }
        .mapNotNull { (layer, battens) ->
            val (battenWidth, targetSpacing) =
                when (val spec = layer.spec) {
                    is BoardAndBatten -> spec.battenWidth to spec.targetSpacing
                    is GridPanel -> spec.battenWidth to spec.targetSpacing
                    else -> return@mapNotNull null
                }
            val second = battens.map { it.bounds }.secondAcross() ?: return@mapNotNull null
            val step = Length(grid.stepTicks)
            val range = step..maxOf(step, bounds.width - battenWidth * 2)
            val onStuds = Guide.FromGeometry(Geometry.STUD_SPACING, StudSpacing - battenWidth)
            Handle(
                id = HandleId.Of(layer.id, Measurement.BATTEN_SPACING),
                axis = Axis.HORIZONTAL,
                at = Point(second.left, second.bottom + second.height / 2),
                value = targetSpacing,
                range = range,
                rules = SnapRules(grid, listOf(onStuds).filter { it.at in range }),
                span = second.bottom..second.top,
            )
        }

internal fun List<Rect>.secondAcross(): Rect? = firstOrNull { it.left > first().left }
