package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame

internal fun PictureFrame.boxesIn(
    region: Rect,
    segments: List<Rect>,
): List<Rect> {
    if (segments == listOf(region)) return boxesAcross(region)
    val boxWidth = boxWidthIn(region.width)
    val smallest = moldingWidth * PictureFrame.SMALLEST_BOX_IN_MOLDINGS
    val bySegment =
        segments
            .map { segment ->
                val count = boxCountFor(segment.width, boxWidth)
                copy(boxCount = count)
                    .boxesAcross(segment)
                    .takeIf { boxes -> boxes.all { it.width >= smallest } }
                    ?.chunked(count)
                    .orEmpty()
            }.filter { it.isNotEmpty() }
    val rows = bySegment.firstOrNull()?.indices ?: IntRange.EMPTY
    return rows.flatMap { row -> bySegment.flatMap { it[row] } }
}

private fun PictureFrame.boxesAcross(region: Rect): List<Rect> {
    val bottom = region.bottom + bottomMargin
    val widths = (region.width - sideMargin * 2 - gap * (boxCount - 1)).splitFromCentre(boxCount)
    val heights = boxHeightsIn(region.height)
    if (heights.any { it <= Length.Zero } || widths.any { it <= Length.Zero }) return emptyList()
    val lefts = widths.runningFold(region.left + sideMargin) { left, width -> left + width + gap }
    val bottoms = heights.runningFold(bottom) { below, height -> below + height + gap }
    return heights.indices.flatMap { row ->
        widths.mapIndexed { i, width -> Rect(lefts[i], bottoms[row], lefts[i] + width, bottoms[row] + heights[row]) }
    }
}

internal fun PictureFrame.boxesOverAndUnder(
    region: Rect,
    stops: List<Rect>,
): List<Rect> {
    val boxWidth = boxWidthIn(region.width)
    val heights = boxHeightsIn(region.height)
    if (boxWidth <= Length.Zero || heights.any { it <= Length.Zero }) return emptyList()
    val bottoms = heights.runningFold(region.bottom + bottomMargin) { below, height -> below + height + gap }
    val (whole, part) = region.around(stops).partition { it.height == region.height }
    val rooms = part.map { roomFor(it, region, whole) }.filterNot { it.isEmpty }
    return heights.indices.flatMap { row ->
        val band = region.copy(bottom = bottoms[row], top = bottoms[row] + heights[row])
        rooms.mapNotNull { it.intersect(band) }.flatMap { boxesFilling(it, boxWidth) }
    }
}

private fun PictureFrame.roomFor(
    area: Rect,
    region: Rect,
    whole: List<Rect>,
): Rect {
    fun inset(
        atWallEnd: Boolean,
        besideWhole: Boolean,
    ) = when {
        atWallEnd -> sideMargin
        besideWhole -> Length.Zero
        else -> gap / 2
    }
    val fromOpening = marginFromOpening(area, region)
    return Rect(
        left = area.left + inset(area.left == region.left, whole.any { it.right == area.left }),
        bottom = if (area.bottom == region.bottom) area.bottom else area.bottom + fromOpening,
        right = area.right - inset(area.right == region.right, whole.any { it.left == area.right }),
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
    val smallest = moldingWidth * PictureFrame.SMALLEST_BOX_IN_MOLDINGS
    val spare = (area.height - fromRegion - smallest) / listOf(overOpening, underOpening).count { it }
    return if (spare >= sideMargin / 2) minOf(sideMargin, spare) else sideMargin
}

private fun PictureFrame.boxesFilling(
    room: Rect,
    boxWidth: Length,
): List<Rect> {
    val smallest = moldingWidth * PictureFrame.SMALLEST_BOX_IN_MOLDINGS
    val count = copy(sideMargin = Length.Zero).boxCountFor(room.width, boxWidth)
    val widths = (room.width - gap * (count - 1)).splitFromCentre(count)
    if (room.height < smallest || widths.any { it < smallest }) return emptyList()
    val lefts = widths.runningFold(room.left) { left, width -> left + width + gap }
    return widths.mapIndexed { i, width -> room.copy(left = lefts[i], right = lefts[i] + width) }
}
