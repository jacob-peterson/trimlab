package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb

/**
 * A display list in wall coordinates. Elements are drawn in order, so later
 * ones paint over earlier ones, and the [handles] sit on top of them all.
 */
data class Scene(val bounds: Rect, val elements: List<SceneElement>, val handles: List<Handle> = emptyList())

data class Point(val x: Length, val y: Length)

enum class Axis {
    HORIZONTAL,
    VERTICAL,
}

sealed interface SceneElement {
    data class Fill(val rect: Rect, val color: Rgb) : SceneElement

    /**
     * Horizontal molding drawn as three bands so it looks raised: a [light] band
     * [edge] deep along the top, a [dark] one along the bottom and [mid] between.
     */
    data class Bevel(val rect: Rect, val edge: Length, val light: Rgb, val mid: Rgb, val dark: Rgb) : SceneElement {
        val lightBand: Rect get() = rect.copy(bottom = rect.top - edge)

        val midBand: Rect get() = rect.copy(bottom = rect.bottom + edge, top = rect.top - edge)

        val darkBand: Rect get() = rect.copy(top = rect.bottom + edge)
    }

    /** A dimension that runs [value] from [start] along [axis]. */
    data class Label(val start: Point, val axis: Axis, val value: Length) : SceneElement {
        val end: Point get() = when (axis) {
            Axis.HORIZONTAL -> start.copy(x = start.x + value)
            Axis.VERTICAL -> start.copy(y = start.y + value)
        }
    }
}
