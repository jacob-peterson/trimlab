package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame

internal fun PictureFrame.boxesIn(region: Rect): List<Rect> {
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
