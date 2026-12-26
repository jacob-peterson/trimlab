package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.FrameCornerPlace
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.layout.frameCornerOf
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun PictureFrame.placementHandles(
    layer: LayerId,
    lowest: List<Rect>,
    reachesOpening: Boolean,
    grid: Precision,
): List<Handle> {
    val box = lowest[lowest.lastIndex / 2]
    val middle = Point(box.left + box.width / 2, box.bottom + box.height / 2)
    val rise = rise(layer, middle, box.bottom, grid)
    return listOf(slide(layer, middle, reachesOpening, grid).copy(crossing = rise.id), rise)
}

internal fun Layout.cornerHandles(
    layer: LayerId,
    frame: PictureFrame,
    grid: Precision,
): List<Handle> =
    listOf(true, false).flatMap { onTop ->
        listOf(true, false).mapNotNull { onLeft ->
            frameCornerOf(layer, frame, onLeft, onTop)
                ?.let { frame.corner(HandleId.FrameCorner(layer, onLeft, onTop), it, grid) }
        }
    }

private fun PictureFrame.corner(
    id: HandleId.FrameCorner,
    place: FrameCornerPlace,
    grid: Precision,
): Handle {
    val step = Length(grid.stepTicks)
    val margin =
        when {
            place.isBesideOpening -> openingMargin
            id.onLeft -> leftMargin
            else -> rightMargin
        }
    val outwards = maxOf(minOf(margin, place.roomToWallEnd) - step, Length.Zero)
    val range =
        if (id.onLeft) {
            place.x - outwards..place.x + place.roomInwards
        } else {
            place.x - place.roomInwards..place.x + outwards
        }
    val centred = Guide.FromGeometry(Geometry.CENTRED, place.x + rightMargin - leftMargin)
    val magnets = listOfNotNull(centred.takeUnless { place.isBesideOpening }) + studMarksIn(range)
    return Handle(
        id = id,
        axis = Axis.HORIZONTAL,
        at = Point(place.x, place.y),
        value = place.x,
        range = range,
        rules = SnapRules(grid, magnets.filter { it.at in range }),
        span = place.y..place.y,
        crossing =
            if (id.onTop) HandleId.TopMargin(id.layer) else HandleId.Of(id.layer, Measurement.BOTTOM_MARGIN),
    )
}

private fun PictureFrame.slide(
    layer: LayerId,
    middle: Point,
    reachesOpening: Boolean,
    grid: Precision,
): Handle {
    val step = Length(grid.stepTicks)
    val toLeft = if (reachesOpening) minOf(leftMargin, openingMargin) else leftMargin
    val toRight = if (reachesOpening) minOf(rightMargin, openingMargin) else rightMargin
    val range =
        leftMargin - maxOf(toLeft - step, Length.Zero)..leftMargin + maxOf(toRight - step, Length.Zero)
    val centred = (leftMargin + rightMargin) / 2
    return Handle(
        id = HandleId.Of(layer, Measurement.FRAMES_FROM_LEFT),
        axis = Axis.HORIZONTAL,
        at = middle,
        value = leftMargin,
        range = range,
        rules = SnapRules(grid, listOf(Guide.FromGeometry(Geometry.CENTRED, centred)).filter { it.at in range }),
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
