package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame

internal fun Layout.pictureFrameHandles(grid: Precision): List<Handle> = pieces
    .filter { it.part == Part.BOX }
    .groupBy { it.layer }
    .flatMap { (layer, boxes) ->
        val frame = layer.spec as? PictureFrame ?: return@flatMap emptyList()
        frame.handles(layer.id, boxes.map { it.bounds }, bounds, grid)
    }

private fun PictureFrame.handles(layer: LayerId, boxes: List<Rect>, wall: Rect, grid: Precision): List<Handle> {
    val middle = boxes.first().let { it.bottom + it.height / 2 }
    val span = boxes.first().let { it.bottom..it.top }
    val firstEdge = boxes.first().right
    val step = Length(grid.stepTicks)
    val smallest = moldingWidth * PictureFrame.SMALLEST_BOX_IN_MOLDINGS
    val widest = wall.width - smallest * boxCount
    val margin = Handle(
        id = HandleId.SideMargin(layer),
        axis = Axis.HORIZONTAL,
        at = Point(boxes.first().left, middle),
        value = sideMargin,
        range = step..maxOf(step, (widest - gap * (boxCount - 1)) / 2),
        rules = SnapRules(grid),
        span = span,
    ).equalTo(gap).let { it.copy(rules = it.rules.copy(magnets = it.rules.magnets + studMarksIn(it.range))) }
    val gapHandle = if (boxCount < 2) {
        null
    } else {
        Handle(
            id = HandleId.BoxGap(layer),
            axis = Axis.HORIZONTAL,
            at = Point(boxes.last().left, middle),
            value = gap,
            range = step..maxOf(step, (widest - sideMargin * 2) / (boxCount - 1)),
            rules = SnapRules(grid),
            span = span,
        ).equalTo(sideMargin)
    }
    return listOfNotNull(
        margin,
        gapHandle,
        Handle(
            id = HandleId.BoxCount(layer),
            axis = Axis.HORIZONTAL,
            at = Point(firstEdge, middle),
            value = firstEdge,
            range = wall.left..wall.right,
            rules = SnapRules(grid),
            span = span,
        ),
    )
}

private fun Handle.equalTo(other: Length): Handle {
    if (other !in range) return this
    return copy(rules = rules.copy(magnets = rules.magnets + Guide.FromGeometry(Geometry.EQUAL_MARGIN_AND_GAP, other)))
}
