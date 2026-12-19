package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.RunSpec

fun WallDesign.layout(): Layout {
    val wallBounds = wall.bounds
    val pieces = layers.mapNotNull { layer ->
        val spec = layer.spec as? RunSpec ?: return@mapNotNull null
        Rect(wallBounds.left, spec.bottomOn(wall), wallBounds.right, spec.topOn(wall))
            .intersect(wallBounds)
            ?.let { Piece(layer, it) }
    }
    return Layout(wall, pieces)
}
