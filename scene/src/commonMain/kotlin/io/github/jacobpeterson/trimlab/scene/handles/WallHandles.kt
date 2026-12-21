package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Rect.wallHandles(grid: Precision): List<Handle> {
    val step =
        when (grid) {
            is Precision.Fraction -> ImperialWallStep
            is Precision.Millimetres -> MetricWallStep
        }
    val width =
        Handle(
            id = HandleId.WallWidth,
            axis = Axis.HORIZONTAL,
            at = Point(right, bottom + height / 2),
            value = width,
            range = SmallestWall..LongestWall,
            rules = SnapRules(grid, step = step),
            span = bottom..top,
        )
    val heightRange = SmallestWall..TallestWall
    val height =
        Handle(
            id = HandleId.WallHeight,
            axis = Axis.VERTICAL,
            at = Point(left + this.width / 2, top),
            value = height,
            range = heightRange,
            rules = SnapRules(grid, CeilingHeights.map { Guide.FromGeometry(Geometry.CEILING_HEIGHT, it) }, step),
            span = left..right,
        )
    return listOf(width, height)
}

fun Rect.withRoomFor(handle: HandleId?): Rect =
    when (handle) {
        HandleId.WallWidth -> copy(right = left + width * ROOM_PERCENT / 100)
        HandleId.WallHeight -> copy(top = bottom + height * ROOM_PERCENT / 100)
        else -> this
    }

val CeilingHeights: List<Length> = listOf(8L, 9L, 10L).map { Length.feetAndInches(it) }

private val SmallestWall = Length.inches(12)
private val LongestWall = Length.feetAndInches(40)
private val TallestWall = Length.feetAndInches(20)
private const val ROOM_PERCENT = 150

private val ImperialWallStep = Length.inches(1)
private val MetricWallStep = Length.millimetres(10)
