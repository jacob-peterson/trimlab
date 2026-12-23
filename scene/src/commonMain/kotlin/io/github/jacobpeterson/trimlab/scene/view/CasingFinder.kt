package io.github.jacobpeterson.trimlab.scene.view

import kotlin.math.abs
import kotlin.math.hypot

fun WallHole.withItsCasing(
    photo: PhotoPixels,
    wall: ScreenQuad,
): WallHole = CasingFinder(photo, wall)?.around(this) ?: this

private class CasingFinder(
    private val photo: PhotoPixels,
    private val warp: Homography,
    private val wideness: Double,
) {
    fun around(hole: WallHole): WallHole {
        val upright = (hole.top - hole.bottom) * CORNER_SHARE
        val heights = steps(hole.bottom + upright, hole.top - upright)
        val level = (hole.right - hole.left) * CORNER_SHARE
        val acrosses = steps(hole.left + level, hole.right - level)
        val left = casingWidth { out -> heights.map { colorAt(hole.left - out / wideness, it) } }
        val right = casingWidth { out -> heights.map { colorAt(hole.right + out / wideness, it) } }
        val top = casingWidth { out -> acrosses.map { colorAt(it, hole.top + out) } }
        val below = casingWidth { out -> acrosses.map { colorAt(it, hole.bottom - out) } }
        val bottom = below.takeUnless { hole.reachesFloor }
        val usual = listOfNotNull(left, right, top, bottom).sorted().let { it[it.size / 2] }

        fun Double.orUsual() = if (abs(this - usual) <= usual * ALIKE) this else usual
        return WallHole(
            left = maxOf(hole.left - left.orUsual() / wideness, 0.0),
            bottom = maxOf(hole.bottom - (bottom?.orUsual() ?: 0.0), 0.0),
            right = minOf(hole.right + right.orUsual() / wideness, 1.0),
            top = minOf(hole.top + top.orUsual(), 1.0),
        )
    }

    private fun casingWidth(colorsAt: (out: Double) -> List<Int?>): Double {
        val shades = List(REACH + WALL_STEPS) { step -> colorsAt(step * STEP).filterNotNull().middleColor() }
        val wall = shades.drop(REACH).filterNotNull().middle() ?: return 0.0
        val apart = shades.take(REACH).map { it?.unlike(wall) ?: 0 }
        val edge = apart.indexOfLast { it >= CLEARLY_UNLIKE } + 1
        return if (edge < REACH) edge * STEP else 0.0
    }

    private fun colorAt(
        across: Double,
        up: Double,
    ): Int? {
        if (across !in 0.0..1.0 || up !in 0.0..1.0) return null
        val place = warp.map(ScreenPoint(across.toFloat(), (1 - up).toFloat()))
        val x = (place.x * photo.width).toInt()
        val y = (place.y * photo.height).toInt()
        return if (x in 0 until photo.width && y in 0 until photo.height) photo.colorAt(x, y) else null
    }

    private fun steps(
        from: Double,
        to: Double,
    ) = List(SAMPLES) { from + (to - from) * it / (SAMPLES - 1) }

    private fun List<Int>.middleColor(): Shade? =
        if (isEmpty()) null else Shade(Channels.map { shift -> map { it shr shift and 0xFF }.sorted()[size / 2] })

    private fun List<Shade>.middle(): Shade? =
        if (isEmpty()) null else Shade(Channels.indices.map { index -> map { it.levels[index] }.sorted()[size / 2] })

    private class Shade(
        val levels: List<Int>,
    ) {
        fun unlike(other: Shade): Int = levels.zip(other.levels).maxOf { (one, two) -> abs(one - two) }
    }

    companion object {
        private val Channels = listOf(16, 8, 0)
        private const val CORNER_SHARE = 0.15
        private const val SAMPLES = 41
        private const val STEP = 0.0025
        private const val REACH = 36
        private const val WALL_STEPS = 12
        private const val CLEARLY_UNLIKE = 14
        private const val ALIKE = 0.5

        operator fun invoke(
            photo: PhotoPixels,
            wall: ScreenQuad,
        ): CasingFinder? {
            val warp = Homography.between(ScreenRect(0f, 0f, 1f, 1f), wall) ?: return null

            fun length(
                from: ScreenPoint,
                to: ScreenPoint,
            ) = hypot((to.x - from.x) * photo.width.toDouble(), (to.y - from.y) * photo.height.toDouble())
            val width = length(wall.topLeft, wall.topRight) + length(wall.bottomLeft, wall.bottomRight)
            val height = length(wall.topLeft, wall.bottomLeft) + length(wall.topRight, wall.bottomRight)
            return CasingFinder(photo, warp, width / height)
        }
    }
}
