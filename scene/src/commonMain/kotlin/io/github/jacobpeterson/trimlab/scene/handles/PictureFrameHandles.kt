package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.layout.WideColumnPlace
import io.github.jacobpeterson.trimlab.layout.framesReachAnOpening
import io.github.jacobpeterson.trimlab.layout.wideColumnOf
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.pictureFrameHandles(grid: Precision): List<Handle> =
    pieces
        .filter { it.part == Part.BOX && !it.cutShort }
        .groupBy { it.layer }
        .flatMap { (layer, boxes) ->
            val frame = layer.spec as? PictureFrame ?: return@flatMap emptyList()
            val rows =
                boxes
                    .map { it.bounds }
                    .groupBy { it.bottom }
                    .values
                    .toList()
            frame.handles(layer.id, rows, wideColumnOf(layer.id, frame), bounds, grid) +
                frame.marginHandles(layer.id, rows, grid) +
                cornerHandles(layer.id, frame, grid) +
                frame.placementHandles(layer.id, rows.first(), framesReachAnOpening(layer.id, frame), grid)
        }

private fun PictureFrame.handles(
    layer: LayerId,
    rows: List<List<Rect>>,
    wide: WideColumnPlace?,
    wall: Rect,
    grid: Precision,
): List<Handle> {
    val boxes = rows.first()
    val middle = boxes.first().let { it.bottom + it.height / 2 }
    val span = boxes.first().let { it.bottom..it.top }
    val free = boxes.gapsAwayFrom(wide, gap)
    val firstEdge = free.firstOrNull()?.first?.right ?: boxes.first().right
    val lastEdge = free.lastOrNull()?.second?.left ?: boxes.last().left
    val step = Length(grid.stepTicks)
    val widest = wall.width - smallestBox * boxCount
    val margin =
        Handle(
            id = HandleId.Of(layer, Measurement.SIDE_MARGIN),
            axis = Axis.HORIZONTAL,
            at = Point(boxes.first().left, middle),
            value = sideMargin,
            range = step..maxOf(step, (widest - gap * (boxCount - 1)) / 2),
            rules = SnapRules(grid),
            span = span,
        ).equalTo(gap).let {
            it.copy(
                rules = it.rules.copy(magnets = it.rules.magnets + studMarksIn(it.range)),
                gripped = leftMargin == sideMargin && rightMargin == sideMargin,
            )
        }
    return listOfNotNull(
        margin,
        if (boxCount < 2) {
            null
        } else {
            gapHandle(layer, Point(lastEdge, middle), span, widest, grid).copy(
                gripped =
                    wide == null || free.isNotEmpty(),
            )
        },
        Handle(
            id = HandleId.BoxCount(layer),
            axis = Axis.HORIZONTAL,
            at = Point(firstEdge, middle),
            value = firstEdge,
            range = wall.left..wall.right,
            rules = SnapRules(grid),
            span = span,
            gripped = wide == null || free.size > 1,
        ),
        wide?.handle(layer, middle, span, smallestBox, grid),
    ) +
        rows.zipWithNext().mapIndexed {
            split,
            (below, above),
            ->
            rowSplit(layer, split, below, above, grid)
        }
}

private fun PictureFrame.gapHandle(
    layer: LayerId,
    at: Point,
    span: ClosedRange<Length>,
    widest: Length,
    grid: Precision,
): Handle {
    val step = Length(grid.stepTicks)
    return Handle(
        id = HandleId.Of(layer, Measurement.BOX_GAP),
        axis = Axis.HORIZONTAL,
        at = at,
        value = gap,
        range = step..maxOf(step, (widest - leftMargin - rightMargin) / (boxCount - 1)),
        rules = SnapRules(grid),
        span = span,
    ).equalTo(sideMargin)
}

private fun List<Rect>.gapsAwayFrom(
    wide: WideColumnPlace?,
    gap: Length,
): List<Pair<Rect, Rect>> {
    if (wide == null) return emptyList()
    return zipWithNext().filter { (left, right) ->
        right.left - left.right == gap && left.right != wide.edge && right.left != wide.edge
    }
}

private fun WideColumnPlace.handle(
    layer: LayerId,
    middle: Length,
    span: ClosedRange<Length>,
    smallest: Length,
    grid: Precision,
): Handle {
    val ends = listOf(edgeAt(smallest), edgeAt(widestWith(smallest)))
    return Handle(
        id = HandleId.WideColumn(layer),
        axis = Axis.HORIZONTAL,
        at = Point(edge, middle),
        value = edge,
        range = ends.min()..ends.max(),
        rules = SnapRules(grid, listOf(Guide.FromGeometry(Geometry.EQUAL_COLUMNS, edgeAt(evenWidth)))),
        span = span,
    ).withinRange()
}

private fun PictureFrame.marginHandles(
    layer: LayerId,
    rows: List<List<Rect>>,
    grid: Precision,
): List<Handle> {
    val lowest = rows.first().last()
    val highest = rows.last().last()
    val step = Length(grid.stepTicks)
    val spare = lowest.height - smallestBox
    val top =
        Handle(
            id = HandleId.TopMargin(layer),
            axis = Axis.VERTICAL,
            at = Point(highest.left + highest.width / 2, highest.top),
            value = highest.top,
            range =
                highest.top -
                    maxOf(
                        spare,
                        Length.Zero,
                    )..maxOf(highest.top - maxOf(spare, Length.Zero), highest.top + topMargin - step),
            rules = SnapRules(grid).withMagnet(highest.top + topMargin - sideMargin),
            span = rows.last().first().left..highest.right,
        )
    val bottom =
        Handle(
            id = HandleId.Of(layer, Measurement.BOTTOM_MARGIN),
            axis = Axis.VERTICAL,
            at = Point(lowest.left + lowest.width / 2, lowest.bottom),
            value = bottomMargin,
            range = step..maxOf(step, bottomMargin + spare),
            rules = SnapRules(grid).withMagnet(sideMargin),
            span = rows.first().first().left..lowest.right,
        )
    return listOf(top.withinRange(), bottom.withinRange())
}

private fun SnapRules.withMagnet(at: Length): SnapRules =
    copy(
        magnets =
            magnets + Guide.FromGeometry(Geometry.EQUAL_MARGIN_AND_GAP, at),
    )

private fun Handle.withinRange(): Handle = copy(rules = rules.copy(magnets = rules.magnets.filter { it.at in range }))

private fun PictureFrame.rowSplit(
    layer: LayerId,
    split: Int,
    below: List<Rect>,
    above: List<Rect>,
    grid: Precision,
): Handle {
    val box = above.first()
    val bottom = below.first().bottom
    val top = box.top
    val range = bottom + smallestBox + gap..maxOf(bottom + smallestBox + gap, top - smallestBox)
    val stacked = top - bottom - gap
    return Handle(
        id = HandleId.RowSplit(layer, split),
        axis = Axis.VERTICAL,
        at = Point(box.left + box.width / 2, box.bottom),
        value = box.bottom,
        range = range,
        rules =
            SnapRules(
                grid,
                listOf(
                    Guide.FromGeometry(Geometry.EQUAL_ROWS, top - stacked / 2),
                    Guide.FromGeometry(Geometry.UPPER_THIRD, top - stacked / 3),
                ).filter { it.at in range },
            ),
        span = below.first().left..below.last().right,
    )
}

private fun Handle.equalTo(other: Length): Handle {
    if (other !in range) return this
    return copy(rules = rules.copy(magnets = rules.magnets + Guide.FromGeometry(Geometry.EQUAL_MARGIN_AND_GAP, other)))
}
