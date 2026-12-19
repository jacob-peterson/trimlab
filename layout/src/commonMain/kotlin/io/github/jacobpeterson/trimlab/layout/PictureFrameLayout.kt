package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame

internal fun PictureFrame.boxesIn(region: Rect): List<Rect> {
    val bottom = region.bottom + bottomMargin
    val top = region.top - topMargin
    val widths = (region.width - sideMargin * 2 - gap * (boxCount - 1)).splitFromCentre(boxCount)
    if (top <= bottom || widths.any { it <= Length.Zero }) return emptyList()
    val lefts = widths.runningFold(region.left + sideMargin) { left, width -> left + width + gap }
    return widths.mapIndexed { i, width -> Rect(lefts[i], bottom, lefts[i] + width, top) }
}
