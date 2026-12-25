package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.freshOpeningId
import io.github.jacobpeterson.trimlab.model.overlaps
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.scene.handles.snapGrid
import io.github.jacobpeterson.trimlab.scene.view.WallHole
import kotlin.math.roundToLong

internal fun WallDesign.withOpeningsAt(holes: List<WallHole>): WallDesign =
    holes.fold(this) { design, hole ->
        val kind = if (hole.reachesFloor) OpeningKind.DOORWAY else OpeningKind.WINDOW
        val left = wall.width.share(hole.left, units)
        val bottom = wall.height.share(hole.bottom, units)
        val opening =
            Opening(
                id = design.freshOpeningId(kind),
                kind = kind,
                left = left,
                width = wall.width.share(hole.right, units) - left,
                height = wall.height.share(hole.top, units) - bottom,
                bottom = bottom,
            )
        if (design.openings.any { it.overlaps(opening) }) design else design.copy(openings = design.openings + opening)
    }

internal fun WallDesign.stretchedTo(next: Wall): WallDesign {
    if (wall.width <= Length.Zero || wall.height <= Length.Zero) return copy(wall = next)

    fun across(place: Length) = next.width.share(place.ticks.toDouble() / wall.width.ticks, units)

    fun up(place: Length) = next.height.share(place.ticks.toDouble() / wall.height.ticks, units)
    return copy(
        wall = next,
        layers =
            layers.map { layer ->
                val shelves = layer.spec as? Shelves ?: return@map layer
                val left = across(shelves.left + shelves.width / 2) - shelves.width / 2
                layer.copy(spec = shelves.copy(left = left, bottom = up(shelves.bottom)))
            },
        openings =
            openings.map {
                if (it.kind == OpeningKind.OUTLET) {
                    it.copy(
                        left = across(it.left + it.width / 2) - it.width / 2,
                        bottom = up(it.bottom + it.height / 2) - it.height / 2,
                    )
                } else {
                    val left = across(it.left)
                    val bottom = up(it.bottom)
                    it.copy(
                        left = left,
                        bottom = bottom,
                        width = across(it.right) - left,
                        height = up(it.top) - bottom,
                    )
                }
            },
    )
}

private fun Length.share(
    part: Double,
    units: UnitSystem,
): Length {
    val place = Length((ticks * part).roundToLong()).roundTo(units.snapGrid)
    return if (part > 1) place else minOf(place, this)
}
