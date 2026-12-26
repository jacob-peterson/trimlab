package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.layout.Piece
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.scene.SceneElement.Around
import io.github.jacobpeterson.trimlab.scene.SceneElement.CastShadow

internal val FurnishingParts =
    setOf(Part.TELEVISION, Part.SPEAKER, Part.SOUNDBAR, Part.ART, Part.SCONCE, Part.VASE)

internal fun List<Piece>.standing(
    wall: Rect,
    shapes: (Piece) -> List<SceneElement>,
): List<SceneElement> =
    groupBy { it.layer.id }
        .values
        .flatMap { pieces ->
            val first = pieces.first()
            val shadow = CastShadow(pieces.flatMap { it.furnishingCasters }, first.furnishingDepth)
            val lands = if (first.part == Part.VASE) wall.copy(bottom = first.uncut.bottom) else wall
            listOf(Around(emptyList(), lands, listOf(shadow))) + pieces.flatMap(shapes)
        }.let { drawn -> if (drawn.isEmpty()) drawn else listOf(Around(emptyList(), wall, drawn)) }

internal fun Piece.furnishing(paint: Rgb): List<SceneElement> {
    val shapes =
        when (part) {
            Part.TELEVISION -> television(paint)
            Part.SOUNDBAR -> soundbar(paint)
            Part.SPEAKER -> speaker(paint)
            Part.ART -> art(paint)
            Part.SCONCE -> sconce(paint)
            else -> vase(paint)
        }
    return if (uncut == bounds) shapes else listOf(Around(emptyList(), bounds, shapes))
}

private val Piece.furnishingCasters: List<Caster>
    get() =
        when (part) {
            Part.ART -> artCasters()
            Part.SCONCE -> sconceCasters()
            Part.VASE -> vaseCasters()
            else -> listOf(Caster(bounds))
        }

private val Piece.furnishingDepth: Length
    get() =
        when (part) {
            Part.TELEVISION -> TelevisionDepth
            Part.SOUNDBAR -> SoundbarDepth
            Part.SPEAKER -> SpeakerDepth
            Part.ART -> ArtDepth
            Part.SCONCE -> SconceDepth
            else -> VaseDepth
        }

private val ArtDepth = Length.inches(1)
private val SconceDepth = Length.inches(1, 1, 2)
private val VaseDepth = Length.inches(2)
