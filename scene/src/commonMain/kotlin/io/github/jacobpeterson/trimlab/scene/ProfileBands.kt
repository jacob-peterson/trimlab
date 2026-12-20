package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.SectionPoint
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.roundToLong

internal enum class Edge {
    TOP,
    BOTTOM,
    LEFT,
    RIGHT,
}

internal fun Profile.bands(
    rect: Rect,
    from: Edge,
    color: Rgb,
    sheen: Sheen = Sheen.SEMI_GLOSS,
): List<Fill> = crossSection.bands(rect, from, color, sheen)

internal fun List<SectionPoint>.bands(
    rect: Rect,
    from: Edge,
    color: Rgb,
    sheen: Sheen = Sheen.SEMI_GLOSS,
): List<Fill> {
    val span = if (from == Edge.TOP || from == Edge.BOTTOM) rect.height else rect.width
    val bands =
        this
            .zipWithNext {
                a,
                b,
                ->
                Fill(rect.slice(from, span * a.across, span * b.across), color.lit(a, b, from, sheen))
            }.filterNot { it.rect.isEmpty }
            .fold(emptyList<Fill>()) { merged, band ->
                val last = merged.lastOrNull()
                if (last?.color ==
                    band.color
                ) {
                    merged.dropLast(1) + Fill(last.rect.joinedWith(band.rect), band.color)
                } else {
                    merged + band
                }
            }
    return bands.ifEmpty { listOf(Fill(rect, color)) }
}

private operator fun Length.times(share: Double): Length = Length((ticks * share).roundToLong())

private fun Rect.slice(
    from: Edge,
    start: Length,
    end: Length,
): Rect =
    when (from) {
        Edge.TOP -> copy(bottom = top - end, top = top - start)
        Edge.BOTTOM -> copy(bottom = bottom + start, top = bottom + end)
        Edge.LEFT -> copy(left = left + start, right = left + end)
        Edge.RIGHT -> copy(left = right - end, right = right - start)
    }

private fun Rect.joinedWith(other: Rect): Rect =
    Rect(minOf(left, other.left), minOf(bottom, other.bottom), maxOf(right, other.right), maxOf(top, other.top))

private fun Rgb.lit(
    a: SectionPoint,
    b: SectionPoint,
    from: Edge,
    sheen: Sheen,
): Rgb {
    val rise = b.depth - a.depth
    val out = b.across - a.across
    val up =
        when (from) {
            Edge.TOP -> rise
            Edge.BOTTOM -> -rise
            Edge.LEFT, Edge.RIGHT -> 0.0
        }
    val brightness = (up * LIGHT_UP + out * LIGHT_OUT) / hypot(rise, out) / LIGHT_OUT
    return if (brightness >= 1) {
        brightened(((brightness - 1) * HIGHLIGHT_GAIN * sheen.shine).roundToInt().coerceAtMost(MOST_HIGHLIGHT))
    } else {
        toward(Black, ((1 - brightness) * SHADOW_GAIN).roundToInt().coerceAtMost(MOST_SHADOW))
    }
}

private const val LIGHT_UP = 0.64
private const val LIGHT_OUT = 0.768
private const val HIGHLIGHT_GAIN = 35
private const val SHADOW_GAIN = 40
internal const val MOST_HIGHLIGHT = 30
internal const val MOST_SHADOW = 60

internal val Sheen.shine: Double
    get() =
        when (this) {
            Sheen.FLAT -> 0.5
            Sheen.EGGSHELL -> 1.0
            Sheen.SATIN -> 1.5
            Sheen.SEMI_GLOSS -> 2.0
        }
