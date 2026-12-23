package io.github.jacobpeterson.trimlab.scene.view

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.scene.Point
import kotlin.math.min
import kotlin.math.roundToLong

/** A point in screen pixels: x runs right and y runs down from the canvas's top left corner. */
data class ScreenPoint(
    val x: Float,
    val y: Float,
)

data class ScreenRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left

    val height: Float get() = bottom - top
}

class Viewport(
    val bounds: Rect,
    val width: Float,
    val height: Float,
    val padding: Float = 0f,
) : WallView {
    init {
        require(fits(bounds, width, height, padding)) {
            "a $width x $height canvas with $padding padding cannot show $bounds"
        }
    }

    val pixelsPerTick: Double =
        min(
            (width - 2.0 * padding) / bounds.width.ticks,
            (height - 2.0 * padding) / bounds.height.ticks,
        )

    private val originX: Double = (width - bounds.width.ticks * pixelsPerTick) / 2
    private val originY: Double = (height - bounds.height.ticks * pixelsPerTick) / 2

    override fun toScreen(point: Point): ScreenPoint =
        ScreenPoint(
            x = (originX + (point.x - bounds.left).ticks * pixelsPerTick).toFloat(),
            y = (originY + (bounds.top - point.y).ticks * pixelsPerTick).toFloat(),
        )

    fun toScreen(rect: Rect): ScreenRect {
        val topLeft = toScreen(Point(rect.left, rect.top))
        val bottomRight = toScreen(Point(rect.right, rect.bottom))
        return ScreenRect(topLeft.x, topLeft.y, bottomRight.x, bottomRight.y)
    }

    fun toScreen(length: Length): Float = (length.ticks * pixelsPerTick).toFloat()

    override fun toWall(point: ScreenPoint): Point =
        Point(
            x = bounds.left + Length(((point.x - originX) / pixelsPerTick).roundToLong()),
            y = bounds.top - Length(((point.y - originY) / pixelsPerTick).roundToLong()),
        )

    fun toWall(pixels: Float): Length = Length((pixels / pixelsPerTick).roundToLong())

    override fun toWall(
        pixels: Float,
        around: ScreenPoint,
    ): Length = toWall(pixels)

    override fun travel(
        from: ScreenPoint,
        to: ScreenPoint,
    ): Point = Point(toWall(to.x - from.x), toWall(from.y - to.y))

    companion object {
        fun fitting(
            bounds: Rect,
            width: Float,
            height: Float,
            padding: Float = 0f,
        ): Viewport? = if (fits(bounds, width, height, padding)) Viewport(bounds, width, height, padding) else null

        private fun fits(
            bounds: Rect,
            width: Float,
            height: Float,
            padding: Float,
        ): Boolean = !bounds.isEmpty && padding >= 0f && width > 2 * padding && height > 2 * padding
    }
}
