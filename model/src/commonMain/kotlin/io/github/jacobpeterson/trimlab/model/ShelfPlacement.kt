package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.DesignProblem.Side
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.Shelves

internal fun WallDesign.placed(shelves: Shelves): Shelves {
    val others = layers.mapNotNull { it.spec as? Shelves }

    fun Shelves.isClear() =
        openings.none { filled().crosses(it) } && others.none { overlaps(it) } &&
            builtIns().none { overlaps(it) } && furnishings().none { overlaps(it) }
    val lefts = generateSequence(Length.Zero) { it + PlacementStep }.takeWhile { it + shelves.width <= wall.width }
    return (sequenceOf(shelves) + lefts.map { shelves.copy(left = it) }).firstOrNull { it.isClear() } ?: shelves
}

internal fun WallDesign.misplacedShelves(): List<DesignProblem> =
    layers.flatMap { layer ->
        val shelves = layer.spec as? Shelves ?: return@flatMap emptyList()
        val above = shelves.top - wall.height
        val beyond = shelves.right - wall.width
        listOfNotNull(
            DesignProblem.LayerOutOfBounds(layer.id, Side.TOP, above).takeIf { above > Length.Zero },
            DesignProblem.LayerOutOfBounds(layer.id, Side.RIGHT, beyond).takeIf { beyond > Length.Zero },
        ) + openings.filter { shelves.crosses(it) }.map { DesignProblem.LayerCrossesOpening(layer.id, it.id) }
    }

private fun Shelves.filled() = copy(count = 1, thickness = height)

private fun Shelves.crosses(opening: Opening): Boolean =
    left < opening.right && opening.left < right &&
        undersides.any { it < opening.top && opening.bottom < it + thickness }

private fun Shelves.overlaps(builtIn: BuiltIn): Boolean =
    left < builtIn.right && builtIn.left < right && bottom < builtIn.top

private fun Shelves.overlaps(furnishing: FurnishingSpec): Boolean =
    bottom < furnishing.top && furnishing.bottom < top && furnishing.spaces.any { left < it.right && it.left < right }

private fun Shelves.overlaps(other: Shelves): Boolean =
    left < other.right && other.left < right && bottom < other.top && other.bottom < top
