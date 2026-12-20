package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.spanOf
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.RunSpec
import io.github.jacobpeterson.trimlab.model.trim.Shiplap

fun WallDesign.layout(): Layout {
    val wallBounds = wall.bounds
    val panels = layers.flatMap { layer -> (layer.spec as? PanelSpec)?.let { panelPieces(layer, it) }.orEmpty() }
    val runs =
        layers.mapNotNull { layer ->
            val spec = layer.spec as? RunSpec ?: return@mapNotNull null
            Rect(wallBounds.left, spec.bottomOn(wall), wallBounds.right, spec.topOn(wall))
                .intersect(wallBounds)
                ?.let { Piece(layer, it) }
        }
    return Layout(wall, panels + runs)
}

private fun WallDesign.regionOf(spec: PanelSpec): Rect? {
    if (wall.bounds.isEmpty) return null
    val span = spanOf(spec.region) ?: return null
    return Rect(wall.bounds.left, span.start, wall.bounds.right, span.endInclusive)
}

private fun WallDesign.panelPieces(
    layer: TrimLayer,
    spec: PanelSpec,
): List<Piece> {
    val region = regionOf(spec) ?: return emptyList()
    return when (spec) {
        is PictureFrame -> spec.boxesIn(region).map { Piece(layer, it, Part.BOX) }
        is BoardAndBatten -> spec.partsIn(region).map { (rect, part) -> Piece(layer, rect, part) }
        is Shiplap -> spec.rowsIn(region).map { Piece(layer, it, Part.BOARD) }
        is BeadBoard -> spec.partsIn(region).map { (rect, part) -> Piece(layer, rect, part) }
    }
}
