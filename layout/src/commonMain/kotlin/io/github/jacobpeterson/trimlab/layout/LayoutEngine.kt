package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.spanOf
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.GridPanel
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.RunSpec
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.Slats

fun WallDesign.layout(): Layout {
    val wallBounds = wall.bounds
    val panels = layers.flatMap { layer -> (layer.spec as? PanelSpec)?.let { panelPieces(layer, it) }.orEmpty() }
    val runs =
        layers.flatMap { layer ->
            val spec = layer.spec as? RunSpec ?: return@flatMap emptyList()
            val band =
                Rect(wallBounds.left, spec.bottomOn(wall), wallBounds.right, spec.topOn(wall)).intersect(wallBounds)
                    ?: return@flatMap emptyList()
            val stops = openings.filter { it.kind in spec.stopsAt }.map { outlineOf(it) }
            band.between(stops).map { Piece(layer, it) }
        }
    return Layout(wall, panels + runs + casingPieces(), openings)
}

private fun WallDesign.casings(): List<Pair<TrimLayer, Casing>> =
    layers.mapNotNull { layer -> (layer.spec as? Casing)?.takeIf { it.width > Length.Zero }?.let { layer to it } }

private fun WallDesign.casingPieces(): List<Piece> =
    casings().flatMap { (layer, casing) ->
        openings
            .filter { it.kind in Casing.Cased }
            .flatMap { opening ->
                casing.around(opening).mapNotNull { (rect, part) ->
                    rect
                        .intersect(wall.bounds)
                        ?.let { Piece(layer, it, part, mirrored = rect.left == opening.right, uncut = rect) }
                }
            }
    }

private fun WallDesign.outlineOf(opening: Opening): Rect {
    val casing = casings().maxByOrNull { (_, casing) -> casing.width }?.second
    return if (casing != null && opening.kind in Casing.Cased) casing.outline(opening) else opening.bounds
}

private val RunSpec.stopsAt: Set<OpeningKind>
    get() =
        when (this) {
            is Baseboard -> setOf(OpeningKind.DOOR, OpeningKind.DOORWAY)
            is ChairRail -> setOf(OpeningKind.DOOR, OpeningKind.DOORWAY, OpeningKind.WINDOW)
            is Crown -> emptySet()
        }

private val Opening.bounds: Rect get() = Rect(left, bottom, right, top)

private fun WallDesign.regionOf(spec: PanelSpec): Rect? {
    if (wall.bounds.isEmpty) return null
    val span = spanOf(spec) ?: return null
    return Rect(wall.bounds.left, span.start, wall.bounds.right, span.endInclusive)
}

private fun WallDesign.panelPieces(
    layer: TrimLayer,
    spec: PanelSpec,
): List<Piece> {
    val region = regionOf(spec) ?: return emptyList()
    val stops = openings.filter { it.kind in Casing.Cased }.map { outlineOf(it) }
    return when (spec) {
        is PictureFrame -> {
            spec.boxesIn(region, region.between(stops)).map { Piece(layer, it, Part.BOX) } +
                spec.boxesOverAndUnder(region, stops).map { Piece(layer, it, Part.BOX, cutShort = true) }
        }

        is BoardAndBatten -> {
            spec.partsIn(region, stops).map { (rect, part) -> Piece(layer, rect, part) }
        }

        is Shiplap -> {
            spec
                .rowsIn(region)
                .flatMap { it.notchedAround(stops) }
                .map { (board, notches) -> Piece(layer, board, Part.BOARD, notches) }
        }

        is Slats -> {
            spec.slatsIn(region, stops).map { Piece(layer, it, Part.SLAT) }
        }

        is GridPanel -> {
            spec.partsIn(region, stops).map { (rect, part) -> Piece(layer, rect, part) }
        }

        is BeadBoard -> {
            spec.piecesIn(layer, region, stops)
        }
    }
}
