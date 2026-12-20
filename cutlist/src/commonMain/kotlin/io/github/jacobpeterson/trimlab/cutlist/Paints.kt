package io.github.jacobpeterson.trimlab.cutlist

import io.github.jacobpeterson.trimlab.layout.layout
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.lowerWall

sealed interface Surface {
    data object Wall : Surface

    data object LowerWall : Surface

    data class Layer(
        val id: LayerId,
    ) : Surface
}

data class Paint(
    val color: Rgb,
    val sheen: Sheen,
    val surfaces: List<Surface>,
)

fun WallDesign.paints(): List<Paint> {
    val trimmed = layout().pieces.map { it.layer.id }.toSet()
    val painted =
        listOfNotNull(
            Triple(wallColor, wallSheen, Surface.Wall),
            lowerWall()?.let { Triple(it.color, wallSheen, Surface.LowerWall) },
        ) + layers.filter { it.id in trimmed }.map { Triple(it.color, it.sheen, Surface.Layer(it.id)) }
    return painted
        .groupBy({ (color, sheen) -> color to sheen }, { it.third })
        .map { (paint, surfaces) -> Paint(paint.first, paint.second, surfaces) }
}
