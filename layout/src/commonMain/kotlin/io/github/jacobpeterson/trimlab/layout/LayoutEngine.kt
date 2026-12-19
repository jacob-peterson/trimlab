package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.trimlab.model.WallDesign

fun WallDesign.layout(): Layout {
    val wallBounds = wall.bounds
    val pieces = layers.mapNotNull { layer ->
        Rect(wallBounds.left, layer.spec.bottom, wallBounds.right, layer.spec.top)
            .intersect(wallBounds)
            ?.let { Piece(layer, it) }
    }
    return Layout(wall, pieces)
}
