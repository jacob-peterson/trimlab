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
        OpeningKind.DOOR -> rect.door()
        OpeningKind.WINDOW -> rect.window()
        OpeningKind.OUTLET -> rect.outlet()
    }
}

private fun Rect.door(): List<SceneElement> {
    val stile = minOf(width / DOOR_STILE_SHARE, DoorStile)
    val inner = Rect(left + stile, bottom + stile, right - stile, top - stile)
    val middle = inner.bottom + inner.height * 2 / LOCK_RAIL_DIVISIONS
    val panels =
        listOf(inner.copy(top = middle - stile / 2), inner.copy(bottom = middle + stile / 2))
            .filterNot { it.isEmpty }
            .flatMap { it.edges(DoorColor.toward(Black, PANEL_SHADE)) }
    val knobLeft = right - stile / 2 - KnobSize / 2
    val knob =
        Rect(knobLeft, KnobHeight - KnobSize / 2, knobLeft + KnobSize, KnobHeight + KnobSize / 2).takeIf {
            it.top < top &&
                it.left > left
        }
    return listOf(Fill(this, DoorColor)) + panels + listOfNotNull(knob?.let { Fill(it, KnobColor) }) +
        edges(OpeningEdge)
}

private fun Rect.window(): List<SceneElement> {
    val sash = minOf(width, height) / SASH_SHARE
    val meeting = bottom + height / 2
    return listOf(
        Fill(this, SashColor),
        Fill(Rect(left + sash, bottom + sash, right - sash, meeting - sash / 2), GlassColor),
        Fill(Rect(left + sash, meeting + sash / 2, right - sash, top - sash), GlassColor),
    ).filterNot { it.rect.isEmpty } + edges(OpeningEdge)
}

private fun Rect.outlet(): List<SceneElement> {
    val slotWidth = width / OUTLET_SLOT_SHARE
    val slotHeight = height / OUTLET_SLOT_SHARE
    val centre = left + width / 2
    val third = height / SOCKET_SPACING
    val sockets =
        listOf(bottom + third, top - third).map { y ->
            Fill(Rect(centre - slotWidth, y - slotHeight / 2, centre + slotWidth, y + slotHeight / 2), SocketColor)
        }
    return listOf(Fill(this, PlateColor)) + sockets + edges(OpeningEdge)
}

private fun Rect.edges(color: Rgb): List<Line> {
    val corners = listOf(Point(left, bottom), Point(right, bottom), Point(right, top), Point(left, top))
    return corners.zip(corners.drop(1) + corners.first()) { start, end -> Line(start, end, color) }
}

internal val DoorColor = Rgb(0xE6E0D4)
internal val GlassColor = Rgb(0xB7CCD8)
internal val SashColor = Rgb(0xF4F2EE)
internal val PlateColor = Rgb(0xF2F0EA)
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
private const val SASH_SHARE = 16
private const val OUTLET_SLOT_SHARE = 6
