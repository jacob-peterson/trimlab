package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Molding
import io.github.jacobpeterson.trimlab.scene.SceneElement.Polygon
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Binding(
    val cover: Rgb,
    val lettering: Rgb,
    val look: Look,
)

private enum class Look { PLAIN, BANDED, LABELLED, TITLED }

internal fun Random.books(
    room: Room,
    width: Double,
): Group {
    val tallest = minOf(room.height * TALLEST_SHARE, TALLEST_BOOK)
    val leaning = if (nextInt(ONE_LEANS_IN) == 0) leaning(tallest) else null
    val upright = upright(width - (leaning?.width ?: 0.0), tallest)
    val across = upright.sumOf { it.width }
    val lefts = upright.runningFold(0.0) { left, book -> left + book.width }
    return Group(lefts.zip(upright + listOfNotNull(leaning)), across + (leaning?.width ?: 0.0))
}

private fun Random.upright(
    width: Double,
    tallest: Double,
): List<Thing> {
    val books = mutableListOf<Thing>()
    var left = width
    while (true) {
        val volumes = if (nextInt(ONE_SET_IN) == 0) nextInt(SMALLEST_SET, LARGEST_SET + 1) else 1
        val thick = within(Thickness)
        val tall = tallest * within(Tallness)
        val binding = binding()
        repeat(volumes) {
            if (thick > left) return books
            books += Thing(thick, tall) { it.spine(binding, Edge.LEFT) }
            left -= thick
        }
    }
}

private fun Random.leaning(tallest: Double): Thing {
    val tall = tallest * within(LeaningTallness)
    val thick = within(Thickness)
    val lean = within(Lean)
    val binding = binding()

    fun Rect.tilted(
        from: Double,
        to: Double,
    ): List<Point> {
        val foot = Point(right - thick.inches.shareOf(cos(lean)), bottom)
        return listOf(Spot(0.0, from), Spot(0.0, to), Spot(thick, to), Spot(thick, from)).map {
            foot.offset(it.turned(lean), Length.inches(1))
        }
    }
    return Thing(
        width = thick * cos(lean) + tall * sin(lean),
        height = tall * cos(lean) + thick * sin(lean),
        outline = { it.tilted(0.0, tall) },
    ) { area ->
        listOf(Polygon(area.tilted(0.0, tall), binding.cover.toward(Black, LEANING_SHADE))) +
            BandPlaces.map { Polygon(area.tilted(tall * it, tall * it + BAND), binding.lettering) }
    }
}

internal fun Random.stack(
    room: Room,
    most: Int,
): Group {
    val widest = minOf(room.width * WIDEST_STACK_SHARE, within(BookLength))
    var lift = 0.0
    val books =
        List(nextInt(2, most + 1)) {
            val thick = within(Thickness)
            val long = widest * within(StackedLength)
            val binding = binding()
            val offset = (widest - long) * nextDouble()
            val book = Thing(long, thick, lift) { it.spine(binding, Edge.TOP) }
            lift += thick
            offset to book
        }
    return Group(books, widest)
}

private fun Random.binding(): Binding {
    val cover = Covers.random(this)
    val lettering = if (cover.brightness > PALE) DarkInk else Gilt
    return Binding(cover, lettering, Look.entries.random(this))
}

private fun Rect.spine(
    binding: Binding,
    from: Edge,
): List<SceneElement> {
    val lies = from == Edge.TOP
    val trim =
        when (binding.look) {
            Look.PLAIN -> emptyList()
            Look.BANDED -> BandPlaces.map { it to it + BAND_SHARE }
            Look.LABELLED -> listOf(LABEL_FROM to LABEL_TO)
            Look.TITLED -> listOf(TITLE_FROM to TITLE_TO)
        }
    val inset = if (binding.look == Look.TITLED) TITLE_INSET else 0.0
    return listOf(Molding(corners(from), from, binding.cover, Sheen.EGGSHELL, SpineRound)) +
        trim.map { (start, end) ->
            val (low, high) =
                if (lies) Spot(start, inset) to Spot(end, 1 - inset) else Spot(inset, start) to Spot(1 - inset, end)
            val (near, far) = at(low) to at(high)
            Fill(Rect(near.x, near.y, far.x, far.y), binding.lettering)
        }
}

private val Covers =
    listOf(
        0x6E2F2B,
        0x8A4B36,
        0x2F4156,
        0x4E6478,
        0x3E5344,
        0x6F7B5E,
        0xB98B4E,
        0xC9A878,
        0xE4D8C1,
        0xEFE8DA,
        0xD5C6AC,
        0x5A4334,
        0x3A3532,
        0x9A7B62,
        0x7A3E48,
    ).map(::Rgb)
private val Gilt = Rgb(0xCBA766)
private val DarkInk = Rgb(0x5B4B3C)
private val SpineRound = HalfRound.map { it.copy(depth = it.depth * SPINE_ROUNDNESS) }
private val Thickness = 0.75..1.7
private val Tallness = 0.7..1.0
private val LeaningTallness = 0.7..0.85
private val Lean = 0.14..0.24
private val BookLength = 8.5..10.5
private val StackedLength = 0.8..1.0
private val BandPlaces = listOf(0.14, 0.82)
private const val SPINE_ROUNDNESS = 0.45
private const val TALLEST_SHARE = 0.88
private const val TALLEST_BOOK = 11.0
private const val WIDEST_STACK_SHARE = 0.8
private const val ONE_SET_IN = 4
private const val SMALLEST_SET = 3
private const val LARGEST_SET = 5
private const val ONE_LEANS_IN = 2
private const val LEANING_SHADE = 8
private const val PALE = 0.6
private const val BAND = 0.25
private const val BAND_SHARE = 0.025
private const val LABEL_FROM = 0.6
private const val LABEL_TO = 0.8
private const val TITLE_FROM = 0.34
private const val TITLE_TO = 0.8
private const val TITLE_INSET = 0.42
