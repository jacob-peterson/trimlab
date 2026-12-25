package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Line
import io.github.jacobpeterson.trimlab.scene.SceneElement.Polygon
import io.github.jacobpeterson.trimlab.scene.SceneElement.Shadow

internal fun Opening.drawn(lit: (Rgb) -> Rgb = { it }): List<SceneElement> {
    val rect = Rect(left, bottom, right, top)
    if (rect.isEmpty) return emptyList()
    return when (kind) {
        OpeningKind.DOOR -> rect.door(color)
        OpeningKind.DOORWAY -> rect.doorway(color)
        OpeningKind.WINDOW -> rect.window(color)
        OpeningKind.FIREPLACE -> border(rect, lit) + rect.fireplace(tileBorder)
        OpeningKind.OUTLET -> rect.outlet(color)
    }
}

private fun Rect.door(color: Rgb): List<SceneElement> {
    val stile = minOf(width / DOOR_STILE_SHARE, DoorStile)
    val inner = Rect(left + stile, bottom + stile, right - stile, top - stile)
    val middle = inner.bottom + inner.height * 2 / LOCK_RAIL_DIVISIONS
    val panels =
        listOf(inner.copy(top = middle - stile / 2), inner.copy(bottom = middle + stile / 2))
            .filterNot { it.isEmpty }
            .flatMap { it.edges(color.toward(Black, PANEL_SHADE)) }
    val knobLeft = right - stile / 2 - KnobSize / 2
    val knob =
        Rect(knobLeft, KnobHeight - KnobSize / 2, knobLeft + KnobSize, KnobHeight + KnobSize / 2).takeIf {
            it.top < top &&
                it.left > left
        }
    return listOf(Fill(this, color)) + panels + listOfNotNull(knob?.let { Fill(it, KnobColor) }) +
        edges(OpeningEdge)
}

private fun Rect.doorway(color: Rgb): List<SceneElement> {
    val jamb = minOf(width / DOOR_STILE_SHARE, DoorStile)
    return listOf(
        Fill(this, color.toward(Black, JAMB_SHADE)),
        Fill(Rect(left + jamb, bottom, right - jamb, top - jamb), color),
    ).filterNot { it.rect.isEmpty } + edges(OpeningEdge)
}

private fun Rect.window(color: Rgb): List<SceneElement> {
    val sash = minOf(width, height) / SASH_SHARE
    val meeting = bottom + height / 2
    return listOf(
        Fill(this, color),
        Fill(Rect(left + sash, bottom + sash, right - sash, meeting - sash / 2), GlassColor),
        Fill(Rect(left + sash, meeting + sash / 2, right - sash, top - sash), GlassColor),
    ).filterNot { it.rect.isEmpty } + edges(OpeningEdge)
}

private fun Opening.border(
    rect: Rect,
    lit: (Rgb) -> Rgb,
): List<SceneElement> {
    val masonry = borderFinish?.masonryOn(rect, color, lit) ?: return rect.tiles(color, tileBorder)
    return listOf(Fill(rect, lit(shownColor)), masonry)
}

private fun Rect.firebox(border: Length) = Rect(left + border, bottom, right - border, top - border)

private fun Rect.tiles(
    color: Rgb,
    border: Length,
): List<SceneElement> =
    listOf(Fill(this, color)) + grout(firebox(border), color.toward(Black, GROUT_SHADE)) + edges(OpeningEdge)

private fun Rect.fireplace(border: Length): List<SceneElement> {
    val firebox = firebox(border)
    val back =
        Rect(
            firebox.left + firebox.width / FIREBOX_SPLAY,
            bottom + firebox.height / FIREBOX_SPLAY,
            firebox.right - firebox.width / FIREBOX_SPLAY,
            firebox.top,
        )
    val hearth =
        listOf(
            Point(firebox.left, bottom),
            Point(back.left, back.bottom),
            Point(back.right, back.bottom),
            Point(firebox.right, bottom),
        )
    return listOf(Fill(firebox, FireboxSide), Fill(back, FireboxBack)) + back.bricks() +
        Polygon(hearth, FireboxFloor) + Shadow(firebox, FIREBOX_SHADOW) +
        firebox.edges(FireboxFrame)
}

fun Rect.tiled(color: Rgb): List<SceneElement> {
    val seam = color.toward(Black, GROUT_SHADE)
    return listOf(Fill(this, color)) +
        steps(left + TileSize, right, TileSize).map { Line(Point(it, bottom), Point(it, top), seam) } +
        steps(bottom + TileSize, top, TileSize).map { Line(Point(left, it), Point(right, it), seam) }
}

private fun Rect.grout(
    firebox: Rect,
    color: Rgb,
): List<Line> {
    val beside =
        steps(bottom + TileSize, firebox.top, TileSize).flatMap { y ->
            listOf(
                Line(Point(left, y), Point(firebox.left, y), color),
                Line(Point(firebox.right, y), Point(right, y), color),
            )
        }
    val above =
        (steps(firebox.left, firebox.right, TileSize) + firebox.right).map { x ->
            Line(Point(x, firebox.top), Point(x, top), color)
        }
    return beside + above
}

private fun Rect.bricks(): List<Line> =
    steps(bottom, top, BrickHeight).flatMapIndexed { row, y ->
        val course = Line(Point(left, y), Point(right, y), FireboxMortar)
        val first = left + if (row % 2 == 0) BrickLength else BrickLength / 2
        listOf(course) +
            steps(first, right, BrickLength).map { x ->
                Line(Point(x, y), Point(x, minOf(y + BrickHeight, top)), FireboxMortar)
            }
    }

private fun steps(
    from: Length,
    until: Length,
    step: Length,
): List<Length> = generateSequence(from) { it + step }.takeWhile { it < until }.toList()

private fun Rect.outlet(color: Rgb): List<SceneElement> {
    val slotWidth = width / OUTLET_SLOT_SHARE
    val slotHeight = height / OUTLET_SLOT_SHARE
    val centre = left + width / 2
    val third = height / SOCKET_SPACING
    val sockets =
        listOf(bottom + third, top - third).map { y ->
            Fill(Rect(centre - slotWidth, y - slotHeight / 2, centre + slotWidth, y + slotHeight / 2), SocketColor)
        }
    return listOf(Fill(this, color)) + sockets + edges(OpeningEdge)
}

private fun Rect.edges(color: Rgb): List<Line> {
    val corners = listOf(Point(left, bottom), Point(right, bottom), Point(right, top), Point(left, top))
    return corners.zip(corners.drop(1) + corners.first()) { start, end -> Line(start, end, color) }
}

internal val GlassColor = Rgb(0xB7CCD8)
private val SocketColor = Rgb(0x4A4640)
private val KnobColor = Rgb(0xB0925A)
private val OpeningEdge = Rgb(0x8C8478)
private val DoorStile = Length.inches(5)
private val KnobHeight = Length.inches(36)
private val KnobSize = Length.inches(2)
private val FireboxSide = Rgb(0x2A2421)
private val FireboxBack = Rgb(0x4A3D36)
private val FireboxFloor = Rgb(0x5A4C43)
private val FireboxMortar = Rgb(0x362C27)
private val FireboxFrame = Rgb(0x1C1917)
private val TileSize = Length.inches(3)
private val BrickHeight = Length.inches(2, 1, 2)
private val BrickLength = Length.inches(8)
private const val FIREBOX_SPLAY = 7
private const val FIREBOX_SHADOW = 0.6f
private const val GROUT_SHADE = 14
private const val DOOR_STILE_SHARE = 6
private const val LOCK_RAIL_DIVISIONS = 5
private const val SOCKET_SPACING = 3
private const val PANEL_SHADE = 15
private const val JAMB_SHADE = 25
private const val SASH_SHARE = 16
private const val OUTLET_SLOT_SHARE = 6
