package io.github.jacobpeterson.trimlab.cutlist

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.layout.Piece
import io.github.jacobpeterson.trimlab.layout.layout
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.Shiplap

enum class EndCut(
    val degrees: Int,
) {
    SQUARE(0),
    MITER(45),
    MITER_AND_SQUARE(45),
}

data class Notch(
    val at: Length,
    val width: Length,
    val depth: Length,
)

data class Material(
    val layer: LayerId,
    val part: Part,
    val face: Length,
)

data class Cut(
    val material: Material,
    val length: Length,
    val quantity: Int,
    val ends: EndCut,
    val notches: List<Notch> = emptyList(),
)

data class CutList(
    val cuts: List<Cut>,
) {
    val byLayer: Map<LayerId, List<Cut>> get() = cuts.groupBy { it.material.layer }
}

fun WallDesign.cutList(): CutList = layout().cutList(units.cutPrecision)

fun Layout.cutList(precision: Precision): CutList =
    CutList(
        pieces
            .flatMap { it.cuts() }
            .map { cut ->
                cut.copy(
                    length = cut.length.roundTo(precision),
                    notches =
                        cut.notches.map {
                            Notch(it.at.roundTo(precision), it.width.roundTo(precision), it.depth.roundTo(precision))
                        },
                )
            }.groupBy { it.copy(quantity = 0) }
            .map { (cut, same) -> cut.copy(quantity = same.sumOf { it.quantity }) },
    )

private fun Piece.cuts(): List<Cut> =
    when (part) {
        Part.RUN, Part.RAIL, Part.CAP, Part.MANTEL_HEADER, Part.MANTEL_SHELF, Part.SHELF -> {
            listOf(Cut(Material(layer.id, part, boardFace), bounds.width, 1, EndCut.SQUARE))
        }

        Part.BOARD -> {
            val face = (layer.spec as? Shiplap)?.boardFace ?: bounds.height
            val cuts = notches.map { Notch(it.left - bounds.left, it.width, it.height) }
            listOf(Cut(Material(layer.id, part, face), bounds.width, 1, EndCut.SQUARE, cuts))
        }

        Part.BATTEN, Part.SLAT, Part.MANTEL_LEG -> {
            listOf(Cut(Material(layer.id, part, bounds.width), bounds.height, 1, EndCut.SQUARE))
        }

        Part.BOX -> {
            val molding = Material(layer.id, part, (layer.spec as? PictureFrame)?.moldingWidth ?: Length.Zero)
            listOf(Cut(molding, bounds.width, 2, EndCut.MITER), Cut(molding, bounds.height, 2, EndCut.MITER))
        }

        Part.BEADED_BOARD -> {
            val face = (layer.spec as? BeadBoard)?.boardWidth ?: bounds.width
            val cuts = notches.map { Notch(it.bottom - bounds.bottom, it.height, it.width) }
            listOf(Cut(Material(layer.id, part, face), bounds.height, 1, EndCut.SQUARE, cuts))
        }

        Part.CASING_LEG -> {
            listOf(Cut(casing, bounds.height, 1, EndCut.MITER_AND_SQUARE))
        }

        Part.CASING_SIDE -> {
            listOf(Cut(casing, bounds.height, 1, EndCut.MITER))
        }

        Part.CASING_HEAD, Part.CASING_SILL -> {
            listOf(Cut(casing, bounds.width, 1, EndCut.MITER))
        }

        Part.BACKING, Part.BEAD -> {
            emptyList()
        }
    }

private val Piece.boardFace: Length
    get() {
        val spec = layer.spec
        return when {
            spec is Shelves -> spec.depth
            spec is Mantel && part == Part.MANTEL_SHELF -> spec.shelfDepth
            else -> bounds.height
        }
    }

private val Piece.casing: Material
    get() = Material(layer.id, Part.CASING_SIDE, (layer.spec as? Casing)?.width ?: minOf(bounds.width, bounds.height))

private val UnitSystem.cutPrecision: Precision
    get() =
        when (this) {
            UnitSystem.IMPERIAL -> Precision.Sixteenth
            UnitSystem.METRIC -> Precision.Millimetre
        }
