package io.github.jacobpeterson.trimlab.cutlist

import io.github.jacobpeterson.tapeline.Length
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

val WallpaperRollWidth: Length = Length.inches(20, 1, 2)

val WallpaperRollLength: Length = Length.feetAndInches(33)

internal data class WallArea(
    val surface: Surface,
    val color: Rgb,
    val finish: WallFinish,
    val height: Length,
)

internal fun WallDesign.wallAreas(): List<WallArea> {
    val lower = lowerWall()
    return listOfNotNull(
        WallArea(Surface.Wall, wallColor, wallFinish, wall.height - (lower?.top ?: Length.Zero)),
        lower?.let { WallArea(Surface.LowerWall, it.color, it.finish, it.top) },
    )
}

fun WallDesign.limewashes(): List<Limewash> =
    wallAreas()
        .filter { it.finish == WallFinish.LIMEWASH }
        .groupBy({ it.color }, { it.surface })
        .map { (color, surfaces) -> Limewash(color, surfaces) }

fun WallDesign.wallpapers(): List<Wallpaper> =
    wallAreas()
        .filter { it.finish.wallpaperRepeat != null && it.height > Length.Zero }
        .groupBy { it.finish to it.color }
        .map { (paper, areas) ->
            val (pattern, color) = paper
            Wallpaper(pattern, color, rollsFor(wall.width, areas), areas.map { it.surface })
        }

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
    val matched = if (repeat > Length.Zero) repeat * height.dividedUpBy(repeat) else height
    return matched + TrimmedOff
}

private fun Length.dividedUpBy(part: Length): Int = ((ticks + part.ticks - 1) / part.ticks).toInt()

private val TrimmedOff = Length.inches(4)
