package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.scene.SceneElement.Shapes
import kotlin.math.atan2
import kotlin.random.Random

private data class Spray(
    val outlines: List<List<Spot>>,
    val color: Rgb,
)

internal fun branches(
    mouth: Point,
    unit: Length,
): List<Shapes> {
    val random = Random(BRANCH_SEED)
    val stems = BranchTips.map { stemTo(it, random.within(BranchBend)) }
    val twigs = stems.flatMap { stem -> TwigPlaces.mapIndexed { index, place -> random.twig(stem, place, index) } }
    val buds =
        (stems + twigs).flatMap { twig ->
            BudPlaces.map { place ->
                val size = random.within(BudSize)
                leaf(twig.along(place), twig.headingAt(place) + random.within(BudLean), size, size * BUD_BREADTH)
            }
        }
    val wood = stems.map { it.stroked(STEM_FOOT, STEM_TIP) } + twigs.map { it.stroked(TWIG_FOOT, TWIG_TIP) }
    return listOf(Spray(wood, Bark), Spray(buds, Bud)).from(mouth, unit)
}

private fun Random.twig(
    stem: List<Spot>,
    place: Double,
    index: Int,
): List<Spot> {
    val base = stem.along(place)
    val side = sideOf(index)
    val angle = stem.headingAt(place) + side * within(TwigLean)
    val length = (PAST_THE_TIP - place) * within(TwigLength)
    val bend = Spot(length / 2, -side * length * TWIG_BEND).turned(angle)
    return listOf(base, base + bend, base + Spot(length, 0.0).turned(angle)).smoothed()
}

internal fun olive(
    mouth: Point,
    unit: Length,
): List<Shapes> {
    val random = Random(OLIVE_SEED)
    val stems = OliveTips.map { stemTo(it, random.within(OliveBend)) }
    val leaves =
        stems.flatMap { stem ->
            List(LEAVES_PER_STEM) { index ->
                val place = FIRST_LEAF + (1 - FIRST_LEAF) * index / (LEAVES_PER_STEM - 1)
                val angle = stem.headingAt(place) + sideOf(index) * random.within(LeafLean) * (PAST_THE_TIP - place)
                val length = random.within(LeafLength)
                leaf(stem.along(place), angle, length, length * random.within(LeafBreadth))
            }
        }
    val wood = Spray(stems.map { it.stroked(OLIVE_FOOT, OLIVE_TIP) }, OliveWood)
    return (listOf(wood) + leaves.inShades(OliveGreens)).from(mouth, unit)
}

internal fun pampas(
    mouth: Point,
    unit: Length,
): List<Shapes> {
    val random = Random(PAMPAS_SEED)
    return PampasTips
        .flatMap { tip ->
            val stem = stemTo(tip, random.within(PampasBend))
            val strands = List(STRANDS_PER_PLUME) { random.strand(stem, it) }
            listOf(Spray(listOf(stem.stroked(PAMPAS_FOOT, PAMPAS_TIP)), PampasTones.first())) +
                strands.inShades(PampasTones)
        }.from(mouth, unit)
}

private fun Random.strand(
    stem: List<Spot>,
    index: Int,
): List<Spot> {
    val along = index.toDouble() / STRANDS_PER_PLUME
    val place = PLUME_START + (1 - PLUME_START) * along
    val side = sideOf(index)
    val angle = stem.headingAt(place) + side * within(StrandLean)
    val length = (THIN_PLUME + PLUME_SWELL * along * (1 - along)) * within(StrandLength)
    val base = stem.along(place)
    val tip = Spot(length, -side * length * STRAND_DROOP).turned(angle)
    return listOf(base, base + Spot(length / 2, 0.0).turned(angle), base + tip).stroked(STRAND_FOOT, STRAND_TIP)
}

internal fun sprig(
    leaves: Int,
    breadth: Double,
    bend: Double,
): Pair<List<Spot>, List<List<Spot>>> {
    val stem = listOf(Spot(0.0, 0.0), Spot(bend, SPRIG_BEND_AT), Spot(-bend / 2, 1.0)).smoothed()
    val pairs =
        List(leaves) { index ->
            val place = SPRIG_FIRST_LEAF + (1 - SPRIG_FIRST_LEAF) * index / (leaves - 1)
            val length = SPRIG_LEAF * (1 - place * SPRIG_TAPER)
            val lean = if (index == leaves - 1) 0.0 else sideOf(index) * SPRIG_LEAN
            leaf(stem.along(place), stem.headingAt(place) + lean, length, length * breadth)
        }
    return stem.stroked(SPRIG_FOOT, SPRIG_TIP) to pairs
}

private fun List<List<Spot>>.inShades(shades: List<Rgb>): List<Spray> =
    shades.mapIndexed { shade, color ->
        Spray(filterIndexed { index, _ -> index * SHUFFLE / SHUFFLE_EVERY % shades.size == shade }, color)
    }

private fun List<Spray>.from(
    mouth: Point,
    unit: Length,
): List<Shapes> =
    map { spray -> Shapes(spray.outlines.map { spots -> spots.map { mouth.offset(it, unit) } }, spray.color) }

private fun stemTo(
    tip: Spot,
    bend: Double,
): List<Spot> {
    val foot = Spot(0.0, -FOOT_IN_THE_VASE)
    val along = tip - foot
    val side = Spot(-along.y, along.x) * bend
    return listOf(foot, foot + along * LOWER_BEND + side, foot + along * UPPER_BEND + side, tip).smoothed()
}

private fun List<Spot>.along(place: Double): Spot {
    val at = place.coerceIn(0.0, 1.0) * lastIndex
    val before = at.toInt().coerceAtMost(lastIndex - 1)
    return this[before] + (this[before + 1] - this[before]) * (at - before)
}

private fun List<Spot>.headingAt(place: Double): Double {
    val ahead = along(place + LOOK_AHEAD) - along(place - LOOK_AHEAD)
    return atan2(ahead.y, ahead.x)
}

private fun Random.within(range: ClosedFloatingPointRange<Double>) = nextDouble(range.start, range.endInclusive)

private fun sideOf(index: Int): Int = if (index % 2 == 0) 1 else -1

private val BranchTips =
    listOf(Spot(-0.78, 1.3), Spot(-0.34, 1.72), Spot(0.12, 1.84), Spot(0.5, 1.5), Spot(0.84, 1.02))
private val TwigPlaces = listOf(0.34, 0.48, 0.62, 0.76, 0.88)
private val BudPlaces = listOf(0.45, 0.6, 0.72, 0.84, 0.93, 1.0)
private val BranchBend = -0.13..0.13
private val BudSize = 0.035..0.06
private val BudLean = -0.9..0.9
private val TwigLean = 0.35..0.75
private val TwigLength = 0.4..0.66
private val Bark = Rgb(0x5E4A3B)
private val Bud = Rgb(0xE8DACB)
private val OliveTips =
    listOf(Spot(-0.6, 0.55), Spot(-0.34, 0.86), Spot(-0.06, 1.02), Spot(0.24, 0.92), Spot(0.5, 0.68), Spot(0.62, 0.36))
private val OliveBend = -0.12..0.12
private val LeafLean = 0.45..0.95
private val LeafLength = 0.2..0.3
private val LeafBreadth = 0.2..0.34
private val OliveWood = Rgb(0x6B6450)
private val OliveGreens = listOf(Rgb(0x5E6D4F), Rgb(0x7D8C68), Rgb(0x98A583))
private val PampasTips =
    listOf(Spot(-0.52, 1.12), Spot(-0.24, 1.42), Spot(0.06, 1.5), Spot(0.3, 1.3), Spot(0.55, 1.0))
private val PampasBend = -0.1..0.1
private val StrandLean = 0.12..0.62
private val StrandLength = 0.24..0.42
private val PampasTones = listOf(Rgb(0xC2A67C), Rgb(0xD8C19B), Rgb(0xE8D8BA))
private const val BRANCH_SEED = 7
private const val OLIVE_SEED = 11
private const val PAMPAS_SEED = 5
private const val BUD_BREADTH = 0.8
private const val STEM_FOOT = 0.034
private const val STEM_TIP = 0.01
private const val TWIG_FOOT = 0.015
private const val TWIG_TIP = 0.007
private const val TWIG_BEND = 0.06
private const val PAST_THE_TIP = 1.15
private const val OLIVE_FOOT = 0.02
private const val OLIVE_TIP = 0.008
private const val LEAVES_PER_STEM = 11
private const val FIRST_LEAF = 0.25
private const val PAMPAS_FOOT = 0.018
private const val PAMPAS_TIP = 0.01
private const val STRANDS_PER_PLUME = 150
private const val PLUME_START = 0.36
private const val THIN_PLUME = 0.45
private const val PLUME_SWELL = 2.2
private const val STRAND_DROOP = 0.3
private const val STRAND_FOOT = 0.02
private const val STRAND_TIP = 0.004
private const val SPRIG_BEND_AT = 0.5
private const val SPRIG_FIRST_LEAF = 0.18
private const val SPRIG_LEAF = 0.36
private const val SPRIG_TAPER = 0.55
private const val SPRIG_LEAN = 0.8
private const val SPRIG_FOOT = 0.014
private const val SPRIG_TIP = 0.006
private const val SHUFFLE = 7
private const val SHUFFLE_EVERY = 3
private const val FOOT_IN_THE_VASE = 0.05
private const val LOWER_BEND = 0.35
private const val UPPER_BEND = 0.7
private const val LOOK_AHEAD = 0.05
