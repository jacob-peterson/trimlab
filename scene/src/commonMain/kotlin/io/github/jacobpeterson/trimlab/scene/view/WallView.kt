package io.github.jacobpeterson.trimlab.scene.view

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.scene.Point

interface WallView {
    fun toScreen(point: Point): ScreenPoint

    fun toWall(point: ScreenPoint): Point?

    fun travel(
        from: ScreenPoint,
        to: ScreenPoint,
    ): Point?

    fun toWall(
        pixels: Float,
        around: ScreenPoint,
    ): Length
}

class WarpedView private constructor(
    private val flat: Viewport,
    private val warp: Homography,
) : WallView {
    private val unwarp = warp.inverse()

    override fun toScreen(point: Point): ScreenPoint = warp.map(flat.toScreen(point))

    override fun toWall(point: ScreenPoint): Point? = unwarp.mapInFront(point)?.let(flat::toWall)

    override fun travel(
        from: ScreenPoint,
        to: ScreenPoint,
    ): Point? {
        val start = toWall(from) ?: return null
        val end = toWall(to) ?: return null
        return Point(end.x - start.x, end.y - start.y)
    }

    override fun toWall(
        pixels: Float,
        around: ScreenPoint,
    ): Length {
        val across = travel(around, around.copy(x = around.x + pixels)) ?: return Length.Zero
        val up = travel(around, around.copy(y = around.y - pixels)) ?: return Length.Zero
        return maxOf((across.x + up.y) / 2, Length.Zero)
    }

    companion object {
        fun onto(
            corners: ScreenQuad,
            bounds: Rect,
        ): WarpedView? {
            val flat = Viewport.fitting(bounds, FLAT_SIDE, FLAT_SIDE) ?: return null
            val warp = Homography.between(flat.toScreen(bounds), corners) ?: return null
            return WarpedView(flat, warp)
        }

        private const val FLAT_SIDE = 1000f
    }
}
