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
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Shiplap

enum class EndCut(
    val degrees: Int,
) {
    SQUARE(0),
    MITER(45),
}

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
            .map { it.copy(length = it.length.roundTo(precision)) }
            .groupBy { it.copy(quantity = 0) }
            .map { (cut, same) -> cut.copy(quantity = same.sumOf { it.quantity }) },
    )

private fun Piece.cuts(): List<Cut> =
    when (part) {
        Part.RUN, Part.RAIL, Part.CAP -> {
            listOf(Cut(Material(layer.id, part, bounds.height), bounds.width, 1, EndCut.SQUARE))
        }

        Part.BOARD -> {
            val face = (layer.spec as? Shiplap)?.boardFace ?: bounds.height
            listOf(Cut(Material(layer.id, part, face), bounds.width, 1, EndCut.SQUARE))
        }

        Part.BATTEN -> {
            listOf(Cut(Material(layer.id, part, bounds.width), bounds.height, 1, EndCut.SQUARE))
        }

        Part.BOX -> {
            val molding = Material(layer.id, part, (layer.spec as? PictureFrame)?.moldingWidth ?: Length.Zero)
            listOf(Cut(molding, bounds.width, 2, EndCut.MITER), Cut(molding, bounds.height, 2, EndCut.MITER))
        }

        Part.BEADED_BOARD -> {
            val face = (layer.spec as? BeadBoard)?.boardWidth ?: bounds.width
            listOf(Cut(Material(layer.id, part, face), bounds.height, 1, EndCut.SQUARE))
        }

        Part.BACKING, Part.BEAD, Part.CASING_LEG, Part.CASING_SIDE, Part.CASING_HEAD, Part.CASING_SILL -> {
            emptyList()
        }
    }

private val UnitSystem.cutPrecision: Precision
    get() =
        when (this) {
            UnitSystem.IMPERIAL -> Precision.Sixteenth
            UnitSystem.METRIC -> Precision.Millimetre
        }
