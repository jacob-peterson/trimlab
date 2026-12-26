package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.shelvesHandles(grid: Precision): List<Handle> {
    val sets =
        pieces.mapNotNull { piece -> (piece.layer.spec as? Shelves)?.let { piece.layer.id to it } }.distinct()
    return sets.flatMap { (layer, shelves) ->
        val others = sets.filter { it.first != layer }.map { it.second }
        listOfNotNull(
            slide(layer, shelves, others, grid),
            rise(layer, shelves, others, grid),
            widen(layer, shelves, grid),
            spread(layer, shelves, grid),
        ).map { it.withMagnetsInRange() }
    }
}

private fun Layout.slide(
    layer: LayerId,
    shelves: Shelves,
    others: List<Shelves>,
    grid: Precision,
): Handle {
    val half = shelves.width / 2
    val centre = shelves.left + half
    val neighbours =
        openings.flatMap { listOf(it.left + half, it.left + it.width / 2, it.right - half) } +
            others.flatMap { listOf(it.left + half, it.right - half) }
    return Handle(
        id = HandleId.ShelvesPosition(layer),
        axis = Axis.HORIZONTAL,
        at = Point(centre, shelves.top - shelves.thickness / 2),
        value = centre,
        range = half..maxOf(half, bounds.width - half),
        rules =
            SnapRules(
                grid,
                listOf(Guide.FromGeometry(Geometry.CENTRED, bounds.width / 2)) +
                    neighbours.map { Guide.FromGeometry(Geometry.IN_LINE, it) },
            ),
        span = shelves.bottom..shelves.top,
        crossing = HandleId.Of(layer, Measurement.SHELVES_FROM_FLOOR),
    )
}

private fun Layout.rise(
    layer: LayerId,
    shelves: Shelves,
    others: List<Shelves>,
    grid: Precision,
): Handle {
    val neighbours = openings.flatMap { listOf(it.bottom, it.top - shelves.height) } + others.map { it.bottom }
    return Handle(
        id = HandleId.Of(layer, Measurement.SHELVES_FROM_FLOOR),
        axis = Axis.VERTICAL,
        at = Point(shelves.left + shelves.width / 2, shelves.bottom),
        value = shelves.bottom,
        range = Length.Zero..maxOf(Length.Zero, bounds.height - shelves.height),
        rules = SnapRules(grid, neighbours.map { Guide.FromGeometry(Geometry.IN_LINE, it) }),
        span = shelves.left..shelves.right,
        gripped = false,
    )
}

private fun Layout.widen(
    layer: LayerId,
    shelves: Shelves,
    grid: Precision,
): Handle {
    val narrowest = shelves.left + Length(grid.stepTicks)
    return Handle(
        id = HandleId.ShelfWidth(layer),
        axis = Axis.HORIZONTAL,
        at = Point(shelves.right, shelves.bottom + shelves.thickness / 2),
        value = shelves.right,
        range = narrowest..maxOf(narrowest, bounds.width),
        rules = SnapRules(grid, openings.map { Guide.FromGeometry(Geometry.IN_LINE, it.right) }),
        span = shelves.bottom..shelves.top,
    )
}

private fun spread(
    layer: LayerId,
    shelves: Shelves,
    grid: Precision,
): Handle? {
    if (shelves.count == 1) return null
    val closest = (shelves.thickness + Length(grid.stepTicks)) * (shelves.count - 1)
    val x = shelves.left + shelves.width / SPREAD_GRIP_SHARE
    return Handle(
        id = HandleId.ShelfGap(layer),
        axis = Axis.VERTICAL,
        at = Point(x, shelves.bottom),
        value = shelves.bottom,
        range = Length.Zero..maxOf(Length.Zero, shelves.undersides.last() - closest),
        rules = SnapRules(grid),
        span = x..x,
    )
}

private const val SPREAD_GRIP_SHARE = 6
