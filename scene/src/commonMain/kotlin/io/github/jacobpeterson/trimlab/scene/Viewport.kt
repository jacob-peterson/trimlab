package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import kotlin.math.min
import kotlin.math.roundToLong

/** A point in screen pixels: x runs right and y runs down from the canvas's top left corner. */
data class ScreenPoint(val x: Float, val y: Float)

/** A rectangle in screen pixels, with [top] above [bottom] on screen and so smaller. */
data class ScreenRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left

    val height: Float get() = bottom - top
}

/**
 * Maps wall coordinates onto a canvas and back. The wall [bounds] are scaled
 * evenly on both axes to fit inside the canvas less [padding] on every side,
 * then centred, so the wall keeps its shape whatever the canvas's shape.
 */
class Viewport(
    val bounds: Rect,
    val width: Float,
    val height: Float,
    val padding: Float = 0f,
) {
    init {
        require(!bounds.isEmpty) { "bounds must have area: $bounds" }
        require(padding >= 0f) { "padding must not be negative: $padding" }
        require(width > 2 * padding && height > 2 * padding) {
            "a $width x $height canvas leaves no room inside $padding padding"
        }
    }

    /** Screen pixels per wall tick. */
    val scale: Double = min(
        (width - 2.0 * padding) / bounds.width.ticks,
        (height - 2.0 * padding) / bounds.height.ticks,
    )

    private val originX: Double = (width - bounds.width.ticks * scale) / 2
    private val originY: Double = (height - bounds.height.ticks * scale) / 2

    fun toScreen(point: Point): ScreenPoint = ScreenPoint(
        x = (originX + (point.x - bounds.left).ticks * scale).toFloat(),
        y = (originY + (bounds.top - point.y).ticks * scale).toFloat(),
    )

    fun toScreen(rect: Rect): ScreenRect {
        val topLeft = toScreen(Point(rect.left, rect.top))
        val bottomRight = toScreen(Point(rect.right, rect.bottom))
        return ScreenRect(topLeft.x, topLeft.y, bottomRight.x, bottomRight.y)
    }

    fun toScreen(length: Length): Float = (length.ticks * scale).toFloat()

    /** The wall point under [point], to the nearest tick. */
    fun toWall(point: ScreenPoint): Point = Point(
        x = bounds.left + Length(((point.x - originX) / scale).roundToLong()),
        y = bounds.top - Length(((point.y - originY) / scale).roundToLong()),
    )

    /** The wall length [pixels] long on screen, to the nearest tick. */
    fun toWall(pixels: Float): Length = Length((pixels / scale).roundToLong())
}
