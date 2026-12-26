package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.builtInHandles(
    ceiling: Length,
    grid: Precision,
): List<Handle> {
    val builtIns =
        pieces
            .mapNotNull { piece -> (piece.layer.spec as? BuiltIn)?.let { piece.layer.id to it.under(ceiling) } }
            .distinct()
    return builtIns.flatMap { (layer, builtIn) ->
        val others = builtIns.filter { it.first != layer }.map { it.second }
        val edges = openings.flatMap { listOf(it.left, it.right) } + others.flatMap { listOf(it.left, it.right) }
        listOfNotNull(
            slide(layer, builtIn, edges, grid),
            widen(layer, builtIn, edges, grid),
            raise(layer, builtIn, ceiling, grid).takeIf { builtIn.hasShelves },
            raiseCabinets(layer, builtIn, others, ceiling, grid).takeIf { builtIn.hasCabinets },
        ).map { it.withMagnetsInRange() }
    }
}

private fun Layout.slide(
    layer: LayerId,
    builtIn: BuiltIn,
    edges: List<Length>,
    grid: Precision,
): Handle {
    val half = builtIn.width / 2
    val centre = builtIn.left + half
    return Handle(
        id = HandleId.BuiltInPosition(layer),
        axis = Axis.HORIZONTAL,
        at = Point(centre, builtIn.lowerMiddle),
        value = centre,
        range = half..maxOf(half, bounds.width - half),
        rules =
            SnapRules(
                grid,
                listOf(
                    Guide.FromGeometry(Geometry.CENTRED, bounds.width / 2),
                    Guide.FromGeometry(Geometry.WALL_EDGE, half),
                    Guide.FromGeometry(Geometry.WALL_EDGE, bounds.width - half),
                ) + edges.flatMap { listOf(it - half, it + half) }.map { Guide.FromGeometry(Geometry.IN_LINE, it) },
            ),
        span = Length.Zero..builtIn.top,
    )
}

private fun Layout.widen(
    layer: LayerId,
    builtIn: BuiltIn,
    edges: List<Length>,
    grid: Precision,
): Handle {
    val narrowest = builtIn.left + BuiltIn.LeastWidth
    return Handle(
        id = HandleId.BuiltInWidth(layer),
        axis = Axis.HORIZONTAL,
        at = Point(builtIn.right, builtIn.lowerMiddle),
        value = builtIn.right,
        range = narrowest..maxOf(narrowest, bounds.width),
        rules =
            SnapRules(
                grid,
                edges.map { Guide.FromGeometry(Geometry.IN_LINE, it) } +
                    Guide.FromGeometry(Geometry.WALL_EDGE, bounds.width),
            ),
        span = Length.Zero..builtIn.top,
    )
}

private fun raise(
    layer: LayerId,
    builtIn: BuiltIn,
    ceiling: Length,
    grid: Precision,
): Handle =
    Handle(
        id = HandleId.Of(layer, Measurement.BUILT_IN_HEIGHT),
        axis = Axis.VERTICAL,
        at = Point(builtIn.left + builtIn.width / 2, builtIn.top),
        value = builtIn.top,
        range = builtIn.lowestTop..maxOf(builtIn.lowestTop, ceiling),
        rules = SnapRules(grid, listOf(Guide.FromGeometry(Geometry.CEILING, ceiling))),
        span = builtIn.left..builtIn.right,
    )

private fun Layout.raiseCabinets(
    layer: LayerId,
    builtIn: BuiltIn,
    others: List<BuiltIn>,
    ceiling: Length,
    grid: Precision,
): Handle {
    val highest = if (builtIn.hasShelves) builtIn.height - BuiltIn.LeastHeight else ceiling
    val inLine = others.filter { it.hasCabinets }.map { it.cabinetHeight } + openings.map { it.bottom }
    return Handle(
        id = HandleId.Of(layer, Measurement.CABINET_HEIGHT),
        axis = Axis.VERTICAL,
        at = Point(builtIn.left + builtIn.width / CABINET_GRIP_SHARE, builtIn.cabinetHeight),
        value = builtIn.cabinetHeight,
        range = BuiltIn.LeastHeight..maxOf(BuiltIn.LeastHeight, highest),
        rules = SnapRules(grid, inLine.map { Guide.FromGeometry(Geometry.IN_LINE, it) }),
        span = builtIn.left..builtIn.right,
    )
}

private const val CABINET_GRIP_SHARE = 5
private val BuiltIn.lowerMiddle: Length get() = (if (hasCabinets) cabinetHeight else height) / 2
