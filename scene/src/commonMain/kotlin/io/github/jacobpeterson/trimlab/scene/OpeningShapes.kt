package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Line

internal fun Opening.drawn(): List<SceneElement> {
    val rect = Rect(left, bottom, right, top)
    if (rect.isEmpty) return emptyList()
    return when (kind) {
        OpeningKind.DOOR -> rect.door(color)
        OpeningKind.DOORWAY -> rect.doorway(color)
        OpeningKind.WINDOW -> rect.window(color)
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
private const val DOOR_STILE_SHARE = 6
private const val LOCK_RAIL_DIVISIONS = 5
private const val SOCKET_SPACING = 3
private const val PANEL_SHADE = 15
private const val JAMB_SHADE = 25
private const val SASH_SHARE = 16
private const val OUTLET_SLOT_SHARE = 6
