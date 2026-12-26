package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun PictureFrame.placementHandles(
    layer: LayerId,
    lowest: List<Rect>,
    grid: Precision,
): List<Handle> {
    val box = lowest[lowest.lastIndex / 2]
    val middle = Point(box.left + box.width / 2, box.bottom + box.height / 2)
    val rise = rise(layer, middle, box.bottom, grid)
    return listOf(slide(layer, middle, grid).copy(crossing = rise.id), rise)
}

internal fun PictureFrame.cornerHandles(
    layer: LayerId,
    rows: List<List<Rect>>,
    wallWidth: Length,
    grid: Precision,
): List<Handle> =
    listOf(true, false).flatMap { onTop ->
        listOf(true, false).map { onLeft -> corner(HandleId.FrameCorner(layer, onLeft, onTop), rows, wallWidth, grid) }
    }

private fun PictureFrame.corner(
    id: HandleId.FrameCorner,
    rows: List<List<Rect>>,
    wallWidth: Length,
    grid: Precision,
): Handle {
    val step = Length(grid.stepTicks)
    val spare = maxOf(framesWidthIn(wallWidth) - leastFramesWidth, Length.Zero)
    val x = if (id.onLeft) rows.first().first().left else rows.first().last().right
    val y = if (id.onTop) rows.last().last().top else rows.first().last().bottom
    val range =
        if (id.onLeft) {
            x - maxOf(leftMargin - step, Length.Zero)..x + spare
        } else {
            x - spare..x + maxOf(rightMargin - step, Length.Zero)
        }
    val centred = x + rightMargin - leftMargin
    val magnets = listOf(Guide.FromGeometry(Geometry.CENTRED, centred)) + studMarksIn(range)
    return Handle(
        id = id,
        axis = Axis.HORIZONTAL,
        at = Point(x, y),
        value = x,
        range = range,
        rules = SnapRules(grid, magnets.filter { it.at in range }),
        span = y..y,
        crossing =
            if (id.onTop) HandleId.TopMargin(id.layer) else HandleId.Of(id.layer, Measurement.BOTTOM_MARGIN),
    )
}

private fun PictureFrame.slide(
    layer: LayerId,
    middle: Point,
    grid: Precision,
): Handle {
    val step = Length(grid.stepTicks)
    return Handle(
        id = HandleId.Of(layer, Measurement.FRAMES_FROM_LEFT),
        axis = Axis.HORIZONTAL,
        at = middle,
        value = leftMargin,
        range = step..maxOf(step, sideMargin * 2 - step),
        rules = SnapRules(grid, listOf(Guide.FromGeometry(Geometry.CENTRED, sideMargin))),
        span = middle.y..middle.y,
    )
}

private fun PictureFrame.rise(
    layer: LayerId,
    middle: Point,
    bottom: Length,
    grid: Precision,
): Handle {
    val step = Length(grid.stepTicks)
    val floor = bottom - bottomMargin
    return Handle(
        id = HandleId.Of(layer, Measurement.FRAMES_FROM_FLOOR),
        axis = Axis.VERTICAL,
        at = middle,
        value = bottom,
        range = floor + step..maxOf(floor + step, bottom + topMargin - step),
        rules = SnapRules(grid, listOf(Guide.FromGeometry(Geometry.CENTRED, floor + (bottomMargin + topMargin) / 2))),
        gripped = false,
    )
}
