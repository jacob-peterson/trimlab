package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.panelTopHandles(
    floor: Length,
    ceiling: Length,
    grid: Precision,
): List<Handle> {
    if (pieces.any { it.layer.spec is ChairRail }) return emptyList()
    return pieces.filter { it.layer.spec is BoardAndBatten }.groupBy { it.layer }.map { (layer, parts) ->
        val top = parts.maxOf { it.bounds.top }
        val highest = parts.filter { it.bounds.top == top }.maxBy { it.bounds.width }.bounds
        val lowest = (layer.spec as? BoardAndBatten)?.lowestBoard ?: Length.Zero
        Handle(
            id = HandleId.PanelTop(layer.id),
            axis = Axis.VERTICAL,
            at = Point(highest.left + highest.width / 2, top),
            value = top,
            range = minOf(floor + lowest, ceiling)..ceiling,
            rules = SnapRules(grid),
        )
    }
}
