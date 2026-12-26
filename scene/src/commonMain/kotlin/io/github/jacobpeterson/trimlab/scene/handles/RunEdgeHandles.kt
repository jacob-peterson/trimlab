package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Piece
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.runEdgeHandles(
    floor: Length,
    ceiling: Length,
    grid: Precision,
): List<Handle> {
    val step = Length(grid.stepTicks)
    val rails = pieces.filter { (it.layer.spec as? ChairRail)?.let { rail -> rail.railHeight > Length.Zero } == true }
    val baseboardTop = minOf(ceiling, rails.minOfOrNull { it.bounds.bottom } ?: ceiling)
    val crownBottom = maxOf(floor, rails.maxOfOrNull { it.bounds.top } ?: floor)
    return pieces.widestOfEachLayer().mapNotNull { piece ->
        when (val spec = piece.layer.spec) {
            is Baseboard -> {
                piece.edgeHandle(
                    HandleId.Of(piece.layer.id, Measurement.BASEBOARD_HEIGHT),
                    spec.height,
                    step..maxOf(step, baseboardTop),
                    grid,
                )
            }

            is Crown -> {
                val bottom = spec.bottomOn(wall)
                val highest = wall.height - step
                piece.edgeHandle(HandleId.CrownDrop(piece.layer.id), bottom, minOf(crownBottom, highest)..highest, grid)
            }

            else -> {
                null
            }
        }
    }
}

internal fun List<Piece>.widestOfEachLayer(): List<Piece> =
    groupBy { it.layer.id }.values.map { pieces -> pieces.maxBy { it.bounds.width } }

private fun Piece.edgeHandle(
    id: HandleId,
    edge: Length,
    range: ClosedRange<Length>,
    grid: Precision,
) = Handle(
    id = id,
    axis = Axis.VERTICAL,
    at = Point(bounds.left + bounds.width / 2, edge),
    value = edge,
    range = range,
    rules = SnapRules(grid),
)
