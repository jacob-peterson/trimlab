package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.trim.SectionPoint
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class Edge {
    TOP,
    BOTTOM,
    LEFT,
    RIGHT,
}

data class ShadeStop(
    val across: Float,
    val color: Rgb,
)

internal fun List<SectionPoint>.shadeStops(
    from: Edge,
    color: Rgb,
    sheen: Sheen,
    light: LightDirection,
): List<ShadeStop> =
    zipWithNext().filter { (a, b) -> b.across > a.across }.flatMap { (a, b) ->
        val shaded = color.facing(light, from, b.depth - a.depth, b.across - a.across, sheen)
        val crease = minOf((b.across - a.across) * MOST_CREASE, CREASE)
        listOf(a.across + crease, b.across - crease).map { ShadeStop(it.toFloat(), shaded) }
    }

internal fun List<SectionPoint>.withEasedEdges(width: Length): List<SectionPoint> {
    if (width <= Length.Zero) return this
    val eased = minOf(EasedEdge.ticks.toDouble() / width.ticks, MOST_EASED)
    val face = filter { it.across > eased && it.across < 1 - eased }
    return listOf(SectionPoint(0.0, 0.0), SectionPoint(eased, depthAt(eased))) +
        face +
        listOf(SectionPoint(1 - eased, depthAt(1 - eased)), SectionPoint(1.0, 0.0))
}

private fun List<SectionPoint>.depthAt(across: Double): Double =
    zipWithNext()
        .firstOrNull { (a, b) -> b.across > a.across && across in a.across..b.across }
        ?.let { (a, b) -> a.depth + (b.depth - a.depth) * (across - a.across) / (b.across - a.across) }
        ?: 0.0

private fun Rgb.facing(
    light: LightDirection,
    from: Edge,
    rise: Double,
    out: Double,
    sheen: Sheen,
): Rgb {
    val towardLight =
        when (from) {
            Edge.TOP -> light.fromAbove
            Edge.BOTTOM -> -light.fromAbove
            Edge.LEFT -> -light.fromRight
            Edge.RIGHT -> light.fromRight
        }
    val brightness = (rise * towardLight + out * light.outOfWall) / hypot(rise, out) / light.outOfWall
    val change = brightness - 1
    return if (change >= 0) {
        brightened((change * HIGHLIGHT * sheen.shine).roundToInt().coerceAtMost(MOST_HIGHLIGHT))
    } else {
        toward(Black, (-change * SHADE).roundToInt().coerceAtMost(MOST_SHADOW))
    }
}

private const val CREASE = 0.015
private const val MOST_CREASE = 0.25
private const val MOST_EASED = 0.12
private val EasedEdge = Length.inches(0, 1, 8)
private const val HIGHLIGHT = 35
private const val SHADE = 40
