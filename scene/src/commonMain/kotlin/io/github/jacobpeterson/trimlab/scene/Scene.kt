package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.PhotoLight
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.trim.SectionPoint
import io.github.jacobpeterson.trimlab.scene.handles.Handle

data class Scene(
    val bounds: Rect,
    val elements: List<SceneElement>,
    val handles: List<Handle> = emptyList(),
    val pieces: List<ScenePiece> = emptyList(),
    val openings: List<SceneOpening> = emptyList(),
    internal val overPhoto: List<SceneElement> = emptyList(),
    val photoLight: PhotoLight = PhotoLight.AUTO,
) {
    fun overPhoto(): Scene = copy(elements = overPhoto)

    fun without(layers: Set<LayerId>): Scene =
        copy(
            pieces = pieces.filterNot { it.layer in layers },
            handles = handles.filterNot { it.id.layer in layers },
        )

    fun openingAt(point: Point): OpeningId? = openings.lastOrNull { it.rect.distanceTo(point) == Length.Zero }?.id

    fun isNear(
        layer: LayerId,
        point: Point,
        reach: Length,
    ): Boolean = pieces.any { it.layer == layer && it.rect.distanceTo(point) <= reach }

    fun layerAt(
        point: Point,
        reach: Length = Length.Zero,
    ): LayerId? =
        pieces
            .asReversed()
            .map { it to it.rect.distanceTo(point) }
            .filter { (_, distance) -> distance <= reach }
            .minByOrNull { (_, distance) -> distance }
            ?.first
            ?.layer
}

data class ScenePiece(
    val layer: LayerId,
    val rect: Rect,
    val notches: List<Rect> = emptyList(),
    val area: Rect? = null,
) {
    val outlined: List<Rect> get() = area?.let(::listOf) ?: rect.without(notches)
}

internal fun Rect.without(notches: List<Rect>): List<Rect> =
    notches.fold(listOf(this)) { kept, notch -> kept.flatMap { it.minus(notch) } }

data class SceneOpening(
    val id: OpeningId,
    val rect: Rect,
)

private fun Rect.distanceTo(point: Point): Length =
    maxOf(
        maxOf(left - point.x, point.x - right, Length.Zero),
        maxOf(bottom - point.y, point.y - top, Length.Zero),
    )

data class Point(
    val x: Length,
    val y: Length,
)

enum class Axis {
    HORIZONTAL,
    VERTICAL,
}

sealed interface SceneElement {
    sealed interface Texture : SceneElement

    data class Fill(
        val rect: Rect,
        val color: Rgb,
    ) : SceneElement

    data class Polygon(
        val corners: List<Point>,
        val color: Rgb,
    ) : SceneElement

    data class Shapes(
        val outlines: List<List<Point>>,
        val color: Rgb,
    ) : SceneElement

    data class Inside(
        val outline: List<Point>,
        val paint: List<SceneElement>,
    ) : SceneElement

    data class Glow(
        val centre: Point,
        val reach: Length,
        val color: Rgb,
        val strength: Float,
    ) : Texture

    data class Line(
        val start: Point,
        val end: Point,
        val color: Rgb,
    ) : SceneElement

    data class Shadow(
        val rect: Rect,
        val opacity: Float,
    ) : SceneElement

    data class Light(
        val rect: Rect,
        val brighten: Float,
        val darken: Float,
    ) : SceneElement

    data class Around(
        val holes: List<Rect>,
        val within: Rect,
        val paint: List<SceneElement>,
    ) : SceneElement

    data class Molding(
        val corners: List<Point>,
        val from: Edge,
        val color: Rgb,
        val sheen: Sheen,
        internal val section: List<SectionPoint>,
        val outline: List<Point> = corners,
    ) : SceneElement {
        fun stops(light: LightDirection): List<ShadeStop> = section.shadeStops(from, color, sheen, light)
    }

    data class Grain(
        val corners: List<Point>,
        val along: Axis,
        val color: Rgb,
        internal val seed: Int,
        internal val contrast: Float = 1f,
    ) : Texture {
        private val growth by lazy { Growth(seed) }

        val tone: Float get() = growth.tone * contrast

        val streaks: List<Streak> by lazy { growth.streaks(corners.enclosing(), along) }
    }

    data class Cloud(
        val within: Rect,
    ) : Texture {
        val patches: List<Patch> by lazy { patchesOn(within) }
    }

    data class Print(
        val within: Rect,
        val pattern: WallFinish,
        val ink: Rgb,
    ) : Texture {
        val shapes: List<List<Point>> by lazy { pattern.printOn(within) }
    }

    data class Masonry(
        val within: Rect,
        val material: WallFinish,
        val tint: Rgb,
    ) : Texture {
        val shadeOnDarkPaint: Float get() = 1 - tint.brightness.toFloat()
    }

    data class CastShadow(
        val casters: List<Caster>,
        val depth: Length,
    ) : SceneElement

    data class Floor(
        val left: Length,
        val right: Length,
        val level: Length,
        val seams: List<Length>,
        val back: Rgb,
        val front: Rgb,
        val seam: Rgb,
    ) : SceneElement
}

private fun List<Point>.enclosing(): Rect =
    Rect(left = minOf { it.x }, bottom = minOf { it.y }, right = maxOf { it.x }, top = maxOf { it.y })

data class Caster(
    val outline: Rect,
    val hole: Rect? = null,
    val shape: List<Point>? = null,
)

internal fun List<Point>.caster() = Caster(enclosing(), shape = this)

sealed interface Dimension {
    data object WallWidth : Dimension

    data object WallHeight : Dimension

    data class Of(
        val layer: LayerId,
        val measurement: Measurement,
    ) : Dimension
}
