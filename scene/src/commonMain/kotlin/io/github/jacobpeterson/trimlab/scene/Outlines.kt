package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToLong
import kotlin.math.sin

internal data class Spot(
    val x: Double,
    val y: Double,
) {
    operator fun plus(other: Spot) = Spot(x + other.x, y + other.y)

    operator fun minus(other: Spot) = Spot(x - other.x, y - other.y)

    operator fun times(by: Double) = Spot(x * by, y * by)

    val mirrored: Spot get() = Spot(-x, y)

    fun turned(angle: Double) = Spot(x * cos(angle) - y * sin(angle), x * sin(angle) + y * cos(angle))
}

internal fun Rect.at(spot: Spot): Point = Point(left + width.shareOf(spot.x), bottom + height.shareOf(spot.y))

internal fun Rect.at(spots: List<Spot>): List<Point> = spots.map(::at)

internal fun Point.offset(
    spot: Spot,
    unit: Length,
): Point = Point(x + unit.shareOf(spot.x), y + unit.shareOf(spot.y))

internal fun Length.shareOf(part: Double): Length = Length((ticks * part).roundToLong())

internal fun Point.disc(
    across: Length,
    up: Length = across,
): List<Point> = ellipse().map { Point(x + across.shareOf(it.x), y + up.shareOf(it.y)) }

internal fun Rect.ellipse(): List<Point> = middle.disc(width / 2, height / 2)

internal fun Rect.arch(): List<Point> {
    val radius = minOf(width / 2, height)
    val shoulders = Point(left + width / 2, top - radius)
    val curve =
        List(CORNERS_OF_A_DISC / 2 + 1) { step ->
            val angle = 2 * PI * step / CORNERS_OF_A_DISC
            Point(shoulders.x + (width / 2).shareOf(cos(angle)), shoulders.y + radius.shareOf(sin(angle)))
        }
    return listOf(Point(left, bottom), Point(right, bottom)) + curve
}

private fun ellipse(): List<Spot> =
    List(CORNERS_OF_A_DISC) { corner ->
        val angle = 2 * PI * corner / CORNERS_OF_A_DISC
        Spot(cos(angle), sin(angle))
    }

internal fun List<Spot>.smoothed(closed: Boolean = false): List<Spot> {
    val ring = if (closed) size else size - 1

    fun spot(index: Int) = if (closed) this[index.mod(size)] else this[index.coerceIn(indices)]
    val curve =
        List(ring) { index ->
            List(STEPS_PER_CURVE) { step ->
                curveThrough(List(CURVE_SPOTS) { spot(index - 1 + it) }, step.toDouble() / STEPS_PER_CURVE)
            }
        }.flatten()
    return if (closed) curve else curve + last()
}

private fun curveThrough(
    spots: List<Spot>,
    t: Double,
): Spot {
    val (before, from, to) = spots
    val after = spots.last()
    val leaving = (to - before) * HALF
    val arriving = (after - from) * HALF
    val step = to - from
    val twist = leaving + arriving - step * 2.0
    val bend = step - leaving - twist
    return from + (leaving + (bend + twist * t) * t) * t
}

internal fun List<Spot>.stroked(
    from: Double,
    to: Double = from,
): List<Spot> {
    val sides =
        mapIndexed { index, spot ->
            val along = this[(index + 1).coerceAtMost(lastIndex)] - this[(index - 1).coerceAtLeast(0)]
            val length = hypot(along.x, along.y).coerceAtLeast(SMALLEST)
            val half = (from + (to - from) * index / lastIndex.coerceAtLeast(1)) / 2
            spot to Spot(-along.y, along.x) * (half / length)
        }
    return sides.map { (spot, out) -> spot + out } + sides.asReversed().map { (spot, out) -> spot - out }
}

internal fun leaf(
    base: Spot,
    angle: Double,
    length: Double,
    breadth: Double,
): List<Spot> = LeafEdge.map { (along, out) -> base + Spot(along * length, out * breadth).turned(angle) }

private val LeafSide = listOf(0.0 to 0.0, 0.15 to 0.3, 0.35 to 0.5, 0.6 to 0.42, 0.85 to 0.16)
private val LeafEdge = LeafSide + (1.0 to 0.0) + LeafSide.drop(1).asReversed().map { (along, out) -> along to -out }
private const val CORNERS_OF_A_DISC = 48
private const val STEPS_PER_CURVE = 8
private const val CURVE_SPOTS = 4
private const val HALF = 0.5
private const val SMALLEST = 1e-9
