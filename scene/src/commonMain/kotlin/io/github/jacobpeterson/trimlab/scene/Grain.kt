package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.layout.Piece
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.scene.SceneElement.Grain
import kotlin.math.PI
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random

data class Streak(
    val points: List<Point>,
    val width: Length,
)

internal class Growth(
    private val seed: Int,
) {
    private val phase: Double
    val tone: Float

    init {
        val random = scattered(seed)
        phase = random.nextDouble(2 * PI)
        tone = (random.nextFloat() * 2 - 1) * MOST_TONE
    }

    fun streaks(
        board: Rect,
        along: Axis,
    ): List<Streak> {
        val (length, across) =
            if (along == Axis.VERTICAL) board.height to board.width else board.width to board.height
        val spacing = scattered(seed)
        val lanes =
            generateSequence(spacing.nextLane()) { it + spacing.nextLane() }
                .takeWhile { it < across.ticks }
        return lanes
            .flatMapIndexed { lane, offset -> scattered(seed * LANES_APART + lane).streaksIn(offset, length.ticks) }
            .map { (width, stops) ->
                Streak(
                    stops.map { (run, drift) ->
                        when (along) {
                            Axis.VERTICAL -> Point(board.left + Length(drift), board.top - Length(run))
                            Axis.HORIZONTAL -> Point(board.left + Length(run), board.top - Length(drift))
                        }
                    },
                    width,
                )
            }.toList()
    }

    private fun Random.nextLane(): Long = nextLong(NarrowestLane.ticks, WidestLane.ticks)

    private fun Random.streaksIn(
        offset: Long,
        length: Long,
    ): List<Pair<Length, List<Pair<Long, Long>>>> =
        buildList {
            var start = -nextLong(LongestStreak.ticks)
            while (start < length) {
                val end = start + nextLong(ShortestStreak.ticks, LongestStreak.ticks)
                val width = if (nextInt(FINE_PER_COARSE + 1) == 0) CoarseStreak else FineStreak
                val from = start.coerceAtLeast(0)
                val to = end.coerceAtMost(length)
                if (from < to) add(width to bends(from, to).map { it to offset + drift(it) })
                start = end + nextLong(LongestBreak.ticks)
            }
        }

    private fun bends(
        from: Long,
        to: Long,
    ): List<Long> {
        val between = (from / Bend.ticks + 1..(to - 1) / Bend.ticks).map { it * Bend.ticks }
        return listOf(from) + between + to
    }

    private fun drift(run: Long): Long = (sin(2 * PI * run / Wave.ticks + phase) * MostDrift.ticks).roundToLong()
}

private fun scattered(seed: Int): Random = Random(seed * GOLDEN_RATIO)

internal fun List<Piece>.withGrain(shapes: (Piece) -> List<SceneElement>): List<SceneElement> {
    val firsts = mutableMapOf<String, Int>()
    return flatMapIndexed { index, piece ->
        val first = firsts.getOrPut(piece.layer.id.value) { index }
        shapes(piece) + piece.grain(seed = index - first)
    }
}

private fun Piece.grain(seed: Int): List<SceneElement> {
    val wood = layer.finish as? Wood ?: return emptyList()

    fun board(
        corners: List<Point>,
        along: Axis,
    ) = listOf(Grain(corners, along, wood.grain, seed)).around(notches, bounds)

    return when (part) {
        Part.BEAD, Part.CABINET_SIDE, Part.DOOR_PULL, Part.TELEVISION, Part.SPEAKER, Part.SOUNDBAR,
        Part.SHELF_CONTENTS, Part.ART, Part.SCONCE, Part.VASE,
        -> {
            emptyList()
        }

        Part.BOX, Part.INNER_BOX -> {
            frameStrips()
                .mapIndexed { side, (from, corners) ->
                    Grain(corners, from.runsAlong, wood.grain, seed * SIDES_OF_A_BOX + side)
                }
        }

        Part.BATTEN, Part.SLAT, Part.CASING_LEG, Part.CASING_SIDE, Part.MANTEL_LEG, Part.BEADED_BOARD, Part.BACKING,
        Part.CABINET_BACK, Part.CABINET_STILE, Part.DOOR_STILE, Part.DOOR_PANEL,
        -> {
            board(bounds.corners(Edge.LEFT), Axis.VERTICAL)
        }

        Part.CASING_HEAD -> {
            board(miteredCorners(Edge.TOP, bounds), Axis.HORIZONTAL)
        }

        Part.CASING_SILL -> {
            board(miteredCorners(Edge.BOTTOM, bounds), Axis.HORIZONTAL)
        }

        Part.RUN, Part.RAIL, Part.BOARD, Part.CAP, Part.MANTEL_HEADER, Part.MANTEL_SHELF, Part.SHELF,
        Part.CABINET_SHELF, Part.CABINET_RAIL, Part.COUNTERTOP, Part.DOOR_RAIL,
        -> {
            board(bounds.corners(Edge.TOP), Axis.HORIZONTAL)
        }
    }
}

internal val Edge.runsAlong: Axis
    get() =
        when (this) {
            Edge.TOP, Edge.BOTTOM -> Axis.HORIZONTAL
            Edge.LEFT, Edge.RIGHT -> Axis.VERTICAL
        }

internal const val GOLDEN_RATIO = -0x61C88647
private const val MOST_TONE = 0.09f
private const val LANES_APART = 7919
private const val FINE_PER_COARSE = 3
private const val SIDES_OF_A_BOX = 4
private val NarrowestLane = Length.inches(0, 1, 8)
private val WidestLane = Length.inches(0, 1, 2)
private val FineStreak = Length.inches(0, 1, 32)
private val CoarseStreak = Length.inches(0, 3, 32)
private val ShortestStreak = Length.inches(8)
private val LongestStreak = Length.inches(48)
private val LongestBreak = Length.inches(6)
private val Bend = Length.inches(4)
private val Wave = Length.inches(44)
private val MostDrift = Length.inches(0, 1, 8)

fun Wood.sampleOf(board: Rect): List<SceneElement> =
    listOf(
        SceneElement.Fill(board, color),
        Grain(board.corners(Edge.LEFT), Axis.VERTICAL, grain, seed = 0),
    )
