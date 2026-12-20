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
