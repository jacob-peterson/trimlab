package io.github.jacobpeterson.trimlab.cutlist

import io.github.jacobpeterson.trimlab.layout.layout
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec

sealed interface Surface {
    data object Wall : Surface

    data object LowerWall : Surface

    data class Layer(
        val id: LayerId,
    ) : Surface

    data class Opening(
        val id: OpeningId,
    ) : Surface
}

data class Paint(
    val color: Rgb,
    val sheen: Sheen,
    val surfaces: List<Surface>,
)

data class WoodFinish(
    val wood: Wood,
    val surfaces: List<Surface>,
)

fun WallDesign.paints(): List<Paint> {
    val painted =
        wallAreas()
            .filter {
                it.finish == WallFinish.PAINT || it.finish == WallFinish.PAINTED_BRICK
            }.map { Triple(it.color, wallSheen, it.surface) } +
            cutLayers()
                .filter { it.finish is Finish.Painted }
                .map { Triple(it.color, it.sheen, Surface.Layer(it.id)) } +
            openings
                .filter {
                    it.kind.painted || it.borderFinish == WallFinish.PAINTED_BRICK
                }.map { Triple(it.color, it.sheen, Surface.Opening(it.id)) }
    return painted
        .groupBy({ (color, sheen) -> color to sheen }, { it.third })
        .map { (paint, surfaces) -> Paint(paint.first, paint.second, surfaces) }
}

fun WallDesign.woodFinishes(): List<WoodFinish> =
    cutLayers()
        .groupBy { it.finish as? Wood }
        .mapNotNull { (wood, layers) -> wood?.let { WoodFinish(it, layers.map { Surface.Layer(it.id) }) } }

private fun WallDesign.cutLayers(): List<TrimLayer> {
    val cut = layout().pieces.mapTo(mutableSetOf()) { it.layer.id }
    return layers.filter { it.id in cut && it.spec !is FurnishingSpec }
}
