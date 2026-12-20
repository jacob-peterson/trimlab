package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard

internal fun BeadBoard.partsIn(region: Rect): List<Pair<Rect, Part>> {
    val capBottom = (region.top - capHeight).coerceAtLeast(region.bottom)
    val cap = region.copy(bottom = capBottom)
    val boards = region.copy(top = capBottom)
    if (boards.isEmpty || boardWidth <= Length.Zero) return listOf(cap to Part.CAP).filterNot { it.first.isEmpty }
    val widths = boardWidthsIn(boards.width)
    val lefts = widths.runningFold(boards.left) { left, width -> left + width }
    val planks = widths.indices.map { boards.copy(left = lefts[it], right = lefts[it + 1]) }
    val ripped = widths.size > 1 && widths.first() < boardWidth
    val beads = planks.flatMapIndexed { i, plank -> beadsOn(plank, fromRight = i == 0 && ripped) }
    return planks.map { it to Part.BEADED_BOARD } + beads.map { it to Part.BEAD } +
        listOf(cap to Part.CAP).filterNot { it.first.isEmpty }
}

private fun BeadBoard.boardWidthsIn(width: Length): List<Length> {
    val full = (width.ticks / boardWidth.ticks).toInt()
    val left = Length(width.ticks % boardWidth.ticks)
    if (full == 0) return listOf(width)
    if (left == Length.Zero) return List(full) { boardWidth }
    val (first, last) = (boardWidth + left).splitFromCentre(2)
    return listOf(first) + List(full - 1) { boardWidth } + last
}

private fun BeadBoard.beadsOn(
    plank: Rect,
    fromRight: Boolean,
): List<Rect> {
    if (beadSpacing <= Length.Zero) return emptyList()
    val half = BeadWidth / 2
    return generateSequence(beadSpacing) { it + beadSpacing }
        .takeWhile { it < plank.width }
        .map { offset -> if (fromRight) plank.right - offset else plank.left + offset }
        .map { x -> plank.copy(left = x - half, right = x + half) }
        .toList()
}

private val BeadWidth = Length.inches(0, 1, 8)
