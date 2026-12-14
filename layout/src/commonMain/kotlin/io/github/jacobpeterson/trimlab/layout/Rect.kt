package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length

/** A rectangle in wall coordinates: x runs right from the left end of the wall, y runs up from the floor. */
data class Rect(val left: Length, val bottom: Length, val right: Length, val top: Length) {
    val width: Length get() = right - left

    val height: Length get() = top - bottom

    val isEmpty: Boolean get() = right <= left || top <= bottom

    /** The part of this rectangle inside [other], or null if they share no area. */
    fun intersect(other: Rect): Rect? = Rect(
        left = maxOf(left, other.left),
        bottom = maxOf(bottom, other.bottom),
        right = minOf(right, other.right),
        top = minOf(top, other.top),
    ).takeUnless { it.isEmpty }
}
