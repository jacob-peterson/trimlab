package io.github.jacobpeterson.trimlab.scene.view

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.SceneElement
import kotlin.math.roundToInt
import kotlin.math.roundToLong

fun Scene.between(
    to: Scene,
    t: Float,
): Scene? {
    val starts = handles.associate { it.id to it.at }
    return to.copy(
        bounds = bounds.between(to.bounds, t),
        elements = elements.between(to.elements, t) ?: return null,
        overPhoto = overPhoto.between(to.overPhoto, t) ?: to.overPhoto,
        handles =
            to.handles.map { handle ->
                starts[handle.id]?.let { handle.copy(at = it.between(handle.at, t)) }
                    ?: handle
            },
    )
}

private fun List<SceneElement>.between(
    to: List<SceneElement>,
    t: Float,
): List<SceneElement>? = if (size == to.size) zip(to) { a, b -> a.between(b, t) ?: return null } else null

fun Rect.between(
    to: Rect,
    t: Float,
): Rect =
    Rect(left.between(to.left, t), bottom.between(to.bottom, t), right.between(to.right, t), top.between(to.top, t))

private fun SceneElement.paintBetween(
    to: SceneElement,
    t: Float,
): SceneElement? {
    if (this !is SceneElement.Around || to !is SceneElement.Around || holes.size != to.holes.size) return null
    return SceneElement.Around(
        holes.zip(to.holes) { from, next -> from.between(next, t) },
        within.between(to.within, t),
        paint.between(to.paint, t) ?: return null,
    )
}

private fun SceneElement.between(
    to: SceneElement,
    t: Float,
): SceneElement? =
    when {
        this is SceneElement.Fill && to is SceneElement.Fill -> {
            SceneElement.Fill(rect.between(to.rect, t), color.between(to.color, t))
        }

        this is SceneElement.Polygon && to is SceneElement.Polygon -> {
            between(to, t)
        }

        this is SceneElement.Line && to is SceneElement.Line -> {
            SceneElement.Line(start.between(to.start, t), end.between(to.end, t), color.between(to.color, t))
        }

        this is SceneElement.Shadow && to is SceneElement.Shadow -> {
            SceneElement.Shadow(
                rect.between(to.rect, t),
                opacity + (to.opacity - opacity) * t,
            )
        }

        this is SceneElement.Light && to is SceneElement.Light -> {
            SceneElement.Light(
                rect.between(to.rect, t),
                brighten + (to.brighten - brighten) * t,
                darken + (to.darken - darken) * t,
            )
        }

        this is SceneElement.Floor && to is SceneElement.Floor -> {
            to.copy(
                left = left.between(to.left, t),
                right = right.between(to.right, t),
                level = level.between(to.level, t),
            )
        }

        else -> {
            paintBetween(to, t)
        }
    }

private fun SceneElement.Polygon.between(
    to: SceneElement.Polygon,
    t: Float,
): SceneElement.Polygon? =
    if (corners.size == to.corners.size) {
        SceneElement.Polygon(corners.zip(to.corners) { a, b -> a.between(b, t) }, color.between(to.color, t))
    } else {
        null
    }

private fun Point.between(
    to: Point,
    t: Float,
): Point = Point(x.between(to.x, t), y.between(to.y, t))

private fun Length.between(
    to: Length,
    t: Float,
): Length = Length(ticks + ((to.ticks - ticks) * t.toDouble()).roundToLong())

private fun Rgb.between(
    to: Rgb,
    t: Float,
): Rgb {
    fun channel(shift: Int): Int {
        val from = (hex shr shift) and 0xFF
        val target = (to.hex shr shift) and 0xFF
        return from + ((target - from) * t).roundToInt()
    }
    return Rgb((channel(16) shl 16) or (channel(8) shl 8) or channel(0))
}
