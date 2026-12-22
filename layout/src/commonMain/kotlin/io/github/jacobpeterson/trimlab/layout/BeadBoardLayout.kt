package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard

internal fun BeadBoard.piecesIn(
    layer: TrimLayer,
    region: Rect,
    stops: List<Rect>,
): List<Piece> {
    val capBottom = (region.top - capHeight).coerceAtLeast(region.bottom)
    val cap = region.copy(bottom = capBottom)
    val boards = region.copy(top = capBottom)
    val caps = if (cap.isEmpty) emptyList() else cap.between(stops).map { Piece(layer, it, Part.CAP) }
    val planks = if (boards.isEmpty || boardWidth <= Length.Zero) emptyList() else planksIn(boards)
    val ripped = planks.size > 1 && planks.first().width < boardWidth
    val beads = planks.flatMapIndexed { i, plank -> beadsOn(plank, fromRight = i == 0 && ripped) }
    return planks.flatMap { it.cutAround(stops) }.map { (board, notches) ->
        Piece(layer, board, Part.BEADED_BOARD, notches)
    } + beads.flatMap { it.brokenBy(stops) }.map { Piece(layer, it, Part.BEAD) } + caps
}

private fun BeadBoard.planksIn(boards: Rect): List<Rect> {
    val widths = boardWidthsIn(boards.width)
    val lefts = widths.runningFold(boards.left) { left, width -> left + width }
    return widths.indices.map { boards.copy(left = lefts[it], right = lefts[it + 1]) }
}

private fun Rect.cutAround(stops: List<Rect>): List<Pair<Rect, List<Rect>>> =
    stackedBetween(stops.filter { it.left <= left && it.right >= right }).flatMap { it.notchedAround(stops) }

private fun Rect.brokenBy(stops: List<Rect>): List<Rect> {
    val centre = left + width / 2
    return stackedBetween(stops.filter { it.left < centre && centre < it.right })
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
