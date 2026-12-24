package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length

internal fun Rect.uprightsWithin(
    region: Rect,
    width: Length,
    countIn: (Length) -> Int,
): List<Rect> {
    val cutShort = height < region.height
    val besideLeft = cutShort && left > region.left
    val besideRight = cutShort && right < region.right
    val from = if (besideLeft) left - width else left
    val to = if (besideRight) right + width else right
    val count = countIn(to - from)
    if (count < 2) return emptyList()
    val spacings = (to - from - width * count).splitFromCentre(count - 1)
    return spacings
        .runningFold(from) { at, spacing -> at + width + spacing }
        .map { copy(left = it, right = it + width) }
        .drop(if (besideLeft) 1 else 0)
        .dropLast(if (besideRight) 1 else 0)
}
