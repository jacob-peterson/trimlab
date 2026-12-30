package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.WallFinish
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal class Motif(
    val width: Length,
    val shapesInInches: List<List<Spot>>,
)

internal val WallFinish.motif: Motif?
    get() =
        when (this) {
            WallFinish.HERRINGBONE -> Herringbone
            WallFinish.SCALLOPS -> Scallops
            WallFinish.POLKA_DOTS -> PolkaDots
            WallFinish.FLORAL -> Floral
            WallFinish.DAMASK -> Damask
            WallFinish.PALM -> Palm
            else -> null
        }

private fun List<List<Spot>>.movedTo(spot: Spot): List<List<Spot>> = map { shape -> shape.map { it + spot } }

private fun List<List<Spot>>.turned(angle: Double): List<List<Spot>> = map { shape -> shape.map { it.turned(angle) } }

private fun List<List<Spot>>.mirrored(): List<List<Spot>> = map { shape -> shape.map { it.mirrored }.asReversed() }

private fun List<List<Spot>>.onBothSides(): List<List<Spot>> = this + mirrored()

private fun halfDrop(
    width: Int,
    repeat: Int,
    first: List<List<Spot>>,
    second: List<List<Spot>> = first,
): Motif {
    val quarter = Spot(width * QUARTER, -repeat * QUARTER)
    return Motif(Length.inches(width.toLong()), first.movedTo(quarter) + second.movedTo(quarter * THREE_QUARTERS_ON))
}

private fun disc(
    center: Spot,
    radius: Double,
): List<Spot> = arc(center, radius, 0.0, 2 * PI).dropLast(1)

private fun arc(
    center: Spot,
    radius: Double,
    from: Double,
    to: Double,
): List<Spot> =
    List(ARC_STEPS + 1) { step ->
        val angle = from + (to - from) * step / ARC_STEPS
        center + Spot(cos(angle), sin(angle)) * radius
    }

private fun plank(
    from: Spot,
    to: Spot,
): List<List<Spot>> {
    fun box(inset: Double) =
        listOf(
            Spot(from.x + inset, from.y + inset),
            Spot(to.x - inset, from.y + inset),
            Spot(to.x - inset, to.y - inset),
            Spot(from.x + inset, to.y - inset),
        )
    return listOf(box(0.0), box(PLANK_LINE).asReversed())
}

private fun herringbone(): Motif {
    val broad = HERRINGBONE_REPEAT / sqrt(2.0)
    val long = broad * PLANKS_LONG
    val planks =
        plank(Spot(0.0, 0.0), Spot(long, broad)) +
            plank(Spot(long, broad - long), Spot(long + broad, broad))
    return Motif(Length.inches(HERRINGBONE_REPEAT.toLong() * PLANKS_LONG), planks.turned(EIGHTH_TURN))
}

private fun fan(): List<List<Spot>> {
    val foot = Spot(0.0, -FAN_RADIUS)
    val ribs =
        (1..FAN_RIBS).map { rib ->
            val angle = EIGHTH_TURN + PI / 2 * rib / (FAN_RIBS + 1)
            val along = Spot(cos(angle), sin(angle)) * (2 * FAN_RADIUS)
            val near = maxOf(along.x, -along.x) / (2 * FAN_RADIUS)
            listOf(foot + along * maxOf(near, FAN_HEART), foot + along * (sin(angle) * RIB_REACH))
                .stroked(FAN_LINE / 2, FAN_LINE * 2)
        }
    val rim = arc(Spot(0.0, 0.0), FAN_RADIUS - FAN_LINE / 2, 0.0, PI).stroked(FAN_LINE)
    val heart = 2 * FAN_RADIUS * FAN_HEART
    val edge = acos(FAN_HEART)
    return ribs + listOf(rim, arc(foot, heart, edge, PI - edge).stroked(FAN_LINE))
}

private fun petals(
    count: Int,
    from: Double,
    length: Double,
    breadth: Double,
    turn: Double = 0.0,
): List<List<Spot>> =
    List(count) { petal ->
        val angle = turn + 2 * PI * petal / count
        Petal.map { (it * length).copy(y = it.y * breadth) + Spot(from, 0.0) }.map { it.turned(angle) }
    }

private fun blossom(size: Double): List<List<Spot>> =
    (
        petals(OUTER_PETALS, from = 0.42, length = 0.58, breadth = 0.68) +
            petals(INNER_PETALS, from = 0.18, length = 0.3, breadth = 0.34, turn = PI / OUTER_PETALS) +
            listOf(disc(Spot(0.0, 0.0), BLOSSOM_EYE))
    ).map { shape -> shape.map { it * size } }

private fun frond(leaflets: Int): List<List<Spot>> {
    val rib = FrondRib.smoothed()
    val pairs =
        (1..leaflets).flatMap { index ->
            val t = index.toDouble() / (leaflets + 1)
            val at = rib[(t * rib.lastIndex).toInt()]
            val next = rib[(t * rib.lastIndex).toInt() + 1]
            val heading = atan2(next.y - at.y, next.x - at.x)
            val length = FROND_LEAFLET * sin(PI * (LOWEST_LEAFLET + LEAFLET_RANGE * t))
            val spread = WIDEST_LEAFLET - LEAFLETS_CLOSING * t
            listOf(1, -1).map { side -> leaf(at, heading + side * spread, length, LEAFLET_BREADTH) }
        }
    return pairs + listOf(rib.stroked(RIB_FOOT, RIB_TIP))
}

private const val EIGHTH_TURN = PI / 4
private const val QUARTER = 0.25
private const val THREE_QUARTERS_ON = 3.0
private const val ARC_STEPS = 24
private const val HERRINGBONE_REPEAT = 3
private const val PLANKS_LONG = 4
private const val PLANK_LINE = 0.1
private const val FAN_RADIUS = 4.0
private const val FAN_RIBS = 7
private const val FAN_LINE = 0.2
private const val FAN_HEART = 0.4
private const val RIB_REACH = 0.88
private const val OUTER_PETALS = 6
private const val BLOSSOM_EYE = 0.12
private const val INNER_PETALS = 5
private const val RIB_FOOT = 0.3
private const val RIB_TIP = 0.08
private const val LEAFLET_BREADTH = 1.05
private const val LOWEST_LEAFLET = 0.18
private const val LEAFLET_RANGE = 0.72
private const val WIDEST_LEAFLET = 1.15
private const val LEAFLETS_CLOSING = 0.6
private const val FROND_LEAFLET = 7.0

private val Petal =
    listOf(
        Spot(0.0, 0.0),
        Spot(0.3, 0.3),
        Spot(0.7, 0.5),
        Spot(0.97, 0.3),
        Spot(0.92, 0.0),
        Spot(0.97, -0.3),
        Spot(0.7, -0.5),
        Spot(0.3, -0.3),
    ).smoothed(closed = true)

private val Herringbone = herringbone()

private val Scallops = halfDrop(width = 8, repeat = 8, fan())

private val PolkaDots = halfDrop(width = 5, repeat = 5, listOf(disc(Spot(0.0, 0.0), 0.7)))

private val Bouquet =
    blossom(5.2) +
        listOf(
            leaf(Spot(3.4, -4.2), -0.55, 5.0, 2.2),
            leaf(Spot(1.8, -5.2), -1.3, 4.8, 2.0),
            leaf(Spot(-3.4, 4.2), 2.6, 4.8, 2.0),
            leaf(Spot(-1.8, 5.2), 1.85, 4.6, 1.8),
            listOf(Spot(-5.0, -2.0), Spot(-6.6, -2.4), Spot(-8.4, -1.4)).smoothed().stroked(0.3, 0.2),
            leaf(Spot(-6.4, -2.4), -2.0, 2.8, 1.2),
        ) +
        blossom(2.2).movedTo(Spot(-10.0, 0.0))

private val Floral = halfDrop(width = 20, repeat = 24, Bouquet, Bouquet.mirrored())

private val DamaskFrame =
    List(ARC_STEPS + 1) { step ->
        val turn = PI * (2.0 * step / ARC_STEPS - 1)
        Spot((1 + cos(turn)) * 4.5, turn / PI * 12)
    }

private val Medallion =
    listOf(
        leaf(Spot(0.0, -1.4), PI / 2, 7.4, 3.4),
        leaf(Spot(0.0, -0.4), PI / 2, 5.2, 2.2).asReversed(),
        leaf(Spot(0.0, 0.4), PI / 2, 3.2, 1.0),
        leaf(Spot(0.0, 6.8), PI / 2, 2.8, 1.1),
        leaf(Spot(0.0, -3.0), -PI / 2, 6.0, 1.6),
        disc(Spot(0.0, -2.2), 0.6),
    ) +
        listOf(
            DamaskFrame.stroked(0.5),
            leaf(Spot(1.6, -1.0), 1.3, 6.4, 1.6),
            leaf(Spot(1.8, -1.6), 0.8, 5.8, 1.7),
            leaf(Spot(1.6, -2.4), 0.25, 5.0, 1.5),
            leaf(Spot(1.1, -3.1), -0.4, 3.8, 1.2),
            leaf(Spot(0.7, -3.8), -1.0, 3.8, 1.1),
        ).onBothSides()

private val Damask = halfDrop(width = 18, repeat = 24, Medallion)

private val FrondRib = listOf(Spot(-2.0, -11.5), Spot(-1.0, -4.0), Spot(1.0, 4.0), Spot(4.6, 10.0))

private val Frond = frond(leaflets = 13)

private val Palm = halfDrop(width = 21, repeat = 24, Frond, Frond.mirrored())
