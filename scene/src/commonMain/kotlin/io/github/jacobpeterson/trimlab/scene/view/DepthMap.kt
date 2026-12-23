package io.github.jacobpeterson.trimlab.scene.view

import kotlin.math.abs
import kotlin.random.Random

class DepthMap(
    val width: Int,
    val height: Int,
    nearness: FloatArray,
) {
    private val levels: FloatArray
    private val isFlat: Boolean

    init {
        require(nearness.size == width * height) { "$width by $height needs ${width * height} levels" }
        val farthest = nearness.min()
        val range = nearness.max() - farthest
        isFlat = range <= 0
        levels = if (isFlat) nearness else FloatArray(nearness.size) { (nearness[it] - farthest) / range }
    }

    fun withoutSpecks(): DepthMap {
        val near = FloatArray(SPECK_REACH * SPECK_REACH)
        val calm =
            FloatArray(levels.size) { index ->
                val column = index % width
                val row = index / width
                for (place in near.indices) {
                    val x = (column + place % SPECK_REACH - SPECK_REACH / 2).coerceIn(0, width - 1)
                    val y = (row + place / SPECK_REACH - SPECK_REACH / 2).coerceIn(0, height - 1)
                    near[place] = levels[y * width + x]
                }
                near.sort()
                near[near.size / 2]
            }
        return DepthMap(width, height, calm)
    }

    fun coverInFrontOf(wall: ScreenQuad): Cover? {
        val plane = planeOf(wall) ?: return null
        val cover =
            FloatArray(levels.size) { index ->
                ((pointAt(index).above(plane) - NEARER) / (CLEARLY_NEARER - NEARER)).toFloat().coerceIn(0f, 1f)
            }
        return Cover(width, height, cover)
    }

    fun holesIn(wall: ScreenQuad): List<WallHole> {
        val plane = planeOf(wall) ?: return emptyList()
        val warp = Homography.between(ScreenRect(0f, 0f, 1f, 1f), wall) ?: return emptyList()
        return WallGrid { across, down ->
            val place = warp.map(ScreenPoint(across.toFloat(), down.toFloat()))
            val x = (place.x * width).toInt()
            val y = (place.y * height).toInt()
            x in 0 until width && y in 0 until height && pointAt(y * width + x).above(plane) < -CLEARLY_FARTHER
        }.holes()
    }

    private fun planeOf(wall: ScreenQuad): Plane? {
        if (isFlat || !wall.isUpright) return null
        val points =
            (0 until height step SAMPLE_STEP).flatMap { row ->
                (0 until width step SAMPLE_STEP).map { pointAt(row * width + it) }
            }
        val inside = points.filter { wall.holds(it) }
        val unwarp = Homography.between(ScreenRect(0f, 0f, 1f, 1f), wall)?.inverse() ?: return null
        val byTheCeiling =
            inside.filter { unwarp.map(ScreenPoint(it.across.toFloat(), it.down.toFloat())).y < CEILING_STRIP }
        if (inside.size < PLANE_POINTS) return null
        val random = Random(SEED)
        val best =
            List(TRIES) { Plane.through(List(PLANE_POINTS) { inside.random(random) }) }
                .filterNotNull()
                .maxByOrNull { plane ->
                    plane.fitTo(inside) + CEILING_WEIGHT * plane.fitTo(byTheCeiling)
                } ?: return null
        return Plane.through(inside.filter { abs(it.above(best)) < ON_THE_WALL }) ?: best
    }

    private fun Plane.fitTo(points: List<DepthPoint>): Int =
        points.sumOf { point ->
            val above = point.above(this)
            val score =
                if (abs(above) < ON_THE_WALL) {
                    1
                } else if (above < 0) {
                    -1
                } else {
                    0
                }
            score
        }

    private fun pointAt(index: Int) =
        DepthPoint(
            across = (index % width + 0.5) / width,
            down = (index / width + 0.5) / height,
            near = levels[index].toDouble(),
        )

    private companion object {
        const val SPECK_REACH = 5
        const val SAMPLE_STEP = 4
        const val PLANE_POINTS = 3
        const val TRIES = 400
        const val SEED = 1
        const val ON_THE_WALL = 0.008
        const val NEARER = 0.008
        const val CLEARLY_NEARER = 0.016
        const val CLEARLY_FARTHER = 0.03
        const val CEILING_STRIP = 0.12f
        const val CEILING_WEIGHT = 12
    }
}

private class DepthPoint(
    val across: Double,
    val down: Double,
    val near: Double,
) {
    fun above(plane: Plane): Double = near - (plane.perAcross * across + plane.perDown * down + plane.start)
}

private class Plane(
    val perAcross: Double,
    val perDown: Double,
    val start: Double,
) {
    companion object {
        private const val TOO_THIN = 1e-9

        fun through(points: List<DepthPoint>): Plane? {
            if (points.isEmpty()) return null
            val across = points.sumOf { it.across } / points.size
            val down = points.sumOf { it.down } / points.size
            val near = points.sumOf { it.near } / points.size

            fun spread(
                one: (DepthPoint) -> Double,
                other: (DepthPoint) -> Double,
            ) = points.sumOf { one(it) * other(it) }
            val x = { point: DepthPoint -> point.across - across }
            val y = { point: DepthPoint -> point.down - down }
            val z = { point: DepthPoint -> point.near - near }
            val size = spread(x, x) * spread(y, y) - spread(x, y) * spread(x, y)
            if (size < TOO_THIN) return null
            val perAcross = (spread(x, z) * spread(y, y) - spread(y, z) * spread(x, y)) / size
            val perDown = (spread(y, z) * spread(x, x) - spread(x, z) * spread(x, y)) / size
            return Plane(perAcross, perDown, near - perAcross * across - perDown * down)
        }
    }
}

private fun ScreenQuad.holds(point: DepthPoint): Boolean =
    corners.indices.all { index ->
        val from = corners[index]
        val to = corners[(index + 1) % corners.size]
        (to.x - from.x) * (point.down - from.y) - (to.y - from.y) * (point.across - from.x) >= 0
    }
