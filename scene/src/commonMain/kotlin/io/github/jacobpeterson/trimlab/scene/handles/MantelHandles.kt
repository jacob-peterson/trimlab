package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.mantelShelfHandles(
    ceiling: Length,
    grid: Precision,
): List<Handle> =
    pieces.filter { it.part == Part.MANTEL_SHELF }.distinctBy { it.layer.id }.mapNotNull { shelf ->
        val mantel = shelf.layer.spec as? Mantel ?: return@mapNotNull null
        val fireplace =
            openings.firstOrNull {
                it.kind == OpeningKind.FIREPLACE &&
                    it.left - mantel.reach == shelf.uncut.left &&
                    it.top + mantel.rise == shelf.uncut.bottom
            } ?: return@mapNotNull null
        val lowest = fireplace.top + Length(grid.stepTicks)
        val range = lowest..maxOf(lowest, ceiling - mantel.shelfThickness)
        val safe = fireplace.top - fireplace.tileBorder + Mantel.ShelfClearance
        val shown = shelf.bounds.intersect(bounds) ?: return@mapNotNull null
        Handle(
            id = HandleId.MantelShelf(shelf.layer.id),
            axis = Axis.VERTICAL,
            at = Point(shown.left + shown.width / 2, shelf.uncut.bottom),
            value = shelf.uncut.bottom,
            range = range,
            rules =
                SnapRules(
                    grid,
                    listOf(Guide.FromGeometry(Geometry.FIRE_CLEARANCE, safe)).filter { it.at in range },
                ),
            span = shown.left..shown.right,
        )
    }
