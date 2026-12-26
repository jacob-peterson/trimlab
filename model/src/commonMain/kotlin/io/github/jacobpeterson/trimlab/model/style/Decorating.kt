package io.github.jacobpeterson.trimlab.model.style

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.ceiling
import io.github.jacobpeterson.trimlab.model.freeSpacesBetween
import io.github.jacobpeterson.trimlab.model.freshLayerId
import io.github.jacobpeterson.trimlab.model.spaces
import io.github.jacobpeterson.trimlab.model.spanOf
import io.github.jacobpeterson.trimlab.model.takenSpaces
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.model.trimmed
import io.github.jacobpeterson.trimlab.model.validate
import io.github.jacobpeterson.trimlab.model.withTrim
import kotlin.math.roundToLong

internal enum class Scale { USUAL, GRAND }

internal fun WallDesign.painted(
    wall: Finish,
    trim: Finish,
): WallDesign =
    copy(
        layers = emptyList(),
        wallColor = wall.color,
        lowerWallColor = null,
        wallFinish = WallFinish.PAINT,
        lowerWallFinish = WallFinish.PAINT,
        wallOverPhoto = true,
        openings =
            openings
                .filterNot { it.id == StyleFireplace }
                .map { if (it.kind.painted) it.copy(color = trim.color) else it },
    )

internal fun WallDesign.with(
    spec: TrimSpec,
    finish: Finish,
): WallDesign {
    val layer = TrimLayer(freshLayerId(spec), spec, finish)
    val added = withTrim(layer)
    val placed = added.layers.last().spec
    val crowded = placed.footprints(ceiling()).any { mine -> footprints().any(mine::overlaps) }
    return if (crowded || (added.validate() - validate().toSet()).isNotEmpty()) this else added
}

internal fun WallDesign.withBaseboard(
    profile: Profile,
    finish: Finish,
    scale: Scale = Scale.USUAL,
): WallDesign {
    val height = if (scale == Scale.GRAND || wall.height >= HighCeiling) TallBaseboard else UsualBaseboard
    return with(Baseboard(height, profile), finish)
}

internal fun WallDesign.withCrown(
    profile: Profile,
    finish: Finish,
    scale: Scale = Scale.USUAL,
): WallDesign {
    val drop = if (scale == Scale.GRAND || wall.height >= HighCeiling) DeepCrown else UsualCrown
    return with(Crown(drop, profile), finish)
}

internal fun WallDesign.withCasing(
    profile: Profile,
    finish: Finish,
): WallDesign = if (openings.any { it.kind in Casing.Cased }) with(Casing(WideCasing, profile), finish) else this

internal fun WallDesign.withFireplace(
    border: WallFinish,
    style: MantelStyle,
    finish: Finish,
): WallDesign {
    val there = openings.any { it.kind == OpeningKind.FIREPLACE }
    val lit = if (there) this else withNewFireplace(Mantel.of(style).reach)
    return lit
        .copy(openings = lit.openings.map { if (it.id == StyleFireplace) it.copy(borderFinish = border) else it })
        .withMantel(style, finish)
}

internal fun WallDesign.withMantel(
    style: MantelStyle,
    finish: Finish,
): WallDesign = if (openings.any { it.kind == OpeningKind.FIREPLACE }) with(Mantel.of(style), finish) else this

internal fun WallDesign.withTallOverShortFrames(finish: Finish): WallDesign {
    val frame = PictureFrame.forWall(wall, Region.FULL_HEIGHT)
    val span = spanOf(frame.region) ?: return this
    val upper = (span.endInclusive - span.start).share(TALL_FRAME_SHARE)
    return with(frame.copy(upperRowHeights = listOf(upper)), finish)
}

internal fun WallDesign.withShelvesInLineWithTheMantel(finish: Finish): WallDesign {
    val usual = Shelves.forWall(wall)
    val shelves = mantelTop()?.let { usual.copy(bottom = it - usual.thickness) } ?: usual
    return freeSpacesBetween(takenSpaces())
        .filter { it.width >= RoomForFurniture }
        .fold(this) { design, space ->
            val width = minOf(space.width.share(SHELF_SHARE), WidestShelf)
            design.with(shelves.copy(width = width, left = space.centre - width / 2), finish)
        }
}

private fun WallDesign.mantelTop(): Length? {
    val mantel = layers.firstNotNullOfOrNull { it.spec as? Mantel } ?: return null
    return openings.firstOrNull { it.kind == OpeningKind.FIREPLACE }?.let { it.top + mantel.height }
}

internal fun WallDesign.withBookcasesBeside(finish: Finish): WallDesign =
    freeSpacesBetween(takenSpaces())
        .filter { it.width >= RoomForFurniture }
        .fold(this) { design, _ -> design.with(BuiltIn.forWall(wall), finish) }

internal fun WallDesign.withLowCabinets(finish: Finish): WallDesign =
    with(BuiltIn.forWall(wall).withStyle(BuiltInStyle.CABINETS), finish)

internal fun WallDesign.withTelevision(
    speakers: SpeakerStyle,
    speakerFinish: Finish = Matte,
): WallDesign {
    val watched = with(Television.forWall(wall), Matte)
    return if (watched == this) this else watched.with(Speakers.forWall(wall, speakers), speakerFinish)
}

internal fun Length.share(part: Double): Length =
    Length((ticks * part / WholeInch.ticks).roundToLong() * WholeInch.ticks)

private fun WallDesign.withNewFireplace(reach: Length): WallDesign {
    val width = OpeningKind.FIREPLACE.defaultWidth
    val hearth = width + reach * 2
    val outlets = openings.filter { it.kind == OpeningKind.OUTLET }.map(::trimmed)
    val clear = freeSpacesBetween(takenSpaces() + outlets).filter { it.width >= hearth }
    val middle = wall.width / 2
    val centre =
        middle.takeIf { clear.any { it.left <= middle - hearth / 2 && middle + hearth / 2 <= it.right } }
            ?: clear.maxByOrNull { it.width }?.centre
            ?: return this
    return copy(openings = openings + Opening(StyleFireplace, OpeningKind.FIREPLACE, centre - width / 2))
}

private data class Footprint(
    val left: Length,
    val right: Length,
    val bottom: Length,
    val top: Length,
) {
    fun overlaps(other: Footprint): Boolean =
        left < other.right && other.left < right && bottom < other.top && other.bottom < top
}

private fun WallDesign.footprints(): List<Footprint> =
    openings.filter { it.kind != OpeningKind.OUTLET }.map(::footprintOf) +
        layers.flatMap { it.spec.footprints(ceiling()) }

private fun WallDesign.footprintOf(opening: Opening): Footprint {
    val across = trimmed(opening)
    val mantel = layers.firstNotNullOfOrNull { it.spec as? Mantel }.takeIf { opening.kind == OpeningKind.FIREPLACE }
    return Footprint(across.left, across.right, opening.bottom, opening.top + (mantel?.height ?: Length.Zero))
}

private fun TrimSpec.footprints(ceiling: Length): List<Footprint> =
    when (this) {
        is BuiltIn -> listOf(Footprint(left, right, Length.Zero, minOf(top, ceiling)))
        is Shelves -> listOf(Footprint(left, right, bottom, top))
        is FurnishingSpec -> spaces.map { Footprint(it.left, it.right, bottom, top) }
        else -> emptyList()
    }

private val StyleFireplace = OpeningId("style-fireplace")
private val Matte = checkNotNull(TrimKind.TELEVISION.usualFinish)
private val WholeInch = Length.inches(1)
private val HighCeiling = Length.inches(108)
private val UsualBaseboard = Length.inches(5, 1, 4)
private val TallBaseboard = Length.inches(7, 1, 4)
private val UsualCrown = Length.inches(3, 5, 8)
private val DeepCrown = Length.inches(5, 1, 4)
private val WideCasing = Length.inches(3, 1, 2)
private val RoomForFurniture = Length.inches(24)
private val WidestShelf = Length.inches(48)
private const val TALL_FRAME_SHARE = 0.6
private const val SHELF_SHARE = 0.75
