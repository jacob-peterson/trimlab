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
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.lowerWall
import io.github.jacobpeterson.trimlab.model.pastLeft
import io.github.jacobpeterson.trimlab.model.pastRight
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.scene.SceneElement.Around
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Floor
import io.github.jacobpeterson.trimlab.scene.SceneElement.Light
import io.github.jacobpeterson.trimlab.scene.SceneElement.Line
import io.github.jacobpeterson.trimlab.scene.SceneElement.Polygon
import io.github.jacobpeterson.trimlab.scene.SceneElement.Shadow
import io.github.jacobpeterson.trimlab.scene.handles.Geometry
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.handles.SnapRules
import io.github.jacobpeterson.trimlab.scene.handles.battenSpacingHandles
import io.github.jacobpeterson.trimlab.scene.handles.beadSpacingHandles
import io.github.jacobpeterson.trimlab.scene.handles.boardFaceHandles
import io.github.jacobpeterson.trimlab.scene.handles.builtInHandles
import io.github.jacobpeterson.trimlab.scene.handles.furnishingHandles
import io.github.jacobpeterson.trimlab.scene.handles.guidesFor
import io.github.jacobpeterson.trimlab.scene.handles.mantelShelfHandles
import io.github.jacobpeterson.trimlab.scene.handles.openingHandles
import io.github.jacobpeterson.trimlab.scene.handles.panelTopHandles
import io.github.jacobpeterson.trimlab.scene.handles.pictureFrameHandles
import io.github.jacobpeterson.trimlab.scene.handles.rowSpacingHandles
import io.github.jacobpeterson.trimlab.scene.handles.runEdgeHandles
import io.github.jacobpeterson.trimlab.scene.handles.shelvesHandles
import io.github.jacobpeterson.trimlab.scene.handles.slatGapHandles
import io.github.jacobpeterson.trimlab.scene.handles.snapGrid
import io.github.jacobpeterson.trimlab.scene.handles.wallHandles
import io.github.jacobpeterson.trimlab.scene.handles.widestOfEachLayer

class SceneBuilder {
    fun build(
        design: WallDesign,
        layout: Layout = design.layout(),
    ): Scene =
        build(
            layout,
            design.units.snapGrid,
            design.wallColor,
            design.lowerWall(),
            design.wallSheen,
            design.wallOverPhoto,
            design.wallFinish,
        ).copy(photoLight = design.photoLight)

    fun build(
        layout: Layout,
        grid: Precision = Precision.Sixteenth,
        wallColor: Rgb = WallDesign.DefaultWallColor,
        lowerWall: LowerWall? = null,
        wallSheen: Sheen = Sheen.EGGSHELL,
        wallOverPhoto: Boolean = true,
        wallFinish: WallFinish = WallFinish.PAINT,
    ): Scene {
        val bounds = layout.bounds
        if (bounds.isEmpty) return Scene(bounds, emptyList())

        fun covering(lit: (Rgb) -> Rgb) =
            wallFinish.covering(bounds, wallColor, lit) +
                lowerWall?.let { it.finish.covering(bounds.copy(top = it.top), it.color, lit) }.orEmpty()

        val overPhoto = layout.overPhoto(if (wallOverPhoto) covering { it.underRoomLight() } else emptyList())
        val elements =
            buildList {
                addAll(covering { it })
                add(Light(bounds, WALL_BRIGHTEN * wallSheen.shine.toFloat(), WALL_DARKEN))
                addAll(layout.drawn())
                add(bounds.floor())
                add(
                    Line(
                        Point(bounds.left, bounds.top),
                        Point(bounds.right, bounds.top),
                        wallColor.toward(Black, DARK_PERCENT),
                    ),
                )
            }
        val pieces =
            layout.pieces.filter { it.part != Part.BEAD }.mapNotNull { piece ->
                piece.bounds.intersect(bounds)?.let { ScenePiece(piece.layer.id, it, piece.notches, piece.area) }
            }
        val openings =
            layout.openings.mapNotNull { opening ->
                opening.rect.intersect(bounds)?.let { SceneOpening(opening.id, it) }
            }
        return Scene(bounds, elements, layout.handles(grid), pieces, openings, overPhoto)
    }

    private fun Layout.drawn(): List<SceneElement> {
        val (furnishings, trim) = pieces.partition { it.part in FurnishingParts }
        val drawn =
            trim.withGrain { it.shapes() } + openings.flatMap { it.drawn() } +
                trim.mapNotNull { it.shadow(bounds) } +
                furnishings.standing(bounds) { it.shapes() }
        val cutOff = openings.any { it.pastLeft > Length.Zero || it.pastRight(wall) > Length.Zero }
        return if (cutOff) listOf(Around(emptyList(), bounds, drawn)) else drawn
    }

    private fun Layout.handles(grid: Precision): List<Handle> {
        val railFloor =
            pieces
                .filter { it.layer.spec is Baseboard }
                .maxOfOrNull { it.bounds.top }
                ?: bounds.bottom
        val railCeiling =
            pieces
                .filter { it.layer.spec is Crown }
                .minOfOrNull { it.bounds.bottom }
                ?: bounds.top
        return bounds.wallHandles(grid) +
            pieces.widestOfEachLayer().mapNotNull {
                it.heightHandle(
                    wall,
                    railFloor,
                    railCeiling,
                    grid,
                )
            } +
            runEdgeHandles(railFloor, railCeiling, grid) +
            pictureFrameHandles(grid) +
            panelTopHandles(railFloor, railCeiling, grid) +
            battenSpacingHandles(grid) +
            rowSpacingHandles(grid) +
            slatGapHandles(grid) +
            boardFaceHandles(grid) +
            beadSpacingHandles(grid) +
            mantelShelfHandles(railCeiling, grid) +
            shelvesHandles(grid) +
            builtInHandles(railCeiling, grid) +
            furnishingHandles(grid) +
            openingHandles(grid)
    }

    private fun Piece.heightHandle(
        wall: Wall,
        floor: Length,
        ceiling: Length,
        grid: Precision,
    ): Handle? {
        val spec = layer.spec as? ChairRail ?: return null
        if (spec.railHeight <= Length.Zero) return null
        val below = spec.railHeight / 2
        val lowest = floor + below
        val highest = ceiling - spec.railHeight + below
        if (lowest > highest) return null
        val range = lowest..highest
        return Handle(
            id = HandleId.Of(layer.id, Measurement.RAIL_CENTER_HEIGHT),
            axis = Axis.VERTICAL,
            at = Point(bounds.left + bounds.width / 2, spec.centerHeight),
            value = spec.centerHeight,
            range = range,
            rules =
                SnapRules(
                    grid,
                    (
                        spec.guidesFor(Measurement.RAIL_CENTER_HEIGHT, wall) +
                            Guide.FromGeometry(Geometry.CENTRED, (floor + ceiling) / 2)
                    ).filter { it.at in range },
                ),
        )
    }

    private fun Piece.shapes(): List<SceneElement> =
        when (part) {
            Part.RUN -> {
                bands(Edge.TOP)
            }

            Part.BOX, Part.INNER_BOX -> {
                frame()
            }

            Part.BACKING -> {
                listOf(Fill(bounds, layer.color))
            }

            Part.RAIL, Part.CAP, Part.MANTEL_HEADER, Part.MANTEL_SHELF, Part.SHELF -> {
                bands(Edge.TOP) + bounds.outline(shade)
            }

            Part.BATTEN, Part.SLAT -> {
                bands(Edge.LEFT) + bounds.outline(shade)
            }

            Part.BEADED_BOARD -> {
                beadedBoard()
            }

            Part.BEAD -> {
                listOf(bounds.centreLine(shade))
            }

            Part.BOARD -> {
                notchedBoard()
            }

            Part.CASING_LEG, Part.CASING_SIDE, Part.MANTEL_LEG -> {
                bands(if (mirrored) Edge.RIGHT else Edge.LEFT) +
                    bounds.outline(shade)
            }

            Part.CASING_HEAD, Part.CASING_SILL -> {
                mitered(headOrSillEdge)
            }

            Part.CABINET_BACK, Part.CABINET_SIDE, Part.CABINET_SHELF, Part.CABINET_STILE, Part.CABINET_RAIL,
            Part.COUNTERTOP, Part.DOOR_PANEL, Part.DOOR_STILE, Part.DOOR_RAIL, Part.DOOR_PULL,
            Part.SHELF_CONTENTS,
            -> {
                cabinetry(layer.color)
            }

            Part.TELEVISION, Part.SPEAKER, Part.SOUNDBAR, Part.ART, Part.SCONCE, Part.VASE -> {
                furnishing(layer.color)
            }
        }

    private fun Piece.bands(
        from: Edge,
        rect: Rect = bounds,
    ): List<Fill> {
        val bands = layer.spec.section.bands(rect, from, layer.color, layer.sheen)
        return if (bands.size > 1) listOf(Fill(rect, layer.color)) + bands else bands
    }

    private val Piece.headOrSillEdge: Edge get() = if (part == Part.CASING_HEAD) Edge.TOP else Edge.BOTTOM

    private fun Piece.mitered(outside: Edge): List<SceneElement> =
        bands(outside).map { Polygon(miteredCorners(outside, it.rect), it.color) } +
            miteredCorners(outside, bounds).outline(shade)

    private fun Piece.shadow(wall: Rect): Shadow? =
        when (part) {
            Part.RUN, Part.RAIL, Part.CAP, Part.MANTEL_SHELF -> {
                shadowBelow(RunShadow, wall)
            }

            Part.SHELF -> {
                shadowBelow(ShelfShadow, wall)
            }

            Part.BOX, Part.INNER_BOX -> {
                bounds
                    .opening((layer.spec as? PictureFrame)?.moldingWidth ?: Length.Zero)
                    ?.let { it.copy(bottom = maxOf(it.bottom, it.top - BoxShadow)) }
                    ?.let { Shadow(it, BOX_SHADOW_OPACITY) }
            }

            else -> {
                null
            }
        }

    private fun Piece.shadowBelow(
        reach: Length,
        wall: Rect,
    ): Shadow? =
        bounds
            .copy(top = bounds.bottom, bottom = maxOf(wall.bottom, bounds.bottom - reach))
            .takeUnless { it.isEmpty }
            ?.let { Shadow(it, RUN_SHADOW_OPACITY) }

    private fun Piece.notchedBoard(): List<SceneElement> {
        val kept = bounds.without(notches)
        val faces =
            bands(Edge.TOP).flatMap { band ->
                kept.mapNotNull { band.rect.intersect(it)?.let { band.copy(rect = it) } }
            }
        return faces + uncutEdges().filter { it.start.y == it.end.y }
    }

    private fun Piece.beadedBoard(): List<SceneElement> =
        bounds.without(notches).map { Fill(it, layer.color) } + uncutEdges()

    private fun Piece.uncutEdges(): List<Line> =
        bounds.without(notches).flatMap { it.outline(shade) }.filter { it.liesOnEdgeOf(bounds) }

    private val Piece.shade: Rgb get() = layer.color.toward(Black, DARK_PERCENT)

    private fun Piece.frame(): List<SceneElement> {
        val molding = (layer.spec as? PictureFrame)?.moldingWidth ?: Length.Zero
        val color = layer.color
        val opening = bounds.opening(molding) ?: return listOf(Fill(bounds, color)) + bounds.outline(shade)
        val strips =
            listOf(
                bounds.copy(bottom = opening.top) to Edge.TOP,
                bounds.copy(top = opening.bottom) to Edge.BOTTOM,
                Rect(bounds.left, opening.bottom, opening.left, opening.top) to Edge.LEFT,
                Rect(opening.right, opening.bottom, bounds.right, opening.top) to Edge.RIGHT,
            )
        return strips.flatMap { (strip, from) -> bands(from, strip) } + bounds.outline(shade) + opening.outline(shade)
    }

    companion object {
        internal const val DARK_PERCENT = 30
        internal const val WALL_BRIGHTEN = 0.12f
        internal const val WALL_DARKEN = 0.10f
        internal const val RUN_SHADOW_OPACITY = 0.28f
        internal const val BOX_SHADOW_OPACITY = 0.2f
        internal val RunShadow = Length.inches(0, 3, 4)
        private val ShelfShadow = Length.inches(5)
        internal val BoxShadow = Length.inches(0, 1, 2)
        internal const val FLOOR_BACK_SHADE = 15
        internal const val FLOOR_SEAM_SHADE = 22
        internal val FloorBoard = Length.inches(5)
        internal val FloorColor = Rgb(0xC9BBA8)
    }
}

private fun Rect.floor(): Floor =
    Floor(
        left = left,
        right = right,
        level = bottom,
        seams =
            generateSequence(left + SceneBuilder.FloorBoard) {
                it + SceneBuilder.FloorBoard
            }.takeWhile { it < right }.toList(),
        back = SceneBuilder.FloorColor.toward(Black, SceneBuilder.FLOOR_BACK_SHADE),
        front = SceneBuilder.FloorColor,
        seam = SceneBuilder.FloorColor.toward(Black, SceneBuilder.FLOOR_SEAM_SHADE),
    )

internal fun Rect.opening(molding: Length): Rect? =
    Rect(left + molding, bottom + molding, right - molding, top - molding).takeUnless {
        molding <= Length.Zero ||
            it.isEmpty
    }

internal fun Piece.miteredCorners(
    outside: Edge,
    band: Rect,
): List<Point> {
    val (outer, inner) = if (outside == Edge.TOP) band.top to band.bottom else band.bottom to band.top

    fun corner(
        fromLeft: Boolean,
        y: Length,
    ): Point {
        val inset = if (outside == Edge.TOP) uncut.top - y else y - uncut.bottom
        val x = if (fromLeft) uncut.left + inset else uncut.right - inset
        return Point(x.coerceIn(bounds.left, bounds.right), y)
    }
    return listOf(corner(true, outer), corner(true, inner), corner(false, inner), corner(false, outer))
}

private fun Rect.outline(color: Rgb): List<Line> =
    listOf(Point(left, bottom), Point(right, bottom), Point(right, top), Point(left, top)).outline(color)

private fun List<Point>.outline(color: Rgb): List<Line> =
    zip(drop(1) + first()) { start, end -> Line(start, end, color) }

private fun Line.liesOnEdgeOf(rect: Rect): Boolean =
    if (start.x ==
        end.x
    ) {
        start.x == rect.left || start.x == rect.right
    } else {
        start.y == rect.bottom || start.y == rect.top
    }

private fun Rect.centreLine(color: Rgb): Line {
    val x = left + width / 2
    return Line(Point(x, bottom), Point(x, top), color)
}
