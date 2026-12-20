package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.spanOf
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.RunSpec
import io.github.jacobpeterson.trimlab.model.trim.Shiplap

fun WallDesign.layout(): Layout {
    val wallBounds = wall.bounds
    val panels = layers.flatMap { layer -> (layer.spec as? PanelSpec)?.let { panelPieces(layer, it) }.orEmpty() }
    val runs =
        layers.flatMap { layer ->
            val spec = layer.spec as? RunSpec ?: return@flatMap emptyList()
            val band =
                Rect(wallBounds.left, spec.bottomOn(wall), wallBounds.right, spec.topOn(wall)).intersect(wallBounds)
                    ?: return@flatMap emptyList()
            val stops = openings.filter { it.kind in spec.stopsAt }.map { it.bounds }
            band.between(stops).map { Piece(layer, it) }
        }
    return Layout(wall, panels + runs)
}

private val RunSpec.stopsAt: Set<OpeningKind>
    get() =
        when (this) {
            is Baseboard -> setOf(OpeningKind.DOOR)
            is ChairRail -> setOf(OpeningKind.DOOR, OpeningKind.WINDOW)
            is Crown -> emptySet()
        }

private val Opening.bounds: Rect get() = Rect(left, bottom, right, top)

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
