package io.github.jacobpeterson.trimlab.cutlist

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.lowerWall

data class Limewash(
    val color: Rgb,
    val surfaces: List<Surface>,
)

data class Wallpaper(
    val pattern: WallFinish,
    val color: Rgb,
    val rolls: Int,
    val surfaces: List<Surface>,
)

data class Masonry(
    val material: WallFinish,
    val color: Rgb,
    val squareInches: Double,
    val surfaces: List<Surface>,
)

val WallpaperRollWidth: Length = Length.inches(20, 1, 2)

val WallpaperRollLength: Length = Length.feetAndInches(33)

internal data class WallArea(
    val surface: Surface,
    val color: Rgb,
    val finish: WallFinish,
    val rect: Rect,
)

internal fun WallDesign.wallAreas(): List<WallArea> {
    val lower = lowerWall()
    val whole = Rect(Length.Zero, Length.Zero, wall.width, wall.height)
    val rail = lower?.top ?: Length.Zero
    return listOfNotNull(
        WallArea(Surface.Wall, wallColor, wallFinish, whole.copy(bottom = rail)),
        lower?.let { WallArea(Surface.LowerWall, it.color, it.finish, whole.copy(top = rail)) },
    )
}

fun WallDesign.limewashes(): List<Limewash> =
    wallAreas()
        .filter { it.finish == WallFinish.LIMEWASH }
        .groupBy({ it.color }, { it.surface })
        .map { (color, surfaces) -> Limewash(color, surfaces) }

fun WallDesign.wallpapers(): List<Wallpaper> =
    wallAreas()
        .filter { it.finish.wallpaperRepeat != null && !it.rect.isEmpty }
        .groupBy { it.finish to it.color }
        .map { (paper, areas) ->
            val (pattern, color) = paper
            Wallpaper(pattern, color, rollsFor(wall.width, areas), areas.map { it.surface })
        }

fun WallDesign.masonry(): List<Masonry> {
    val holes = openings.map { Rect(it.left, it.bottom, it.right, it.top) }
    return wallAreas()
        .filter { it.finish.masonry && !it.rect.isEmpty }
        .groupBy { it.finish to it.finish.colorOver(it.color) }
        .map { (finish, areas) ->
            val (material, color) = finish
            val covered =
                areas.flatMap { area ->
                    holes.fold(listOf(area.rect)) { kept, hole -> kept.flatMap { it.minus(hole) } }
                }
            Masonry(material, color, covered.sumOf { it.squareInches }, areas.map { it.surface })
        }
}

private val Rect.squareInches: Double
    get() = width.ticks.toDouble() / OneInch.ticks * (height.ticks.toDouble() / OneInch.ticks)

private fun rollsFor(
    width: Length,
    areas: List<WallArea>,
): Int {
    val strips = width.dividedUpBy(WallpaperRollWidth)
    val lengths = areas.flatMap { area -> List(strips) { area.stripLength() } }.sortedDescending()
    val left = mutableListOf<Length>()
    lengths.forEach { strip ->
        val roll = left.indexOfFirst { it >= strip }
        if (roll >= 0) left[roll] -= strip else left += WallpaperRollLength - strip
    }
    return left.size
}

private fun WallArea.stripLength(): Length {
    val repeat = finish.wallpaperRepeat ?: Length.Zero
    val matched = if (repeat > Length.Zero) repeat * rect.height.dividedUpBy(repeat) else rect.height
    return matched + TrimmedOff
}

private fun Length.dividedUpBy(part: Length): Int = ((ticks + part.ticks - 1) / part.ticks).toInt()

private val OneInch = Length.inches(1)
private val TrimmedOff = Length.inches(4)
