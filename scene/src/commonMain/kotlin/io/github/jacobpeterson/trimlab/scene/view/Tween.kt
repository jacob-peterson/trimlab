package io.github.jacobpeterson.trimlab.scene.view

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.scene.Caster
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.SceneElement
import io.github.jacobpeterson.trimlab.scene.between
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
): List<SceneElement>? =
    if (size == to.size) zip(to) { a, b -> if (a == b) b else a.between(b, t) ?: return null } else null

fun Rect.between(
    to: Rect,
    t: Float,
): Rect =
    Rect(left.between(to.left, t), bottom.between(to.bottom, t), right.between(to.right, t), top.between(to.top, t))

private fun SceneElement.paintBetween(
    to: SceneElement,
    t: Float,
): SceneElement? =
    when {
        this is SceneElement.Around && to is SceneElement.Around -> {
            between(to, t)
        }

        this is SceneElement.Molding && to is SceneElement.Molding -> {
            to.copy(
                corners = corners.zip(to.corners) { a, b -> a.between(b, t) },
                color = color.between(to.color, t),
            )
        }

        this is SceneElement.Texture && to is SceneElement.Texture -> {
            textureBetween(to, t)
        }

        this is SceneElement.CastShadow && to is SceneElement.CastShadow -> {
            between(to, t)
        }

        else -> {
            null
        }
    }

private fun SceneElement.Texture.textureBetween(
    to: SceneElement.Texture,
    t: Float,
): SceneElement? =
    when {
        this is SceneElement.Grain && to is SceneElement.Grain -> {
            to.copy(corners = corners.zip(to.corners) { a, b -> a.between(b, t) }, color = color.between(to.color, t))
        }

        this is SceneElement.Cloud && to is SceneElement.Cloud -> {
            to.copy(within = within.between(to.within, t))
        }

        this is SceneElement.Print && to is SceneElement.Print -> {
            to.copy(within = within.between(to.within, t), ink = ink.between(to.ink, t))
        }

        this is SceneElement.Masonry && to is SceneElement.Masonry -> {
            to.copy(within = within.between(to.within, t), tint = tint.between(to.tint, t))
        }

        else -> {
            null
        }
    }

private fun SceneElement.Around.between(
    to: SceneElement.Around,
    t: Float,
): SceneElement.Around? {
    if (holes.size != to.holes.size) return null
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

private fun SceneElement.CastShadow.between(
    to: SceneElement.CastShadow,
    t: Float,
): SceneElement.CastShadow? =
    if (casters.size == to.casters.size) {
        to.copy(
            casters =
                casters.zip(to.casters) { from, next ->
                    Caster(
                        from.outline.between(next.outline, t),
                        next.hole?.let { from.hole?.between(it, t) ?: it },
                    )
                },
        )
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
