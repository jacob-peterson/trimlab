package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame

internal fun PictureFrame.innerBoxOf(box: Piece): List<Piece> {
    val inset = moldingWidth + (innerBoxGap ?: return emptyList())
    val outer = box.bounds
    if (minOf(outer.width, outer.height) < inset * 2 + smallestBox) return emptyList()
    val inner = Rect(outer.left + inset, outer.bottom + inset, outer.right - inset, outer.top - inset)
    return listOf(box.copy(bounds = inner, part = Part.INNER_BOX, uncut = inner))
}

internal fun PictureFrame.boxesIn(
    region: Rect,
    segments: List<Rect>,
): List<Rect> {
    if (segments == listOf(region)) return boxesAcross(region, wideColumn?.index?.coerceAtMost(boxCount - 1))
    val boxWidth = plainBoxWidthIn(region.width)
    val fitting =
        segments
            .map {
                val count = boxCountFor(it.width, boxWidth)
                it to inSegment(it.left == region.left, it.right == region.right, count)
            }.filter { (segment, frame) -> frame.boxWidthIn(segment.width) >= smallestBox }
    val wide = wideColumn?.index?.coerceAtMost(fitting.sumOf { (_, frame) -> frame.boxCount } - 1)
    val firsts = fitting.runningFold(0) { first, (_, frame) -> first + frame.boxCount }
    val bySegment =
        fitting
            .mapIndexed { i, (segment, frame) ->
                val within = wide?.minus(firsts[i])?.takeIf { it in 0 until frame.boxCount }
                frame.boxesAcross(segment, within).chunked(frame.boxCount)
            }.filter { it.isNotEmpty() }
    val rows = bySegment.firstOrNull()?.indices ?: IntRange.EMPTY
    return rows.flatMap { row -> bySegment.flatMap { it[row] } }
}

private fun PictureFrame.boxesAcross(
    region: Rect,
    wide: Int?,
): List<Rect> {
    val bottom = region.bottom + bottomMargin
    val widths = columnWidthsIn(region.width, wide)
    val heights = boxHeightsIn(region.height)
    if (heights.any { it <= Length.Zero } || widths.any { it <= Length.Zero }) return emptyList()
    val lefts = widths.runningFold(region.left + leftMargin) { left, width -> left + width + gap }
    val bottoms = heights.runningFold(bottom) { below, height -> below + height + gap }
    return heights.indices.flatMap { row ->
        widths.mapIndexed { i, width -> Rect(lefts[i], bottoms[row], lefts[i] + width, bottoms[row] + heights[row]) }
    }
}

private fun PictureFrame.columnWidthsIn(
    width: Length,
    wide: Int?,
): List<Length> {
    val room = framesWidthIn(width) - gap * (boxCount - 1)
    val column = wideColumn
    if (column == null || wide == null || boxCount == 1) return room.splitFromCentre(boxCount)
    val wideWidth = column.width.coerceIn(wideColumnRangeIn(width))
    val others = (room - wideWidth).splitFromCentre(boxCount - 1)
    return others.take(wide) + wideWidth + others.drop(wide)
}

internal fun PictureFrame.boxesOverAndUnder(
    region: Rect,
    stops: List<Rect>,
): List<Rect> {
    val boxWidth = plainBoxWidthIn(region.width)
    val heights = boxHeightsIn(region.height)
    if (boxWidth <= Length.Zero || heights.any { it <= Length.Zero }) return emptyList()
    val bottoms = heights.runningFold(region.bottom + bottomMargin) { below, height -> below + height + gap }
    val (whole, part) = region.around(stops).partition { it.height == region.height }
    val filled = part + whole.filter { it.width >= sideMargin * 2 + smallestBox }
    val outline = filled.reduceOrNull(Rect::joinedWith) ?: return emptyList()
    val rooms = part.map { roomFor(it, region, whole, outline) }.filterNot { it.isEmpty }
    return heights.indices.flatMap { row ->
        val band = region.copy(bottom = bottoms[row], top = bottoms[row] + heights[row])
        rooms.mapNotNull { it.intersect(band) }.flatMap { boxesFilling(it, boxWidth) }
    }
}

private fun PictureFrame.roomFor(
    area: Rect,
    region: Rect,
    whole: List<Rect>,
    outline: Rect,
): Rect {
    fun inset(
        wallMargin: Length?,
        besideWhole: Boolean,
    ) = when {
        wallMargin != null -> wallMargin
        besideWhole -> Length.Zero
        else -> gap / 2
    }
    val fromOpening = marginFromOpening(area, region)
    val leftInset = inset(leftMargin.takeIf { area.left == region.left }, whole.any { it.right == area.left })
    val rightInset = inset(rightMargin.takeIf { area.right == region.right }, whole.any { it.left == area.right })
    val leftOffset = offsets.fromLeft.takeIf { area.left == outline.left && area.left != region.left } ?: Length.Zero
    val rightOffset =
        offsets.fromRight.takeIf { area.right == outline.right && area.right != region.right } ?: Length.Zero
    return Rect(
        left = maxOf(region.left, area.left + leftInset + leftOffset),
        bottom = if (area.bottom == region.bottom) area.bottom else area.bottom + fromOpening,
        right =
            minOf(region.right, area.right - rightInset - rightOffset),
        top = if (area.top == region.top) area.top else area.top - fromOpening,
    )
}

private fun PictureFrame.marginFromOpening(
    area: Rect,
    region: Rect,
): Length {
    val overOpening = area.bottom > region.bottom
    val underOpening = area.top < region.top
    val fromRegion =
        (if (overOpening) Length.Zero else bottomMargin) + (if (underOpening) Length.Zero else topMargin)
    val spare = (area.height - fromRegion - smallestBox) / listOf(overOpening, underOpening).count { it }
    return if (spare >= sideMargin / 2) minOf(sideMargin, spare) else sideMargin
}

private fun PictureFrame.boxesFilling(
    room: Rect,
    boxWidth: Length,
): List<Rect> {
    val count = copy(sideMargin = Length.Zero).boxCountFor(room.width, boxWidth)
    val widths = (room.width - gap * (count - 1)).splitFromCentre(count)
    if (room.height < smallestBox || widths.any { it < smallestBox }) return emptyList()
    val lefts = widths.runningFold(room.left) { left, width -> left + width + gap }
    return widths.mapIndexed { i, width -> room.copy(left = lefts[i], right = lefts[i] + width) }
}
