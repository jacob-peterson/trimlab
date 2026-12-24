package io.github.jacobpeterson.trimlab.scene.view

import kotlin.math.hypot

data class ScreenQuad(
    val topLeft: ScreenPoint,
    val topRight: ScreenPoint,
    val bottomRight: ScreenPoint,
    val bottomLeft: ScreenPoint,
) {
    val corners: List<ScreenPoint> get() = listOf(topLeft, topRight, bottomRight, bottomLeft)

    val averageWidth: Double get() =
        ((topLeft to topRight).step().length + (bottomLeft to bottomRight).step().length) /
            2
    val averageHeight: Double get() =
        ((topLeft to bottomLeft).step().length + (topRight to bottomRight).step().length) /
            2

    val area: Double
        get() = ((topLeft to bottomRight).step() cross (topRight to bottomLeft).step()) / 2

    val isUpright: Boolean
        get() =
            corners.indices.all { index ->
                val before = corners[index]
                val corner = corners[(index + 1) % corners.size]
                val after = corners[(index + 2) % corners.size]
                (before to corner).step() cross (corner to after).step() > 0
            }

    fun map(move: (ScreenPoint) -> ScreenPoint): ScreenQuad =
        ScreenQuad(move(topLeft), move(topRight), move(bottomRight), move(bottomLeft))
}

class Homography private constructor(
    private val cells: List<Double>,
) {
    operator fun get(
        row: Int,
        column: Int,
    ): Double = cells[row * SIZE + column]

    fun map(point: ScreenPoint): ScreenPoint {
        val depth = point.along(2)
        return ScreenPoint((point.along(0) / depth).toFloat(), (point.along(1) / depth).toFloat())
    }

    fun mapInFront(point: ScreenPoint): ScreenPoint? = if (point.along(2) > 0) map(point) else null

    private fun ScreenPoint.along(row: Int) =
        this@Homography[row, 0] * x + this@Homography[row, 1] * y + this@Homography[row, 2]

    fun inverse(): Homography =
        Homography(
            List(SIZE * SIZE) { index ->
                val row = index / SIZE
                val column = index % SIZE
                val (r1, r2) = others(column)
                val (c1, c2) = others(row)
                this[r1, c1] * this[r2, c2] - this[r1, c2] * this[r2, c1]
            },
        )

    private fun others(index: Int): Pair<Int, Int> = (index + 1) % SIZE to (index + 2) % SIZE

    companion object {
        private const val SIZE = 3

        fun between(
            flat: ScreenRect,
            corners: ScreenQuad,
        ): Homography? {
            if (flat.width <= 0 || flat.height <= 0 || !corners.isUpright) return null
            val rightEdge = corners.bottomRight to corners.topRight
            val bottomEdge = corners.bottomRight to corners.bottomLeft
            val topEdge = corners.topRight to corners.topLeft
            val spread = rightEdge.step() cross bottomEdge.step()
            val skew = topEdge.step() - bottomEdge.step()
            val fadeAcross = (skew cross bottomEdge.step()) / spread
            val fadeDown = (rightEdge.step() cross skew) / spread

            fun row(
                across: Double,
                down: Double,
                start: Double,
            ): List<Double> {
                val perX = across / flat.width
                val perY = down / flat.height
                return listOf(perX, perY, start - perX * flat.left - perY * flat.top)
            }

            fun along(axis: (ScreenPoint) -> Float): List<Double> {
                val start = axis(corners.topLeft).toDouble()
                val across = axis(corners.topRight).toDouble()
                val down = axis(corners.bottomLeft).toDouble()
                return row(across - start + fadeAcross * across, down - start + fadeDown * down, start)
            }
            return Homography(along { it.x } + along { it.y } + row(fadeAcross, fadeDown, 1.0))
        }
    }
}

private class Step(
    val x: Double,
    val y: Double,
) {
    operator fun minus(other: Step) = Step(x - other.x, y - other.y)

    val length: Double get() = hypot(x, y)

    infix fun cross(other: Step): Double = x * other.y - y * other.x
}

private fun Pair<ScreenPoint, ScreenPoint>.step() = Step(second.x.toDouble() - first.x, second.y.toDouble() - first.y)
