package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Rgb

data class Scene(
    val bounds: Rect,
    val elements: List<SceneElement>,
    val handles: List<Handle> = emptyList(),
    val pieces: List<ScenePiece> = emptyList(),
) {
    fun layerAt(point: Point, reach: Length = Length.Zero): LayerId? = pieces.asReversed()
        .map { it to it.rect.distanceTo(point) }
        .filter { (_, distance) -> distance <= reach }
        .minByOrNull { (_, distance) -> distance }
        ?.first
        ?.layer
}

data class ScenePiece(val layer: LayerId, val rect: Rect)

private fun Rect.distanceTo(point: Point): Length = maxOf(
    maxOf(left - point.x, point.x - right, Length.Zero),
    maxOf(bottom - point.y, point.y - top, Length.Zero),
)

data class Point(val x: Length, val y: Length)

enum class Axis {
    HORIZONTAL,
    VERTICAL,
}

sealed interface SceneElement {
    data class Fill(val rect: Rect, val color: Rgb) : SceneElement

    data class Bevel(val rect: Rect, val edge: Length, val light: Rgb, val mid: Rgb, val dark: Rgb) : SceneElement {
        val lightBand: Rect get() = rect.copy(bottom = rect.top - edge)

        val midBand: Rect get() = rect.copy(bottom = rect.bottom + edge, top = rect.top - edge)

        val darkBand: Rect get() = rect.copy(top = rect.bottom + edge)
    }

    data class Line(val start: Point, val end: Point, val color: Rgb) : SceneElement

    data class Label(val start: Point, val axis: Axis, val value: Length, val dimension: Dimension) : SceneElement {
        val end: Point get() = when (axis) {
            Axis.HORIZONTAL -> start.copy(x = start.x + value)
            Axis.VERTICAL -> start.copy(y = start.y + value)
        }
    }
}

sealed interface Dimension {
    data object WallWidth : Dimension

    data object WallHeight : Dimension

    data class Of(val layer: LayerId, val measurement: Measurement) : Dimension
}
