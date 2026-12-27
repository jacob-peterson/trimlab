package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.HungSpec
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.Vase
import kotlin.jvm.JvmInline

@JvmInline
value class OpeningId(
    val value: String,
)

enum class OpeningKind(
    val defaultWidth: Length,
    val defaultHeight: Length,
    val defaultBottom: Length,
    val defaultColor: Rgb,
) {
    DOOR(Length.inches(36), Length.inches(80), Length.Zero, Rgb(0xE6E0D4)),
    DOORWAY(Length.inches(60), Length.inches(82), Length.Zero, Rgb(0xCFC8BC)),
    WINDOW(Length.inches(36), Length.inches(48), Length.inches(36), Rgb(0xF4F2EE)),
    FIREPLACE(Length.inches(48), Length.inches(36), Length.Zero, Rgb(0xD5CFC4)),
    OUTLET(Length.inches(2, 3, 4), Length.inches(4, 1, 2), Length.inches(12), Rgb(0xF2F0EA)),
    ;

    val painted: Boolean get() = this == DOOR || this == WINDOW
    val mayRunPastTheWall: Boolean get() = this != OUTLET
    val standsOnFloor: Boolean get() = this == DOOR || this == DOORWAY || this == FIREPLACE
}

data class Opening(
    val id: OpeningId,
    val kind: OpeningKind,
    val left: Length,
    val width: Length = kind.defaultWidth,
    val height: Length = kind.defaultHeight,
    val bottom: Length = kind.defaultBottom,
    val color: Rgb = kind.defaultColor,
    val sheen: Sheen = Sheen.SEMI_GLOSS,
    val overPhoto: Boolean = true,
    val tileWidth: Length = DefaultTileWidth,
    val borderFinish: WallFinish? = null,
) {
    val coversPhoto: Boolean get() = overPhoto && kind != OpeningKind.DOORWAY
    val shownColor: Rgb get() = borderFinish?.colorOver(color) ?: color
    val right: Length get() = left + width
    val top: Length get() = bottom + height
    val leastOnWall: Length get() = if (kind.mayRunPastTheWall) minOf(width, LeastOnWall) else width
    val tileBorder: Length get() = minOf(tileWidth, widestTile)
    val widestTile: Length get() = minOf(width / 3, height / 2)
}

fun WallDesign.freshOpeningId(kind: OpeningKind): OpeningId {
    val base = kind.name.lowercase()
    val taken = openings.mapTo(mutableSetOf()) { it.id.value }
    return generateSequence(1) { it + 1 }
        .map { n -> if (n == 1) base else "$base-$n" }
        .first { it !in taken }
        .let(::OpeningId)
}

fun WallDesign.newOpening(
    kind: OpeningKind,
    color: Rgb = kind.defaultColor,
): Opening {
    val centred = Opening(freshOpeningId(kind), kind, (wall.width - kind.defaultWidth) / 2, color = color)
    val lefts = generateSequence(PlacementStep) { it + PlacementStep }.takeWhile { it + centred.width <= wall.width }
    return (sequenceOf(centred) + lefts.map { centred.copy(left = it) })
        .firstOrNull { candidate -> openings.none { it.overlaps(candidate) } }
        ?: centred
}

fun Opening.overlaps(other: Opening): Boolean =
    left < other.right && other.left < right && bottom < other.top && other.bottom < top

fun WallDesign.withTrim(layer: TrimLayer): WallDesign {
    val fireplace =
        newOpening(OpeningKind.FIREPLACE).takeIf {
            layer.spec is Mantel && openings.none { it.kind == OpeningKind.FIREPLACE }
        }
    val placed =
        when (val spec = layer.spec) {
            is Shelves -> layer.copy(spec = placed(spec))
            is BuiltIn -> layer.copy(spec = placed(spec))
            is Television -> layer.copy(spec = placed(spec))
            is Speakers -> layer.copy(spec = arranged(spec))
            is HungSpec -> layer.copy(spec = placed(spec))
            is Sconces -> layer.copy(spec = placed(spec))
            is Vase -> layer.copy(spec = placed(spec))
            else -> layer
        }
    return copy(layers = layers + placed, openings = openings + listOfNotNull(fireplace))
}

val Opening.pastLeft: Length get() = maxOf(-left, Length.Zero)

fun Opening.pastRight(wall: Wall): Length = maxOf(right - wall.width, Length.Zero)

val DefaultTileWidth: Length = Length.inches(6)
private val LeastOnWall = Length.inches(3)
internal val PlacementStep = Length.inches(12)
