package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.scene.SceneElement.Cloud
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Grain
import io.github.jacobpeterson.trimlab.scene.SceneElement.Masonry
import io.github.jacobpeterson.trimlab.scene.SceneElement.Print
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random

fun WallFinish.covering(
    wall: Rect,
    paint: Rgb,
    lit: (Rgb) -> Rgb = { it },
): List<SceneElement> {
    val color = lit(colorOver(paint))
    val texture =
        if (masonry) {
            listOf(masonryOn(wall, paint, lit))
        } else {
            textureOn(wall, color.ink)
        }
    return listOf(Fill(wall, color)) + texture
}

internal fun WallFinish.masonryOn(
    area: Rect,
    paint: Rgb,
    lit: (Rgb) -> Rgb = { it },
) = Masonry(area, this, tint = lit(if (ownColor == null) paint else White))

private fun WallFinish.textureOn(
    wall: Rect,
    ink: Rgb,
): List<SceneElement> =
    when (this) {
        WallFinish.LIMEWASH -> listOf(Cloud(wall))
        WallFinish.GRASSCLOTH -> wall.dropsOfCloth().mapIndexed { drop, cloth -> cloth.woven(ink, drop) }
        else -> if (wallpaperRepeat == null) emptyList() else listOf(Print(wall, this, ink))
    }

private val Rgb.ink: Rgb
    get() = if (brightness > DARK_WALL) toward(Black, INK_ON_LIGHT) else toward(White, INK_ON_DARK)

private fun Rect.dropsOfCloth(): List<Rect> =
    generateSequence(left) { it + ClothWidth }
        .takeWhile { it < right }
        .map { copy(left = it, right = minOf(it + ClothWidth, right)) }
        .toList()

private fun Rect.woven(
    ink: Rgb,
    drop: Int,
) = Grain(corners(Edge.TOP), Axis.HORIZONTAL, ink, seed = drop, contrast = CLOTH_CONTRAST)

data class Patch(
    val center: Point,
    val length: Length,
    val breadth: Length,
    val degrees: Float,
    val tone: Float,
)

internal fun patchesOn(wall: Rect): List<Patch> =
    cells(wall, PatchSpacing, PatchSpacing).flatMap { (column, row, corner) ->
        val random = Random((column * COLUMNS_APART + row) * GOLDEN_RATIO)
        List(PATCHES_PER_CELL) { index ->
            val length = random.nextLong(ShortestPatch.ticks, LongestPatch.ticks)
            Patch(
                center =
                    Point(
                        corner.x + Length(random.nextLong(PatchSpacing.ticks)),
                        corner.y - Length(random.nextLong(PatchSpacing.ticks)),
                    ),
                length = Length(length),
                breadth = Length((length * random.nextDouble(NARROWEST_PATCH, 1.0)).roundToLong()),
                degrees = random.nextFloat() * HALF_TURN,
                tone = (if (index % 2 == 0) 1 else -1) * (FAINTEST_PATCH + random.nextFloat() * PATCH_RANGE),
            )
        }
    }

internal fun WallFinish.printOn(wall: Rect): List<List<Point>> =
    when (this) {
        WallFinish.STRIPES -> cells(wall, StripePair, wall.height).map { (_, _, corner) -> stripe(corner, wall.height) }
        WallFinish.TRELLIS -> cells(wall, TrellisWidth, repeat).flatMap { (_, _, corner) -> trellis(corner, repeat) }
        WallFinish.LEAVES -> cells(wall, SprigWidth, repeat).flatMap { (_, _, corner) -> sprigs(corner, repeat) }
        else -> motif?.repeatedOver(wall, repeat).orEmpty()
    }

private val WallFinish.repeat: Length get() = checkNotNull(wallpaperRepeat)

private fun Motif.repeatedOver(
    wall: Rect,
    repeat: Length,
): List<List<Point>> {
    val spilling =
        Rect(wall.left - width, wall.bottom - repeat, wall.right + width, wall.top + repeat)
    return cells(spilling, width, repeat)
        .flatMap { (_, _, corner) -> shapesInInches.map { shape -> shape.map { corner.offset(it, OneInch) } } }
        .filter { it.reaches(wall) }
}

private fun List<Point>.reaches(wall: Rect): Boolean =
    maxOf { it.x } > wall.left &&
        minOf { it.x } < wall.right &&
        maxOf { it.y } > wall.bottom &&
        minOf { it.y } < wall.top

private data class Cell(
    val column: Int,
    val row: Int,
    val corner: Point,
)

private fun cells(
    wall: Rect,
    width: Length,
    height: Length,
): List<Cell> {
    val columns = (wall.width.ticks / width.ticks).toInt() + 1
    val rows = (wall.height.ticks / height.ticks).toInt() + 1
    return List(columns) { column ->
        List(rows) { row -> Cell(column, row, Point(wall.left + width * column, wall.top - height * row)) }
    }.flatten()
}

private fun stripe(
    corner: Point,
    height: Length,
): List<Point> {
    val across = corner.x + StripePair / 2
    return listOf(
        corner,
        Point(across, corner.y),
        Point(across, corner.y - height),
        Point(corner.x, corner.y - height),
    )
}

private fun trellis(
    corner: Point,
    height: Length,
): List<List<Point>> {
    val curve = (0..CURVE_STEPS).map { it.toDouble() / CURVE_STEPS }

    fun strand(mirrored: Boolean): List<Point> {
        fun edge(offset: Length) =
            curve.map { t ->
                val swing = (1 - cos(PI * 2 * t)) / 2
                val x = TrellisWidth / 2 * (if (mirrored) 2 - swing else swing) + offset
                Point(corner.x + x, corner.y - height * t)
            }
        return edge(-TrellisStrand / 2) + edge(TrellisStrand / 2).reversed()
    }
    return listOf(strand(mirrored = false), strand(mirrored = true))
}

private fun sprigs(
    corner: Point,
    height: Length,
): List<List<Point>> =
    sprig(Point(corner.x + SprigWidth * FIRST_SPRIG, corner.y - height * SPRIG_FOOT), lean = 1) +
        sprig(
            Point(corner.x + SprigWidth * (FIRST_SPRIG + HALF_DROP), corner.y - height * (SPRIG_FOOT - HALF_DROP)),
            lean = -1,
        )

private fun sprig(
    foot: Point,
    lean: Int,
): List<List<Point>> {
    fun along(t: Double) =
        Point(
            foot.x + SprigSway * (sin(PI * t) * lean),
            foot.y + SprigHeight * t,
        )
    val stem = (0..CURVE_STEPS).map { along(it.toDouble() / CURVE_STEPS) }
    val leaves =
        (1..LEAF_PAIRS).flatMap { pair ->
            val t = pair.toDouble() / (LEAF_PAIRS + 1)
            val size = LeafLength * (1 - t / 2)
            listOf(leaf(along(t), LEAF_ANGLE, size), leaf(along(t), PI - LEAF_ANGLE, size))
        }
    return leaves +
        listOf(leaf(along(1.0), PI / 2, LeafLength * LAST_LEAF)) +
        listOf(
            stem.map { it.copy(x = it.x - StemWidth / 2) } + stem.reversed().map { it.copy(x = it.x + StemWidth / 2) },
        )
}

private fun leaf(
    at: Point,
    angle: Double,
    length: Length,
): List<Point> {
    fun edge(side: Int) =
        (0..CURVE_STEPS).map { step ->
            val t = step.toDouble() / CURVE_STEPS
            val bulge = sin(PI * t) * LEAF_BREADTH * side
            Point(
                at.x + length * (t * cos(angle) - bulge * sin(angle)),
                at.y + length * (t * sin(angle) + bulge * cos(angle)),
            )
        }
    return edge(1) + edge(-1).reversed()
}

private const val DARK_WALL = 110.0 / 0xFF
private const val INK_ON_LIGHT = 16
private const val INK_ON_DARK = 18
private const val COLUMNS_APART = 1009
private const val CLOTH_CONTRAST = 0.3f
private const val PATCHES_PER_CELL = 3
private const val NARROWEST_PATCH = 0.2
private const val HALF_TURN = 180f
private const val FAINTEST_PATCH = 0.02f
private const val PATCH_RANGE = 0.05f
private const val CURVE_STEPS = 12
private const val SPRIG_FOOT = 0.95
private const val FIRST_SPRIG = 0.25
private const val HALF_DROP = 0.5
private const val LEAF_PAIRS = 4
private const val LEAF_ANGLE = PI / 5
private const val LEAF_BREADTH = 0.2
private const val LAST_LEAF = 0.6
private val OneInch = Length.inches(1)
private val ClothWidth = Length.inches(36)
private val PatchSpacing = Length.inches(11)
private val ShortestPatch = Length.inches(4)
private val LongestPatch = Length.inches(18)
private val StripePair = Length.inches(6)
private val TrellisWidth = Length.inches(6)
private val TrellisStrand = Length.inches(0, 3, 8)
private val SprigWidth = Length.inches(14)
private val SprigHeight = Length.inches(12)
private val SprigSway = Length.inches(1, 1, 2)
private val StemWidth = Length.inches(0, 1, 8)
private val LeafLength = Length.inches(4)
