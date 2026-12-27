package io.github.jacobpeterson.trimlab.model.style

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.Surface
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.cabinetTop
import io.github.jacobpeterson.trimlab.model.ceiling
import io.github.jacobpeterson.trimlab.model.freeSpacesBetween
import io.github.jacobpeterson.trimlab.model.freshLayerId
import io.github.jacobpeterson.trimlab.model.isClear
import io.github.jacobpeterson.trimlab.model.mantelShelf
import io.github.jacobpeterson.trimlab.model.shelfBoards
import io.github.jacobpeterson.trimlab.model.spaces
import io.github.jacobpeterson.trimlab.model.standingOn
import io.github.jacobpeterson.trimlab.model.takenSpaces
import io.github.jacobpeterson.trimlab.model.trim.ArtArrangement
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.HungLook
import io.github.jacobpeterson.trimlab.model.trim.HungSpec
import io.github.jacobpeterson.trimlab.model.trim.SconceStyle
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.VaseStems
import io.github.jacobpeterson.trimlab.model.trim.hung
import io.github.jacobpeterson.trimlab.model.wainscotTop
import io.github.jacobpeterson.trimlab.model.widestSpace

internal fun WallDesign.withLowCabinets(finish: Finish): WallDesign {
    val usual = BuiltIn.forWall(wall).withStyle(BuiltInStyle.CABINETS)
    return with(usual.filling(maxOf(usual.width, wall.width.share(CABINET_SHARE))), finish)
}

internal fun WallDesign.withArt(
    look: HungLook,
    finish: Finish,
    arrangement: ArtArrangement = ArtArrangement.SINGLE,
): WallDesign {
    val hung = with(look.hung(arrangement), finish)
    val isTooSmall =
        hung.layers.any { layer ->
            (layer.spec as? HungSpec)?.let { it.frameHeight < SmallestArt } == true
        }
    return if (isTooSmall) this else hung
}

internal fun WallDesign.withSconces(
    style: SconceStyle,
    finish: Finish,
): WallDesign = with(Sconces.of(style), finish)

internal fun WallDesign.withVaseOnTheMantel(
    vase: Vase,
    finish: Finish,
    along: Double,
): WallDesign = withVaseOn(mantelShelf(), vase, finish, along)

internal fun WallDesign.withVaseOnTheCabinets(
    vase: Vase,
    finish: Finish,
    along: Double,
): WallDesign = withVaseOn(cabinetTop(), vase, finish, along)

internal fun WallDesign.withVaseOnTheFloor(
    vase: Vase,
    finish: Finish,
): WallDesign {
    val floor = widestSpace()?.takeIf { it.width >= vase.width } ?: return this
    return withVaseOn(Surface(floor, Length.Zero, ceiling()), vase, finish, IN_THE_MIDDLE)
}

internal fun WallDesign.withPotteryOnTheRail(pots: List<Pair<Vase, Finish>>): WallDesign {
    val rail = wainscotTop() ?: return this
    val spaces = freeSpacesBetween(takenSpaces()).filter { it.width >= RoomForFurniture }
    val shelf = spaces.maxByOrNull { it.width }?.let { Surface(it, rail, ceiling() - rail) }
    return pots.foldIndexed(this) { index, design, (pot, finish) ->
        design.withVaseOn(shelf, pot, finish, POTTERY_START + POTTERY_STEP * index)
    }
}

internal fun WallDesign.withVasesOnTheShelves(vararg vases: Pair<Vase, Finish>): WallDesign =
    shelfBoards().zip(vases.toList()).foldIndexed(this) { index, design, (board, vase) ->
        design.withVaseOn(board, vase.first, vase.second, if (index % 2 == 0) ON_THE_RIGHT else ON_THE_LEFT)
    }

private fun WallDesign.withVaseOn(
    surface: Surface?,
    vase: Vase,
    finish: Finish,
    along: Double,
): WallDesign {
    if (surface == null) return this
    val standing =
        listOf(vase, vase.copy(stems = VaseStems.NONE))
            .map { it.standingOn(surface, along).heldInside(wall) }
            .firstOrNull { it.vaseHeight >= Vase.LeastHeight && isClear(it) }
            ?: return this
    val layer = TrimLayer(freshLayerId(standing), standing, finish)
    return copy(layers = layers + layer).unlessItBringsProblemsTo(this)
}

private fun Vase.heldInside(wall: Wall): Vase {
    val furthest = maxOf(Length.Zero, wall.width - width)
    return copy(left = left.coerceIn(Length.Zero, furthest))
}

internal fun WallDesign.withTelevision(
    speakers: SpeakerStyle,
    speakerFinish: Finish = Matte,
): WallDesign {
    val watched = with(Television.forWall(wall), Matte)
    return if (watched == this) this else watched.with(Speakers.forWall(wall, speakers), speakerFinish)
}

private val SmallestArt = Length.inches(12)
private const val CABINET_SHARE = 0.62
private const val POTTERY_START = 0.12
private const val POTTERY_STEP = 0.09
private const val IN_THE_MIDDLE = 0.5
internal const val ON_THE_LEFT = 0.06
internal const val ON_THE_RIGHT = 0.94
