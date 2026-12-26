package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal val FurnishingSpec.outline: Rect get() = Rect(left, bottom, right, top)

internal fun Layout.furnishingCorners(
    layer: LayerId,
    furnishing: FurnishingSpec,
    grid: Precision,
): List<Handle> =
    listOf(true, false).flatMap { onTop ->
        val edge =
            if (furnishing.movesEdge(
                    onTop,
                )
            ) {
                edge(HandleId.FurnishingEdge(layer, onTop), furnishing, grid)
            } else {
                null
            }
        listOfNotNull(edge) +
            listOf(true, false).map { onLeft ->
                corner(HandleId.FurnishingCorner(layer, onLeft, onTop), furnishing, grid).copy(crossing = edge?.id)
            }
    }

private fun FurnishingSpec.movesEdge(onTop: Boolean): Boolean = !keepsShape && (onTop || !standsOnFloor)

private fun Layout.corner(
    id: HandleId.FurnishingCorner,
    furnishing: FurnishingSpec,
    grid: Precision,
): Handle {
    val across = if (id.onLeft) furnishing.right else bounds.width - furnishing.left
    val headroom = if (id.onTop) bounds.height - furnishing.bottom else furnishing.top
    val tallest = furnishing.mostWidth(headroom)?.takeIf { furnishing.keepsShape } ?: across
    val narrowest = minOf(furnishing.leastWidth, furnishing.width)
    val widest = maxOf(narrowest, minOf(across, tallest))

    fun sideAt(width: Length) = if (id.onLeft) furnishing.right - width else furnishing.left + width
    val x = sideAt(furnishing.width)
    val y = if (id.onTop) furnishing.top else furnishing.bottom
    val rise = furnishing.steepness
    val stock =
        if (furnishing is Television) {
            Television.StockScreens.sizes.map {
                Guide.FromStandard(Television.StockScreens, sideAt(furnishing.withScreen(it).width))
            }
        } else {
            emptyList()
        }
    return Handle(
        id = id,
        axis = Axis.HORIZONTAL,
        at = Point(x, y),
        value = x,
        range = minOf(sideAt(narrowest), sideAt(widest))..maxOf(sideAt(narrowest), sideAt(widest)),
        rules = SnapRules(grid, stock),
        span = y..y,
        place = GripPlace.AtCorner(furnishing.outline),
        diagonal = (if (id.onLeft == id.onTop) -rise else rise).takeIf { furnishing.keepsShape },
    )
}

private fun Layout.edge(
    id: HandleId.FurnishingEdge,
    furnishing: FurnishingSpec,
    grid: Precision,
): Handle {
    val least = minOf(furnishing.leastHeight, furnishing.height)
    val lowest = furnishing.bottom + least
    val y = if (id.onTop) furnishing.top else furnishing.bottom
    return Handle(
        id = id,
        axis = Axis.VERTICAL,
        at = Point(furnishing.centre, y),
        value = y,
        range =
            if (id.onTop) {
                lowest..maxOf(lowest, bounds.height)
            } else {
                Length.Zero..maxOf(Length.Zero, furnishing.top - least)
            },
        rules = SnapRules(grid),
        span = furnishing.left..furnishing.right,
        gripped = false,
    )
}
