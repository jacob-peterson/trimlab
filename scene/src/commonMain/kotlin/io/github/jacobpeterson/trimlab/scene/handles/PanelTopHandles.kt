package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.WainscotSpec
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.panelTopHandles(
    floor: Length,
    ceiling: Length,
    grid: Precision,
): List<Handle> {
    if (pieces.any { it.layer.spec is ChairRail }) return emptyList()
    return pieces.filter { it.layer.spec is WainscotSpec }.groupBy { it.layer }.mapNotNull { (layer, parts) ->
        val spec = layer.spec as? WainscotSpec ?: return@mapNotNull null
        val top = parts.maxOf { it.bounds.top }
        val highest =
            parts.map { it.bounds }.filter { it.top == top }.let { reaching ->
                val widest = reaching.maxOf { it.width }
                reaching.filter { it.width == widest }.run { get(size / 2) }
            }
        val range = minOf(floor + spec.lowestTop, ceiling)..ceiling
        Handle(
            id = HandleId.Of(layer.id, Measurement.PANEL_HEIGHT),
            axis = Axis.VERTICAL,
            at = Point(highest.left + highest.width / 2, top),
            value = top,
            range = range,
            rules = SnapRules(grid, spec.guidesFor(Measurement.PANEL_HEIGHT, wall).filter { it.at in range }),
        )
    }
}
