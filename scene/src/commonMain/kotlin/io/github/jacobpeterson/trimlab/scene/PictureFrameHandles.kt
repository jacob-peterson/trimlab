package io.github.jacobpeterson.trimlab.scene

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
    val firstEdge = boxes.first().right
    return listOf(
        Handle(
            id = HandleId.BoxCount(layer),
            axis = Axis.HORIZONTAL,
            at = Point(firstEdge, middle),
            value = firstEdge,
            range = wall.left..wall.right,
            rules = SnapRules(grid),
        ),
    )
}
