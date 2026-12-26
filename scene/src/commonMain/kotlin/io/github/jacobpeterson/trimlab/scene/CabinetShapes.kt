package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.layout.Piece
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.layout.openingBehind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.scene.SceneElement.Around
import io.github.jacobpeterson.trimlab.scene.SceneElement.CastShadow
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Molding

internal val CabinetParts =
    setOf(
        Part.CABINET_BACK,
        Part.CABINET_SIDE,
        Part.CABINET_SHELF,
        Part.CABINET_STILE,
        Part.CABINET_RAIL,
        Part.COUNTERTOP,
        Part.DOOR_PANEL,
        Part.DOOR_STILE,
        Part.DOOR_RAIL,
        Part.DOOR_PULL,
        Part.SHELF_CONTENTS,
    )

internal fun Piece.cabinetry(paint: Rgb): List<SceneElement> =
    when (part) {
        Part.CABINET_BACK -> {
            recess(paint)
        }

        Part.CABINET_SIDE -> {
            emptyList()
        }

        Part.CABINET_SHELF -> {
            val behind = (area ?: bounds).copy(left = bounds.left, right = bounds.right)
            listOf(shadowOf(Caster(bounds), ShelfReach, within = behind), board(paint, Edge.TOP))
        }

        Part.COUNTERTOP -> {
            val front = (area ?: bounds).copy(top = bounds.top)
            listOf(shadowOf(Caster(bounds), CountertopReach, within = front), board(paint, Edge.TOP))
        }

        Part.DOOR_PANEL -> {
            val shadow = shadowOf(Caster(bounds.grownBy(PanelReach), bounds), PanelReach, within = bounds)
            listOf(Fill(bounds, paint), shadow)
        }

        Part.DOOR_PULL -> {
            listOf(
                shadowOf(Caster(bounds), PullReach, within = bounds.grownBy(PullReach * 2)),
                Molding(bounds.corners(Edge.LEFT), Edge.LEFT, Brass, Sheen.SEMI_GLOSS, RoundedBead),
            )
        }

        Part.SHELF_CONTENTS -> {
            shelved()
        }

        Part.CABINET_STILE, Part.DOOR_STILE -> {
            listOf(board(paint, Edge.LEFT))
        }

        else -> {
            listOf(board(paint, Edge.TOP))
        }
    }

private fun Piece.recess(paint: Rgb): List<SceneElement> {
    val builtIn = layer.spec as? BuiltIn ?: return emptyList()
    val opening = builtIn.openingBehind(uncut) ?: return listOf(Fill(bounds, paint))
    val behindDoors = builtIn.hasCabinets && uncut.bottom < builtIn.shelvesBottom
    val shade = if (behindDoors) BEHIND_DOORS_PERCENT else RECESS_PERCENT
    return listOf(
        Fill(bounds, paint.toward(Black, shade)),
        shadowOf(Caster(bounds.grownBy(RecessReach), opening), RecessReach, within = bounds),
    )
}

private fun Piece.board(
    paint: Rgb,
    from: Edge,
): Molding {
    val across = if (from == Edge.LEFT) bounds.width else bounds.height
    return Molding(bounds.corners(from), from, paint, layer.sheen, layer.spec.section.withEasedEdges(across))
}

internal fun shadowOf(
    caster: Caster,
    reach: Length,
    within: Rect,
): SceneElement = Around(emptyList(), within, listOf(CastShadow(listOf(caster), reach)))

internal fun Rect.grownBy(reach: Length): Rect = Rect(left - reach, bottom - reach, right + reach, top + reach)

private const val RECESS_PERCENT = 14
private const val BEHIND_DOORS_PERCENT = 70
private val RecessReach = Length.inches(4)
private val ShelfReach = Length.inches(3)
private val CountertopReach = Length.inches(1)
private val PanelReach = Length.inches(0, 1, 2)
private val PullReach = Length.inches(0, 3, 8)
private val Brass = Rgb(0xB08D57)
