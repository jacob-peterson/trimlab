package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.layout.Piece
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.layout.layout
import io.github.jacobpeterson.trimlab.model.LowerWall
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.lowerWall
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.scene.SceneElement.Bevel
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Label
import io.github.jacobpeterson.trimlab.scene.SceneElement.Line

class SceneBuilder {
    fun build(design: WallDesign): Scene = build(design.layout(), design.units.snapGrid, design.wallColor, design.lowerWall())

    fun build(
        layout: Layout,
        grid: Precision = Precision.Sixteenth,
        wallColor: Rgb = WallDesign.DefaultWallColor,
        lowerWall: LowerWall? = null,
    ): Scene {
        val bounds = layout.bounds
        if (bounds.isEmpty) return Scene(bounds, emptyList())

        val elements = buildList {
            add(Fill(bounds, wallColor))
            lowerWall?.let { add(Fill(bounds.copy(top = it.top), it.color)) }
            layout.pieces.forEach { addAll(it.shapes()) }
            add(Label(Point(bounds.left, bounds.bottom), Axis.HORIZONTAL, bounds.width, Dimension.WallWidth))
            add(Label(Point(bounds.right, bounds.bottom), Axis.VERTICAL, bounds.height, Dimension.WallHeight))
            addAll(layout.pieces.mapNotNull { it.label() })
        }
        val railFloor = layout.pieces
            .filter { it.layer.spec is Baseboard }
            .maxOfOrNull { it.bounds.top }
            ?: bounds.bottom
        val railCeiling = layout.pieces
            .filter { it.layer.spec is Crown }
            .minOfOrNull { it.bounds.bottom }
            ?: bounds.top
        val handles = bounds.wallHandles(grid) + layout.pieces.mapNotNull { it.heightHandle(layout.wall, railFloor, railCeiling, grid) } +
            layout.pictureFrameHandles(grid) +
            layout.battenSpacingHandles(grid) +
            layout.boardFaceHandles(grid) +
            layout.beadSpacingHandles(grid)
        val pieces = layout.pieces.filter { it.part != Part.BEAD }.map { ScenePiece(it.layer.id, it.bounds) }
        return Scene(bounds, elements, handles, pieces)
    }

    private fun Piece.heightHandle(wall: Wall, floor: Length, ceiling: Length, grid: Precision): Handle? {
        val spec = layer.spec as? ChairRail ?: return null
        if (spec.railHeight <= Length.Zero) return null
        val below = spec.railHeight / 2
        val lowest = floor + below
        val highest = ceiling - spec.railHeight + below
        if (lowest > highest) return null
        val range = lowest..highest
        return Handle(
            id = HandleId.ChairRailHeight(layer.id),
            axis = Axis.VERTICAL,
            at = Point(bounds.left + bounds.width / 2, spec.centerHeight),
            value = spec.centerHeight,
            range = range,
            rules = SnapRules(
                grid,
                (spec.guidesFor(Measurement.RAIL_CENTER_HEIGHT, wall) + Guide.FromGeometry(Geometry.CENTRED, (floor + ceiling) / 2))
                    .filter { it.at in range },
            ),
        )
    }

    private fun TrimSpec.guidesFor(measurement: Measurement, wall: Wall): List<Guide> =
        standards.filter { it.measurement == measurement }.map { Guide.FromStandard(it, it.valueOn(wall)) }

    private fun Piece.shapes(): List<SceneElement> = when (part) {
        Part.RUN -> listOf(shape())
        Part.BOX -> frame((layer.spec as? PictureFrame)?.moldingWidth ?: Length.Zero)
        Part.BACKING -> listOf(Fill(bounds, layer.color))
        Part.BATTEN, Part.RAIL, Part.CAP -> listOf(shape()) + bounds.outline(shade)
        Part.BEADED_BOARD -> listOf(Fill(bounds, layer.color)) + bounds.outline(shade)
        Part.BEAD -> listOf(bounds.centreLine(shade))
        Part.BOARD -> bounds.outline(shade).let { (bottom, _, top) -> listOf(shape(), bottom, top) }
    }

    private val Piece.shade: Rgb get() = layer.color.toward(Black, DARK_PERCENT)

    private fun Piece.frame(molding: Length): List<SceneElement> {
        val color = layer.color
        val opening = Rect(bounds.left + molding, bounds.bottom + molding, bounds.right - molding, bounds.top - molding)
        if (molding <= Length.Zero || opening.isEmpty) return listOf(Fill(bounds, color)) + bounds.outline(shade)
        val strips = listOf(
            bounds.copy(bottom = opening.top),
            bounds.copy(top = opening.bottom),
            Rect(bounds.left, opening.bottom, opening.left, opening.top),
            Rect(opening.right, opening.bottom, bounds.right, opening.top),
        )
        return strips.map { Fill(it, color) } + bounds.outline(shade) + opening.outline(shade)
    }

    private fun Piece.shape(): SceneElement {
        val color = layer.color
        val edge = layer.spec.profile.edgeDivisor?.let { bounds.height / it }
        return if (edge == null || edge <= Length.Zero) {
            Fill(bounds, color)
        } else {
            Bevel(
                bounds,
                edge,
                light = color.toward(White, LIGHT_PERCENT),
                mid = color,
                dark = color.toward(Black, DARK_PERCENT),
            )
        }
    }

    private fun Piece.label(): Label? {
        val (height, measurement) = when (val spec = layer.spec) {
            is Baseboard -> bounds.top to Measurement.BASEBOARD_HEIGHT
            is ChairRail -> spec.centerHeight.coerceIn(bounds.bottom, bounds.top) to Measurement.RAIL_CENTER_HEIGHT
            is Crown -> return Label(Point(bounds.left, bounds.bottom), Axis.VERTICAL, bounds.height, Dimension.Of(layer.id, Measurement.CROWN_DROP))
            is PanelSpec -> return null
        }
        return Label(Point(bounds.left, Length.Zero), Axis.VERTICAL, height, Dimension.Of(layer.id, measurement))
    }

    companion object {
        internal const val LIGHT_PERCENT = 40
        internal const val DARK_PERCENT = 30
    }
}

private fun Rect.outline(color: Rgb): List<Line> {
    val corners = listOf(Point(left, bottom), Point(right, bottom), Point(right, top), Point(left, top))
    return corners.zip(corners.drop(1) + corners.first()) { start, end -> Line(start, end, color) }
}

private fun Rect.centreLine(color: Rgb): Line {
    val x = left + width / 2
    return Line(Point(x, bottom), Point(x, top), color)
}

private val Profile.edgeDivisor: Int?
    get() = when (this) {
        Profile.FLAT -> null
        Profile.BEVELED -> 4
        Profile.ROUNDED -> 3
        Profile.COLONIAL -> 6
    }
