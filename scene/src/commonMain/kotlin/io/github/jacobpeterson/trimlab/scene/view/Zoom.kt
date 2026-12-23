package io.github.jacobpeterson.trimlab.scene.view

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.scene.Point
import kotlin.math.roundToLong

fun Rect.focusedOn(
    target: Rect,
    width: Length,
    height: Length,
): Rect {
    val centreX = target.left + target.width / 2
    val centreY = target.bottom + target.height / 2
    return Rect(
        centreX - width / 2,
        centreY - height / 2,
        centreX - width / 2 + width,
        centreY - height / 2 + height,
    ).keptInside(this)
}

fun Rect.croppedAround(
    target: Rect,
    aspect: Double,
): Rect {
    val height = maxOf(Length((width.ticks / aspect).roundToLong()), target.height * ROOM_PERCENT / 100)
    return if (height >= this.height) this else focusedOn(target, width, height)
}

fun Rect.keptInside(outer: Rect): Rect {
    val width = minOf(width, outer.width)
    val height = minOf(height, outer.height)
    val left = left.coerceIn(outer.left, outer.right - width)
    val bottom = bottom.coerceIn(outer.bottom, outer.top - height)
    return Rect(left, bottom, left + width, bottom + height)
}

fun Rect.zoomedBy(
    factor: Double,
    about: Point,
): Rect {
    fun scaled(
        edge: Length,
        centre: Length,
    ) = centre + Length(((edge - centre).ticks / factor).roundToLong())
    return Rect(scaled(left, about.x), scaled(bottom, about.y), scaled(right, about.x), scaled(top, about.y))
}

fun Rect.shiftedBy(
    x: Length,
    y: Length,
): Rect = Rect(left + x, bottom + y, right + x, top + y)

fun Rect.covers(other: Rect): Boolean = width >= other.width && height >= other.height

private const val ROOM_PERCENT = 120
