package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.DesignProblem.Side
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.HungSpec
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.centredOn

fun WallDesign.settled(
    before: TrimSpec,
    after: TrimSpec,
): TrimSpec =
    when {
        before is Speakers && after is Speakers && before.style != after.style -> arranged(after)
        before is FurnishingSpec && after is FurnishingSpec -> inPlaceOf(before, after)
        else -> after
    }

fun WallDesign.arranged(speakers: Speakers): Speakers {
    val television = layers.firstNotNullOfOrNull { it.spec as? Television }
    val base = Speakers.forWall(wall, speakers.style)
    if (television == null) return base
    val room = minOf(television.centre, wall.width - television.centre) * 2
    val arranged =
        when (speakers.style) {
            SpeakerStyle.SOUNDBAR -> {
                base
                    .widenedTo(minOf(base.width, television.width))
                    .copy(bottom = maxOf(television.bottom - SoundbarDrop - base.height, Length.Zero))
            }

            SpeakerStyle.BOOKSHELF -> {
                base
                    .widenedTo(minOf(television.width + (BesideTheScreen + base.speakerWidth) * 2, room))
                    .copy(bottom = maxOf(television.middle - base.height / 2, Length.Zero))
            }

            SpeakerStyle.TOWERS -> {
                val between = widthBelow(television)
                base.widenedTo(minOf(between + (BesideTheScreen + base.speakerWidth) * 2, room))
            }
        }
    return arranged.movedTo(left = television.centre - arranged.width / 2)
}

internal fun WallDesign.placed(television: Television): Television {
    val support = supportFor()
    val space = support?.let { spaceAround(it.place) } ?: widestSpace() ?: return television
    val lowest = support?.let { it.top + AboveTheSupport } ?: tallestBaseboard()
    val centre = support?.place?.centre ?: space.centre
    val room = minOf(centre - space.left, space.right - centre) * 2
    val highest = maxOf(lowest, ceiling() - UnderTheCeiling)
    return Television.fitting(room - BesideTheScreen, lowest..highest).centredOn(centre)
}

internal fun WallDesign.furnishings(): List<FurnishingSpec> = layers.mapNotNull { it.spec as? FurnishingSpec }

internal val FurnishingSpec.spaces: List<Space>
    get() =
        when (this) {
            is Television -> listOf(Space(left, right))
            is Speakers -> lefts.map { Space(it, it + speakerWidth) }
            is HungSpec -> listOf(Space(left, right))
            is Sconces -> lefts.map { Space(it, it + fixtureWidth) }
            is Vase -> listOf(Space(centre - vaseWidth / 2, centre + vaseWidth / 2))
        }

internal fun WallDesign.misplacedFurnishings(): List<DesignProblem> =
    layers.flatMap { layer ->
        val furnishing = layer.spec as? FurnishingSpec ?: return@flatMap emptyList()
        val above = furnishing.top - wall.height
        val beyond = furnishing.right - wall.width
        listOfNotNull(
            DesignProblem.LayerOutOfBounds(layer.id, Side.TOP, above).takeIf { above > Length.Zero },
            DesignProblem.LayerOutOfBounds(layer.id, Side.RIGHT, beyond).takeIf { beyond > Length.Zero },
        ) +
            openings
                .filter { it.kind != OpeningKind.OUTLET && furnishing.covers(it) }
                .map { DesignProblem.LayerCrossesOpening(layer.id, it.id) }
    }

private fun FurnishingSpec.covers(opening: Opening): Boolean =
    bottom < opening.top && opening.bottom < top &&
        spaces.any { it.left < opening.right && opening.left < it.right }

internal data class Support(
    val place: Space,
    val top: Length,
)

internal fun WallDesign.supportFor(): Support? {
    val fireplace =
        openings.firstOrNull { it.kind == OpeningKind.FIREPLACE }?.let { opening ->
            val mantel = layers.mapNotNull { (it.spec as? Mantel)?.height }.maxOrNull() ?: Length.Zero
            Support(trimmed(opening), opening.top + mantel)
        }
    val cabinets = builtIns().filter { !it.hasShelves }.maxByOrNull { it.width }
    val support = fireplace ?: cabinets?.let { Support(it.space, it.top) }
    return support?.takeIf { ceiling() - it.top >= LeastHeadroom }
}

internal fun WallDesign.spaceAround(place: Space): Space? {
    val taken = takenSpaces().filter { it != place }
    return freeSpacesBetween(taken).firstOrNull { it.left <= place.centre && place.centre <= it.right }
}

internal fun WallDesign.widestSpace(): Space? = freeSpacesBetween(takenSpaces()).maxByOrNull { it.width }

private fun WallDesign.widthBelow(television: Television): Length {
    val below =
        openings.filter { it.kind == OpeningKind.FIREPLACE }.map { trimmed(it) } +
            builtIns().filter { !it.hasShelves }.map { it.space }
    val reaches =
        below
            .filter { it.left < television.right && television.left < it.right }
            .flatMap { listOf(television.centre - it.left, it.right - television.centre) }
    return maxOf(television.width, (reaches.maxOrNull() ?: Length.Zero) * 2)
}

private val SoundbarDrop = Length.inches(2)
private val BesideTheScreen = Length.inches(6)
internal val AboveTheSupport = Length.inches(6)
internal val UnderTheCeiling = Length.inches(3)
private val LeastHeadroom = Length.inches(24)
