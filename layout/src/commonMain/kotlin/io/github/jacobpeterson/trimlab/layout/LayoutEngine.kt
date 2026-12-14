package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail

/**
 * Places every layer of this design on its wall. Like [validate][io.github.jacobpeterson.trimlab.model.validate],
 * it never throws: trim that reaches past the wall is cut back to it, and trim with no area left is dropped,
 * so a design with problems still draws.
 */
fun WallDesign.layout(): Layout {
    val wallBounds = wall.bounds
    val pieces = layers.mapNotNull { layer ->
        layer.placeOn(wallBounds).intersect(wallBounds)?.let { Piece(layer, it) }
    }
    return Layout(wall, pieces)
}

private fun TrimLayer.placeOn(wall: Rect): Rect = when (val spec = spec) {
    is Baseboard -> horizontalRun(wall, bottom = Length.Zero, top = spec.height)
    is ChairRail -> horizontalRun(wall, bottom = spec.bottom, top = spec.top)
}

private fun horizontalRun(wall: Rect, bottom: Length, top: Length): Rect = Rect(wall.left, bottom, wall.right, top)
