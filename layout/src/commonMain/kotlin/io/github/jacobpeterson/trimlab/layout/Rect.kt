package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length

/** A rectangle in wall coordinates: x runs right from the left end of the wall, y runs up from the floor. */
data class Rect(
    val left: Length,
    val bottom: Length,
    val right: Length,
    val top: Length,
) {
    val width: Length get() = right - left

    val height: Length get() = top - bottom

    val isEmpty: Boolean get() = right <= left || top <= bottom

    fun intersect(other: Rect): Rect? =
        Rect(
            left = maxOf(left, other.left),
            bottom = maxOf(bottom, other.bottom),
            right = minOf(right, other.right),
            top = minOf(top, other.top),
        ).takeUnless { it.isEmpty }

    fun minus(other: Rect): List<Rect> {
        val cut = intersect(other) ?: return listOf(this)
        return listOf(
            copy(right = cut.left),
            copy(left = cut.right),
            Rect(cut.left, bottom, cut.right, cut.bottom),
            Rect(cut.left, cut.top, cut.right, top),
        ).filterNot { it.isEmpty }
    }

    fun notchedAround(stops: List<Rect>): List<Pair<Rect, List<Rect>>> {
        val (whole, part) =
            stops.filter { it.bottom < top && bottom < it.top }.partition {
                it.bottom <= bottom &&
                    it.top >= top
            }
        return between(whole).map { board -> board to part.mapNotNull { it.intersect(board) }.sortedBy { it.left } }
    }

    fun between(stops: List<Rect>): List<Rect> {
        val segments = mutableListOf<Rect>()
        var start = left
        stops
            .filter { it.bottom < top && bottom < it.top }
            .sortedBy { it.left }
            .forEach { stop ->
                if (stop.left > start) segments += copy(left = start, right = minOf(stop.left, right))
                start = maxOf(start, stop.right)
            }
        if (start < right) segments += copy(left = start)
        return segments
    }
}
