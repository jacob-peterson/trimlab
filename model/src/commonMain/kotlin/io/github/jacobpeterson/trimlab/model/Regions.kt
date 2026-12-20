package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.Region

fun WallDesign.spanOf(region: Region): ClosedRange<Length>? {
    val floor = tallestBaseboard().coerceAtMost(wall.height)
    val ceiling = ceiling()
    val bottom =
        when (region) {
            Region.ABOVE_RAIL -> highestRailTop()?.coerceIn(floor, ceiling) ?: floor
            Region.BELOW_RAIL, Region.FULL_HEIGHT -> floor
        }
    val top =
        when (region) {
            Region.BELOW_RAIL -> lowestRailBottom()?.coerceIn(floor, ceiling) ?: ceiling
            Region.ABOVE_RAIL, Region.FULL_HEIGHT -> ceiling
        }
    return (bottom..top).takeIf { bottom < top }
}

fun WallDesign.ceiling(): Length =
    layers
        .mapNotNull { (it.spec as? Crown)?.takeIf { crown -> crown.drop > Length.Zero }?.bottomOn(wall) }
        .minOrNull()
        ?.coerceAtMost(wall.height)
        ?: wall.height

internal fun WallDesign.tallestBaseboard(): Length =
    layers.mapNotNull { (it.spec as? Baseboard)?.height }.maxOrNull()?.coerceAtLeast(Length.Zero) ?: Length.Zero

data class LowerWall(
    val top: Length,
    val color: Rgb,
)

fun WallDesign.lowerWall(): LowerWall? {
    val color = lowerWallColor ?: return null
    val top = lowestRailBottom()?.coerceIn(Length.Zero, wall.height) ?: return null
    return LowerWall(top, color)
}

fun WallDesign.hasRail(): Boolean = rails().isNotEmpty()

private fun WallDesign.rails(): List<ChairRail> =
    layers.mapNotNull {
        (it.spec as? ChairRail)?.takeIf { rail ->
            rail.railHeight >
                Length.Zero
        }
    }

internal fun WallDesign.lowestRailBottom(): Length? = rails().minOfOrNull { it.bottom }

internal fun WallDesign.highestRailTop(): Length? = rails().maxOfOrNull { it.top }
