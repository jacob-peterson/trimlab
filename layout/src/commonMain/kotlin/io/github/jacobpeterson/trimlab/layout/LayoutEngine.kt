package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.fitted
import io.github.jacobpeterson.trimlab.model.spanOf
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.GridPanel
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.RunSpec
import io.github.jacobpeterson.trimlab.model.trim.Shelves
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
            val stops = openings.filter { it.kind in spec.stopsAt }.flatMap { outlinesOf(it) } + builtInsStopping(spec)
            band.between(stops).map { Piece(layer, it) }
        }
    val standing = casingPieces() + mantelPieces() + shelfPieces() + builtInPieces() + furnishingPieces()
    return Layout(wall, panels + runs + standing, openings)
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
                        .intersect(wall.bounds.reaching(opening, rect))
                        ?.let { Piece(layer, it, part, mirrored = rect.left == opening.right, uncut = rect) }
                }
            }
    }

private fun Rect.reaching(
    opening: Opening,
    trim: Rect,
): Rect =
    copy(
        left = if (opening.left < left) minOf(left, trim.left) else left,
        right = if (opening.right > right) maxOf(right, trim.right) else right,
    )

private fun WallDesign.mantels(): List<Pair<TrimLayer, Mantel>> =
    layers.mapNotNull { layer -> (layer.spec as? Mantel)?.let { layer to it } }

private fun WallDesign.mantelPieces(): List<Piece> =
    mantels().flatMap { (layer, mantel) ->
        openings
            .filter { it.kind == OpeningKind.FIREPLACE }
            .flatMap { opening ->
                mantel.around(opening).mapNotNull { (rect, part) ->
                    rect
                        .intersect(wall.bounds.reaching(opening, rect))
                        ?.let { Piece(layer, it, part, mirrored = rect.left == opening.right, uncut = rect) }
                }
            }
    }

private fun WallDesign.shelfPieces(): List<Piece> =
    layers.flatMap { layer ->
        (layer.spec as? Shelves)
            ?.boards()
            .orEmpty()
            .mapNotNull { board -> board.intersect(wall.bounds)?.let { Piece(layer, it, Part.SHELF, uncut = board) } }
    }

private fun WallDesign.builtIns(): List<Pair<TrimLayer, BuiltIn>> =
    layers.mapNotNull { layer -> (layer.spec as? BuiltIn)?.let { layer to fitted(it) } }

private fun WallDesign.builtInsStopping(run: RunSpec): List<Rect> =
    if (run is Crown) emptyList() else builtIns().map { (_, builtIn) -> builtIn.outline }

private fun WallDesign.builtInPieces(): List<Piece> =
    builtIns().flatMap { (layer, builtIn) ->
        val area = builtIn.outline.intersect(wall.bounds)
        builtIn.parts().mapNotNull { (rect, part) ->
            rect.intersect(wall.bounds)?.let { Piece(layer, it, part, uncut = rect, area = area) }
        }
    }

private fun WallDesign.furnishingPieces(): List<Piece> =
    layers.flatMap { layer ->
        (layer.spec as? FurnishingSpec)?.parts().orEmpty().mapNotNull { (rect, part) ->
            rect.intersect(wall.bounds)?.let { Piece(layer, it, part, uncut = rect) }
        }
    }

private fun WallDesign.outlinesOf(opening: Opening): List<Rect> =
    if (opening.kind == OpeningKind.FIREPLACE) {
        mantels().firstOrNull()?.let { (_, mantel) -> mantel.outlines(opening) } ?: listOf(opening.bounds)
    } else {
        listOf(outlineOf(opening))
    }

private fun WallDesign.outlineOf(opening: Opening): Rect {
    val casing = casings().maxByOrNull { (_, casing) -> casing.width }?.second
    return if (casing != null && opening.kind in Casing.Cased) casing.outline(opening) else opening.bounds
}

private val RunSpec.stopsAt: Set<OpeningKind>
    get() =
        when (this) {
            is Baseboard -> setOf(OpeningKind.DOOR, OpeningKind.DOORWAY, OpeningKind.FIREPLACE)
            is ChairRail -> PanelStops
            is Crown -> emptySet()
        }

private val PanelStops = Casing.Cased + OpeningKind.FIREPLACE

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
    val outlines =
        openings.filter { it.kind in PanelStops }.map { outlinesOf(it) } +
            builtIns().map { (_, builtIn) -> listOf(builtIn.outline) }
    val stops = outlines.flatten()
    return when (spec) {
        is PictureFrame -> {
            val clear = outlines.map { it.reduce(Rect::joinedWith) }
            (
                spec.boxesIn(region, region.between(clear)).map { Piece(layer, it, Part.BOX) } +
                    spec.boxesOverAndUnder(region, clear).map { Piece(layer, it, Part.BOX, cutShort = true) }
            ).flatMap { box -> listOf(box) + spec.innerBoxOf(box) }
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
            spec.slatsByArea(region, stops).flatMap { (area, slats) ->
                slats.map { Piece(layer, it, Part.SLAT, area = area) }
            }
        }

        is GridPanel -> {
            spec.partsIn(region, stops).map { (rect, part) -> Piece(layer, rect, part) }
        }

        is BeadBoard -> {
            spec.piecesIn(layer, region, stops)
        }
    }
}
