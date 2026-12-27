package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.HungSpec
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.Mirror
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.hung
import io.github.jacobpeterson.trimlab.model.trim.scaledBy

fun WallDesign.inPlaceOf(
    before: FurnishingSpec,
    after: FurnishingSpec,
): FurnishingSpec {
    val narrowed = if (after.width > wall.width) after.widenedTo(wall.width) else after
    val most = narrowed.mostWidth(wall.height)
    val fitted = if (most != null && narrowed.height > wall.height) narrowed.widenedTo(most) else narrowed
    val bottom = if (fitted is Vase) before.bottom else before.middle - fitted.height / 2
    return fitted.movedTo(
        left = (before.centre - fitted.width / 2).within(wall.width - fitted.width),
        bottom = bottom.within(wall.height - fitted.height),
    )
}

internal fun WallDesign.placed(art: HungSpec): HungSpec {
    val places = listOfNotNull(aboveTheSupport(art), onOpenWall(art))
    return places.firstOrNull(::isClear) ?: places.firstOrNull() ?: art
}

private fun WallDesign.aboveTheSupport(art: HungSpec): HungSpec? {
    val support = supportFor() ?: return null
    val lowest = support.top + if (art is Mirror) Length.Zero else AboveTheSupport
    val fitted =
        art.hanging.fitting(support.place.width.scaledBy(WIDEST_OVER_SUPPORT), ceiling() - UnderTheCeiling - lowest)
    return art.look.hung(fitted.centredOn(support.place.centre).copy(bottom = lowest))
}

private fun WallDesign.onOpenWall(art: HungSpec): HungSpec? {
    val space =
        freeSpacesBetween(takenSpaces() + furnishings().flatMap { it.spaces }).maxByOrNull { it.width } ?: return null
    val highest = ceiling() - UnderTheCeiling
    val lowest =
        wainscotTop()?.let { it + AboveTheSupport }?.takeIf { highest - it >= LeastForArt } ?: tallestBaseboard()
    val fitted = art.hanging.fitting(space.width - BesideArt * 2, highest - lowest)
    val bottom = (HungSpec.GalleryHeight - fitted.height / 2).coerceIn(lowest, maxOf(lowest, highest - fitted.height))
    return art.look.hung(fitted.centredOn(space.centre).copy(bottom = bottom))
}

internal fun WallDesign.wainscotTop(): Length? {
    val panels = layers.mapNotNull { it.spec as? PanelSpec }.mapNotNull { spanOf(it)?.endInclusive }
    return (panels + listOfNotNull(highestRailTop())).filter { it < ceiling() }.maxOrNull()
}

internal fun WallDesign.placed(sconces: Sconces): Sconces {
    val between = furnishings().filter { it is HungSpec || it is Television }.maxByOrNull { it.width }
    val support = supportFor()
    val centre = between?.centre ?: support?.place?.centre ?: widestSpace()?.centre ?: return sconces
    val middleOfTheRoom = support?.place?.takeIf { it.centre == centre } ?: Space(centre, centre)
    val space = spaceAround(middleOfTheRoom) ?: Space(Length.Zero, wall.width)
    val room = minOf(centre - space.left, space.right - centre) * 2 - BesideSconces * 2
    val fitted = sconces.apart(between, support).let { if (it.width > room) it.widenedTo(room) else it }
    val lowest = support?.let { it.top + AboveTheSupport } ?: Length.Zero
    val highest = maxOf(lowest, ceiling() - UnderTheCeiling - fitted.height)
    val middle = between?.middle ?: sconces.middle
    return fitted.centredOn(centre).copy(bottom = (middle - fitted.height / 2).coerceIn(lowest, highest))
}

private fun Sconces.apart(
    between: FurnishingSpec?,
    support: Support?,
): Sconces {
    val gap = between?.let { it.width + BesideArt * 2 } ?: support?.place?.width?.scaledBy(WIDEST_OVER_SUPPORT)
    return if (isPair && gap != null) copy(gap = gap) else this
}

internal data class Surface(
    val place: Space,
    val top: Length,
    val headroom: Length,
)

internal fun WallDesign.placed(vase: Vase): Vase {
    val floor = widestSpace()?.let { Surface(it, Length.Zero, wall.height) }
    val surfaces = listOfNotNull(mantelShelf(), cabinetTop()) + shelfBoards() + listOfNotNull(floor)
    return surfaces
        .filter { vase.under(it.headroom).vaseHeight >= Vase.LeastHeight }
        .flatMap { surface -> VaseSpots.map { vase.standingOn(surface, it) } }
        .firstOrNull(::isClear)
        ?: vase
}

internal fun WallDesign.mantelShelf(): Surface? {
    val mantel = layers.firstNotNullOfOrNull { it.spec as? Mantel } ?: return null
    val fireplace = openings.firstOrNull { it.kind == OpeningKind.FIREPLACE } ?: return null
    val top = fireplace.top + mantel.height
    return Surface(trimmed(fireplace), top, ceiling() - top)
}

internal fun WallDesign.cabinetTop(): Surface? =
    layers
        .mapNotNull { it.spec as? BuiltIn }
        .filter { !it.hasShelves }
        .maxByOrNull { it.width }
        ?.let { Surface(it.space, it.top, ceiling() - it.top) }

internal fun WallDesign.shelfBoards(): List<Surface> =
    layers.mapNotNull { it.spec as? Shelves }.flatMap { shelves ->
        shelves.undersides.mapIndexed { board, underside ->
            val top = underside + shelves.thickness
            val headroom = if (board == shelves.count - 1) ceiling() - top else shelves.gap
            Surface(Space(shelves.left, shelves.right), top, headroom)
        }
    }

internal fun Vase.standingOn(
    surface: Surface,
    along: Double,
): Vase {
    val fitted = under(surface.headroom)
    val reach = surface.place.width - fitted.vaseWidth
    val centre = surface.place.left + fitted.vaseWidth / 2 + reach.scaledBy(along)
    return fitted.centredOn(centre).copy(bottom = surface.top)
}

internal fun WallDesign.isClear(spec: FurnishingSpec): Boolean =
    spec.left >= Length.Zero && spec.right <= wall.width &&
        furnishings().none { other ->
            spec.stemsCross(other) || other.stemsCross(spec) ||
                (spec.bottom < other.solidTop && other.bottom < spec.solidTop && spec.spaces.meet(other.spaces))
        }

private fun FurnishingSpec.stemsCross(other: FurnishingSpec): Boolean =
    this is Vase && other is Sconces &&
        bottom < other.top && other.bottom < top && listOf(Space(left, right)).meet(other.spaces)

private fun List<Space>.meet(others: List<Space>): Boolean =
    any { mine -> others.any { mine.left < it.right && it.left < mine.right } }

internal val FurnishingSpec.solidTop: Length get() = if (this is Vase) vaseTop else top

private fun Length.within(most: Length): Length = coerceIn(Length.Zero, maxOf(Length.Zero, most))

private val VaseSpots = listOf(0.95, 0.05, 0.5, 0.75, 0.25)
private val BesideArt = Length.inches(7)
private val BesideSconces = Length.inches(2)
private val LeastForArt = Length.inches(16)
private const val WIDEST_OVER_SUPPORT = 0.7
