package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.layout.Rect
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
            frame.handles(layer.id, boxes.map { it.bounds }, bounds, grid)
        }

private fun PictureFrame.handles(
    layer: LayerId,
    all: List<Rect>,
    wall: Rect,
    grid: Precision,
): List<Handle> {
    val rows = all.groupBy { it.bottom }.values.toList()
    val boxes = rows.first()
    val middle = boxes.first().let { it.bottom + it.height / 2 }
    val span = boxes.first().let { it.bottom..it.top }
    val firstEdge = boxes.first().right
    val step = Length(grid.stepTicks)
    val smallest = moldingWidth * PictureFrame.SMALLEST_BOX_IN_MOLDINGS
    val widest = wall.width - smallest * boxCount
    val margin =
        Handle(
            id = HandleId.Of(layer, Measurement.SIDE_MARGIN),
            axis = Axis.HORIZONTAL,
            at = Point(boxes.first().left, middle),
            value = sideMargin,
            range = step..maxOf(step, (widest - gap * (boxCount - 1)) / 2),
            rules = SnapRules(grid),
            span = span,
        ).equalTo(gap).let { it.copy(rules = it.rules.copy(magnets = it.rules.magnets + studMarksIn(it.range))) }
    val gapHandle =
        if (boxCount < 2) {
            null
        } else {
            Handle(
                id = HandleId.Of(layer, Measurement.BOX_GAP),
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
    ) +
        rows.zipWithNext().mapIndexed {
            split,
            (below, above),
            ->
            rowSplit(layer, split, below, above, grid)
        } +
        marginHandles(layer, rows, grid)
}

private fun PictureFrame.marginHandles(
    layer: LayerId,
    rows: List<List<Rect>>,
    grid: Precision,
): List<Handle> {
    val lowest = rows.first().last()
    val highest = rows.last().last()
    val step = Length(grid.stepTicks)
    val spare = lowest.height - moldingWidth * PictureFrame.SMALLEST_BOX_IN_MOLDINGS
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
    val smallest = moldingWidth * PictureFrame.SMALLEST_BOX_IN_MOLDINGS
    val range = bottom + smallest + gap..maxOf(bottom + smallest + gap, top - smallest)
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
