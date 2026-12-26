package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.openingHandles(grid: Precision): List<Handle> =
    openings.flatMap { opening ->
        val others = openings.filter { it.id != opening.id }
        opening.handles(others, bounds.width, bounds.height, grid).map { it.gripsOn(bounds) }
    }

private fun Handle.gripsOn(wall: Rect): Handle = copy(gripped = gripped && at.x in wall.left..wall.right)

private fun Opening.middleOn(wallWidth: Length): Length {
    val from = maxOf(left, Length.Zero)
    val to = minOf(right, wallWidth)
    return if (from < to) from + (to - from) / 2 else left + width / 2
}

private fun Opening.handles(
    others: List<Opening>,
    wallWidth: Length,
    wallHeight: Length,
    grid: Precision,
): List<Handle> {
    val centreX = left + width / 2
    val lowest = leastOnWall - width / 2
    val position =
        Handle(
            id = HandleId.OpeningPosition(id),
            axis = Axis.HORIZONTAL,
            at = Point(middleOn(wallWidth), bottom + height / 2),
            value = centreX,
            range = lowest..maxOf(lowest, wallWidth - leastOnWall + width / 2),
            rules =
                SnapRules(
                    grid,
                    listOf(
                        Guide.FromGeometry(Geometry.CENTRED, wallWidth / 2),
                        Guide.FromGeometry(Geometry.WALL_EDGE, width / 2),
                        Guide.FromGeometry(Geometry.WALL_EDGE, wallWidth - width / 2),
                    ) +
                        others
                            .flatMap { other ->
                                listOf(other.left + width / 2, other.left + other.width / 2, other.right - width / 2)
                            }.map { Guide.FromGeometry(Geometry.IN_LINE, it) },
                ),
            span = bottom..top,
        ).withMagnetsInRange()
    val sill = sill(others, wallWidth, wallHeight, grid)
    val sizes = sizeHandles(others, wallWidth, wallHeight, grid)
    if (kind == OpeningKind.OUTLET) {
        return listOf(position.copy(crossing = sill?.id, place = GripPlace.Beside(width / 2))) +
            (listOfNotNull(sill) + sizes).map { it.copy(gripped = false) }
    }
    return listOfNotNull(position, sill) + sizes + listOfNotNull(tileHandle(grid))
}

private fun Opening.tileHandle(grid: Precision): Handle? {
    if (kind != OpeningKind.FIREPLACE) return null
    val step = Length(grid.stepTicks)
    val edge = left + tileBorder
    return Handle(
        id = HandleId.TileWidth(id),
        axis = Axis.HORIZONTAL,
        at = Point(edge, bottom + (height - tileBorder) / GRIP_ABOVE_FLOOR_SHARE),
        value = edge,
        range = left + step..left + maxOf(step, widestTile),
        rules = SnapRules(grid),
        span = bottom..top - tileBorder,
    )
}

private fun Opening.sill(
    others: List<Opening>,
    wallWidth: Length,
    wallHeight: Length,
    grid: Precision,
): Handle? {
    if (kind.standsOnFloor) return null
    return Handle(
        id = HandleId.OpeningSill(id),
        axis = Axis.VERTICAL,
        at = Point(middleOn(wallWidth), bottom),
        value = bottom,
        range = Length.Zero..maxOf(Length.Zero, wallHeight - height),
        rules =
            SnapRules(
                grid,
                listOf(Guide.FromGeometry(Geometry.FLOOR, Length.Zero)) +
                    others.flatMap { listOf(it.bottom, it.top - height) }.map {
                        Guide.FromGeometry(Geometry.IN_LINE, it)
                    },
            ),
        span = left..right,
    ).withMagnetsInRange()
}

private fun Opening.sizeHandles(
    others: List<Opening>,
    wallWidth: Length,
    wallHeight: Length,
    grid: Precision,
): List<Handle> {
    val step = Length(grid.stepTicks)
    val narrowest = maxOf(left + step, minOf(right, leastOnWall))
    val widest = if (kind.mayRunPastTheWall) wallWidth + maxOf(left, Length.Zero) else wallWidth
    val widen =
        Handle(
            id = HandleId.OpeningWidth(id),
            axis = Axis.HORIZONTAL,
            at = Point(right, bottom + height / if (left < Length.Zero) GRIP_ABOVE_FLOOR_SHARE else 2),
            value = right,
            range = narrowest..maxOf(narrowest, widest),
            rules =
                SnapRules(
                    grid,
                    listOf(Guide.FromGeometry(Geometry.WALL_EDGE, wallWidth)) +
                        others.map { Guide.FromGeometry(Geometry.IN_LINE, it.right) },
                ),
            span = bottom..top,
        )
    val heighten =
        Handle(
            id = HandleId.OpeningHeight(id),
            axis = Axis.VERTICAL,
            at = Point(middleOn(wallWidth), top),
            value = top,
            range = bottom + step..maxOf(bottom + step, wallHeight),
            rules = SnapRules(grid, others.map { Guide.FromGeometry(Geometry.IN_LINE, it.top) }),
            span = left..right,
        )
    return listOf(widen, heighten).map { it.withMagnetsInRange() }
}

internal fun Handle.withMagnetsInRange(): Handle =
    copy(rules = rules.copy(magnets = rules.magnets.filter { it.at in range }.distinctBy { it.at }))

private const val GRIP_ABOVE_FLOOR_SHARE = 4
