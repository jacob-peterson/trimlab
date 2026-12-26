package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.trim.ArtPicture
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Polygon
import io.github.jacobpeterson.trimlab.scene.SceneElement.Shapes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun ArtPicture.paintedOn(
    paper: Rect,
    place: Int,
): List<SceneElement> =
    when (this) {
        ArtPicture.ABSTRACT -> paper.abstract(place)
        ArtPicture.LANDSCAPE -> paper.landscape(place)
        ArtPicture.BOTANICAL -> paper.botanical(place)
        ArtPicture.LINES -> paper.lines(place)
        ArtPicture.ARCHED_MIRROR, ArtPicture.ROUND_MIRROR -> emptyList()
    }

private data class Blob(
    val centre: Spot,
    val across: Double,
    val up: Double,
    val turn: Double,
    val color: Rgb,
) {
    val outline: List<Spot>
        get() =
            BlobReach
                .mapIndexed { corner, reach ->
                    val angle = 2 * PI * corner / BlobReach.size
                    centre + Spot(cos(angle) * across * reach, sin(angle) * up * reach).turned(turn)
                }.smoothed(closed = true)
}

private fun Rect.abstract(place: Int): List<SceneElement> {
    val flips = Spot(if (place % 2 == 0) 1.0 else -1.0, if (place / 2 % 2 == 0) 1.0 else -1.0)

    fun placed(spots: List<Spot>) = at(spots.map { Spot(HALF + it.x * flips.x, HALF + it.y * flips.y) })
    return listOf(Fill(this, AbstractPaper)) +
        Blobs.map { Polygon(placed(it.outline), it.color) } +
        Shapes(Strokes.map { placed(it.smoothed().stroked(STROKE_START, STROKE_END)) }, Ink)
}

private fun Rect.landscape(place: Int): List<SceneElement> {
    val sky =
        List(SKY_BANDS) { band ->
            val share = band.toDouble() / SKY_BANDS
            Fill(copy(top = top - height.shareOf(share * SKY_DEPTH)), SkyTop.between(SkyLow, share.toFloat()))
        }
    val round = width.shareOf(SUN_SIZE)
    val sun = Polygon(at(Spot(SunPlaces[place % SunPlaces.size], SUN_HEIGHT)).disc(round), Sun)
    val hills =
        Hills.mapIndexed { index, color ->
            val base = HIGHEST_HILL - index * HILL_STEP
            val phase = (index + place * Hills.size) * HILL_SHIFT
            val ridge =
                List(RIDGE_SPOTS + 1) { spot ->
                    val x = spot.toDouble() / RIDGE_SPOTS
                    val rise = sin(x * HILL_WAVES + phase) + sin(x * HILL_WAVES * RIPPLES + phase) / RIPPLES
                    Spot(x, base + rise * HILL_RISE)
                }
            Polygon(at(listOf(Spot(0.0, 0.0)) + ridge + Spot(1.0, 0.0)), color)
        }
    return sky + sun + hills
}

private fun Rect.botanical(place: Int): List<SceneElement> {
    val plant = Plants[place % Plants.size]
    val (stem, leaves) = sprig(plant.leaves, plant.breadth, plant.bend)
    val foot = Point(left + width / 2, bottom + height.shareOf(PLANT_MARGIN))
    val unit = height.shareOf(PLANT_HEIGHT)

    fun List<Spot>.drawn() = map { foot.offset(it, unit) }
    val (near, far) = leaves.partition { leaves.indexOf(it) % LEAF_SHADES != 0 }
    return listOf(
        Fill(this, BotanicalPaper),
        Shapes(listOf(stem.drawn()), plant.color.toward(Black, STALK_PERCENT)),
        Shapes(far.map { it.drawn() }, plant.color.toward(White, FAR_LEAF_PERCENT)),
        Shapes(near.map { it.drawn() }, plant.color),
    )
}

private data class Plant(
    val leaves: Int,
    val breadth: Double,
    val bend: Double,
    val color: Rgb,
)

private fun Rect.lines(place: Int): List<SceneElement> {
    val upsideDown = place % 2 == 1
    val side = if (upsideDown) -1 else 1
    val foot = Point(left + width / 2, if (upsideDown) top else bottom)

    fun arch(radius: Double): List<Spot> {
        val curve =
            List(ARCH_SPOTS + 1) { spot ->
                val angle = PI * spot / ARCH_SPOTS
                Spot(cos(angle) * radius, side * (ARCH_LEGS + sin(angle) * radius))
            }
        return listOf(Spot(radius, 0.0)) + curve + Spot(-radius, 0.0)
    }
    val arches = List(ARCHES) { arch(ARCH_STEP * (it + 1)).stroked(ARCH_WEIGHT) }
    return listOf(Fill(this, LinesPaper), Shapes(arches.map { spots -> spots.map { foot.offset(it, width) } }, Ink))
}

private val BlobReach = listOf(1.0, 0.92, 1.08, 0.94, 1.04, 0.9, 1.06, 0.95)
private val Ink = Rgb(0x34332F)
private val AbstractPaper = Rgb(0xEDE5D8)
private val Blobs =
    listOf(
        Blob(Spot(-0.14, 0.17), across = 0.3, up = 0.23, turn = 0.3, Rgb(0xD8C2A0)),
        Blob(Spot(0.2, 0.05), across = 0.23, up = 0.27, turn = -0.2, Rgb(0xBC7B58)),
        Blob(Spot(-0.16, -0.17), across = 0.25, up = 0.16, turn = 0.5, Rgb(0x8B9680)),
        Blob(Spot(0.12, -0.27), across = 0.3, up = 0.1, turn = -0.12, Rgb(0x3E3F3E)),
        Blob(Spot(0.22, 0.31), across = 0.09, up = 0.07, turn = 0.0, Rgb(0xC99A4B)),
    )
private val Strokes =
    listOf(
        listOf(Spot(-0.36, 0.02), Spot(-0.12, 0.12), Spot(0.02, -0.06), Spot(0.16, 0.14), Spot(0.38, 0.2)),
        listOf(Spot(-0.3, -0.3), Spot(-0.2, -0.05), Spot(-0.22, 0.16), Spot(-0.08, 0.36)),
    )
private val SkyTop = Rgb(0xBFD0D6)
private val SkyLow = Rgb(0xF3E2CB)
private val Sun = Rgb(0xFBF1DA)
private val SunPlaces = listOf(0.68, 0.34, 0.52)
private val Hills = listOf(0xB9C4C2, 0x9BABA7, 0x7C9089, 0x5C7268, 0x3D5147).map(::Rgb)
private val BotanicalPaper = Rgb(0xF4EFE2)
private val Plants =
    listOf(
        Plant(leaves = 13, breadth = 0.36, bend = 0.05, Rgb(0x64775A)),
        Plant(leaves = 19, breadth = 0.2, bend = -0.06, Rgb(0x55705F)),
        Plant(leaves = 9, breadth = 0.56, bend = 0.04, Rgb(0x7B8459)),
    )
private val LinesPaper = Rgb(0xF2ECE0)
private const val HALF = 0.5
private const val STROKE_START = 0.012
private const val STROKE_END = 0.005
private const val SKY_BANDS = 24
private const val SKY_DEPTH = 0.7
private const val SUN_SIZE = 0.06
private const val SUN_HEIGHT = 0.7
private const val HIGHEST_HILL = 0.52
private const val HILL_STEP = 0.105
private const val HILL_SHIFT = 2.1
private const val HILL_WAVES = 4.6
private const val HILL_RISE = 0.045
private const val RIPPLES = 2.3
private const val RIDGE_SPOTS = 40
private const val PLANT_MARGIN = 0.08
private const val PLANT_HEIGHT = 0.8
private const val LEAF_SHADES = 3
private const val STALK_PERCENT = 25
private const val FAR_LEAF_PERCENT = 22
private const val ARCHES = 6
private const val ARCH_STEP = 0.068
private const val ARCH_WEIGHT = 0.03
private const val ARCH_LEGS = 0.5
private const val ARCH_SPOTS = 32
