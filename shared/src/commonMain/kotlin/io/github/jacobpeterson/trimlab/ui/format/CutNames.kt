package io.github.jacobpeterson.trimlab.ui.format

import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.cutlist.EndCut
import io.github.jacobpeterson.trimlab.cutlist.Material
import io.github.jacobpeterson.trimlab.cutlist.Notch
import io.github.jacobpeterson.trimlab.cutlist.Surface
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.Shelves

internal fun Notch.displayName(format: MeasurementFormat): String =
    "notch ${width.format(format)} × ${depth.format(format)} at ${at.format(format)}"

internal val EndCut.displayName: String
    get() =
        when (this) {
            EndCut.SQUARE -> "Square"
            EndCut.MITER -> "$degrees° miters"
            EndCut.MITER_AND_SQUARE -> "$degrees° miter, square"
        }

internal fun WallDesign.nameOf(
    material: Material,
    format: MeasurementFormat,
): String {
    val piece =
        when (material.part) {
            Part.RUN -> {
                nameOfRun(material.layer)
            }

            Part.BOX, Part.INNER_BOX -> {
                "molding"
            }

            Part.BEADED_BOARD -> {
                "bead board"
            }

            Part.CASING_LEG, Part.CASING_SIDE, Part.CASING_HEAD, Part.CASING_SILL -> {
                "casing"
            }

            Part.SHELF -> {
                nameOfShelf(material.layer, format)
            }

            Part.BATTEN, Part.SLAT, Part.RAIL, Part.BOARD, Part.BEAD, Part.CAP, Part.BACKING,
            Part.CABINET_BACK, Part.CABINET_SIDE, Part.CABINET_SHELF, Part.CABINET_STILE, Part.CABINET_RAIL,
            Part.COUNTERTOP, Part.DOOR_PANEL, Part.DOOR_STILE, Part.DOOR_RAIL, Part.DOOR_PULL,
            Part.SHELF_CONTENTS, Part.TELEVISION, Part.SPEAKER, Part.SOUNDBAR, Part.ART, Part.SCONCE, Part.VASE,
            -> {
                material.part.name
                    .lowercase()
                    .replace('_', ' ')
            }

            Part.MANTEL_LEG, Part.MANTEL_HEADER, Part.MANTEL_SHELF -> {
                nameOfMantelPiece(material, format)
            }
        }
    return "${material.face.format(format)} $piece"
}

private fun WallDesign.nameOfRun(layer: LayerId): String =
    layer(layer)
        ?.spec
        ?.kind
        ?.displayName
        ?.lowercase() ?: "trim"

private fun WallDesign.nameOfShelf(
    layer: LayerId,
    format: MeasurementFormat,
): String =
    (layer(layer)?.spec as? Shelves)?.let { "× ${it.thickness.format(format)} floating shelf" } ?: "floating shelf"

private fun WallDesign.nameOfMantelPiece(
    material: Material,
    format: MeasurementFormat,
): String {
    val mantel = layer(material.layer)?.spec as? Mantel
    return when (material.part) {
        Part.MANTEL_LEG -> "mantel leg"
        Part.MANTEL_HEADER -> "mantel header"
        else -> mantel?.let { "× ${it.shelfThickness.format(format)} mantel shelf" } ?: "mantel shelf"
    }
}

internal fun WallDesign.nameOf(surface: Surface): String =
    when (surface) {
        Surface.Wall -> "Wall"
        Surface.LowerWall -> "Lower wall"
        is Surface.Layer -> nameOf(surface.id)
        is Surface.Opening -> nameOf(surface.id)
    }
