package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.DesignProblem.Side
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.Mantel

fun WallDesign.fitted(builtIn: BuiltIn): BuiltIn = builtIn.under(ceiling())

internal fun WallDesign.placed(builtIn: BuiltIn): BuiltIn {
    val space = freeSpaces().maxByOrNull { it.width }?.takeIf { it.width >= NarrowestAlcove } ?: return builtIn
    val fitted = if (space.width <= WidestAlcove) builtIn.filling(space.width) else builtIn
    return fitted.copy(left = space.left + (space.width - fitted.width) / 2)
}

internal fun WallDesign.builtIns(): List<BuiltIn> = layers.mapNotNull { it.spec as? BuiltIn }

internal fun WallDesign.misplacedBuiltIns(): List<DesignProblem> =
    layers.flatMap { layer ->
        val builtIn = (layer.spec as? BuiltIn)?.let(::fitted) ?: return@flatMap emptyList()
        val beyond = builtIn.right - wall.width
        listOfNotNull(
            DesignProblem.LayerOutOfBounds(layer.id, Side.RIGHT, beyond).takeIf { beyond > Length.Zero },
        ) + openings.filter { builtIn.covers(it) }.map { DesignProblem.LayerCrossesOpening(layer.id, it.id) }
    }

private fun BuiltIn.covers(opening: Opening): Boolean =
    left < opening.right && opening.left < right && opening.bottom < top

internal data class Space(
    val left: Length,
    val right: Length,
) {
    val width: Length get() = right - left

    val centre: Length get() = left + width / 2
}

private fun WallDesign.freeSpaces(): List<Space> = freeSpacesBetween(takenSpaces())

internal fun WallDesign.takenSpaces(): List<Space> =
    openings.filter { it.kind != OpeningKind.OUTLET }.map { trimmed(it) } + builtIns().map { it.space }

internal fun WallDesign.freeSpacesBetween(taken: List<Space>): List<Space> {
    val sorted = taken.sortedBy { it.left }
    val starts = sorted.runningFold(Length.Zero) { start, space -> maxOf(start, space.right) }
    val ends = sorted.map { it.left } + wall.width
    return starts.zip(ends) { start, end -> Space(start, minOf(end, wall.width)) }.filter { it.width > Length.Zero }
}

internal val BuiltIn.space: Space get() = Space(left, right)

internal fun WallDesign.trimmed(opening: Opening): Space {
    val reaches =
        layers.mapNotNull { layer ->
            when (val spec = layer.spec) {
                is Mantel -> spec.reach.takeIf { opening.kind == OpeningKind.FIREPLACE }
                is Casing -> spec.width.takeIf { opening.kind in Casing.Cased }
                else -> null
            }
        }
    val reach = reaches.maxOrNull() ?: Length.Zero
    return Space(opening.left - reach, opening.right + reach)
}

private val NarrowestAlcove = Length.inches(12)
private val WidestAlcove = Length.inches(96)
