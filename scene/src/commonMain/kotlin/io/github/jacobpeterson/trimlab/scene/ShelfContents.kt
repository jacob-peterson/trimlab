package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Piece
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.layout.placeOf
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.ShelfContents
import io.github.jacobpeterson.trimlab.scene.SceneElement.Around
import io.github.jacobpeterson.trimlab.scene.SceneElement.CastShadow
import kotlin.random.Random

internal class Thing(
    val width: Double,
    val height: Double,
    val lift: Double = 0.0,
    val outline: (Rect) -> List<Point> = { it.corners(Edge.TOP) },
    val drawn: (Rect) -> List<SceneElement>,
)

internal data class Group(
    val things: List<Pair<Double, Thing>>,
    val width: Double,
)

internal data class Room(
    val width: Double,
    val height: Double,
)

internal fun Piece.shelved(): List<SceneElement> {
    val builtIn = layer.spec as? BuiltIn ?: return emptyList()
    val cubby = builtIn.placeOf(uncut)
    val random = Random((layer.id.value.hashCode() * CUBBIES_APART + cubby) * GOLDEN_RATIO)
    val room = Room(uncut.width.inInches, uncut.height.inInches)
    val groups =
        when (builtIn.contents) {
            ShelfContents.EMPTY -> emptyList()
            ShelfContents.BOOKS -> listOf(random.books(room, room.width * random.within(FullShelf)))
            ShelfContents.STYLED -> random.styled(room, cubby + cubby / (builtIn.shelves + 1))
        }
    val placed = groups.spreadOver(room.width).map { (left, thing) -> thing to thing.placedOn(uncut, left) }
    val shadow = CastShadow(placed.map { (thing, rect) -> thing.outline(rect).caster() }, ContentsReach)
    val drawn = listOf(shadow) + placed.flatMap { (thing, rect) -> thing.drawn(rect) }
    val shelfAbove = shadowOf(Caster(uncut.copy(bottom = uncut.top, top = uncut.top + ShelfAbove)), ShelfAbove, uncut)
    return listOf(Around(emptyList(), bounds, drawn + shelfAbove))
}

private fun Random.styled(
    room: Room,
    turn: Int,
): List<Group> {
    val groups = mutableListOf<Group>()
    var left = room.width
    var next = turn
    while (true) {
        if (left < BookRun.start) return groups
        val group = if (next % 2 == 0) books(room, minOf(left, within(BookRun))) else ornament(room, next * TURNS_APART)
        if (group.things.isEmpty() || group.width > left) return groups
        groups += group
        left -= group.width + LEAST_GAP
        next++
    }
}

private fun List<Group>.spreadOver(width: Double): List<Pair<Double, Thing>> {
    val gap = (width - sumOf { it.width }) / (size - 1).coerceAtLeast(1)
    var left = 0.0
    return flatMap { group ->
        val from = left
        left += group.width + gap
        group.things.map { (offset, thing) -> from + offset to thing }
    }
}

private fun Thing.placedOn(
    cubby: Rect,
    left: Double,
): Rect {
    val from = cubby.left + left.inches
    val bottom = cubby.bottom + lift.inches
    return Rect(from, bottom, from + width.inches, bottom + height.inches)
}

internal fun Random.within(range: ClosedFloatingPointRange<Double>) = nextDouble(range.start, range.endInclusive)

internal val Double.inches: Length get() = Length.inches(1).shareOf(this)

private val Length.inInches: Double get() = ticks.toDouble() / Length.inches(1).ticks

private val FullShelf = 0.82..0.98
private val BookRun = 7.0..13.0
private val ContentsReach = Length.inches(1, 1, 2)
private val ShelfAbove = Length.inches(3)
private const val LEAST_GAP = 1.2
private const val TURNS_APART = 4
private const val CUBBIES_APART = 31
