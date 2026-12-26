package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.DesignProblem.Side
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.GridPanel
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.RunSpec
import io.github.jacobpeterson.trimlab.model.trim.Slats

fun WallDesign.validate(): List<DesignProblem> =
    buildList {
        if (wall.width <= Length.Zero || wall.height <= Length.Zero) {
            add(DesignProblem.WallSizeNotPositive(wall))
        }
        layers
            .groupBy { it.id }
            .filterValues { it.size > 1 }
            .keys
            .forEach { add(DesignProblem.DuplicateLayerId(it)) }
        layers.forEach { addAll(it.validateOn(wall)) }
        addAll(railOverlaps())
        addAll(crownOverlaps())
        addAll(smallBoxes())
        addAll(crampedBattens())
        addAll(misplacedMantels())
        addAll(misplacedShelves())
        addAll(misplacedBuiltIns())
        addAll(misplacedFurnishings())
        addAll(misplacedOpenings())
        addAll(overlappingOpenings())
    }

private fun WallDesign.misplacedMantels(): List<DesignProblem> =
    layers.flatMap { layer ->
        val mantel = layer.spec as? Mantel ?: return@flatMap emptyList()
        val fireplaces = openings.filter { it.kind == OpeningKind.FIREPLACE }
        val clearance = fireplaces.minOfOrNull { it.tileBorder + mantel.rise } ?: return@flatMap emptyList()
        val overshoot = fireplaces.maxOf { it.top } + mantel.height - wall.height
        listOfNotNull(
            DesignProblem
                .ShelfTooCloseToFire(layer.id, Mantel.ShelfClearance)
                .takeIf { clearance < Mantel.ShelfClearance },
            DesignProblem
                .LayerOutOfBounds(layer.id, Side.TOP, overshoot)
                .takeIf { overshoot > Length.Zero },
        )
    }

private fun WallDesign.misplacedOpenings(): List<DesignProblem> =
    openings.mapNotNull { opening ->
        when {
            opening.width <= Length.Zero || opening.height <= Length.Zero -> {
                DesignProblem.OpeningSizeNotPositive(opening.id)
            }

            opening.isBeside(wall) || opening.bottom < Length.Zero || opening.top > wall.height -> {
                DesignProblem.OpeningOutsideWall(opening.id)
            }

            else -> {
                null
            }
        }
    }

private fun Opening.isBeside(wall: Wall): Boolean =
    if (kind.mayRunPastTheWall) {
        right <= Length.Zero || left >= wall.width
    } else {
        left < Length.Zero || right > wall.width
    }

private fun WallDesign.overlappingOpenings(): List<DesignProblem> =
    openings.flatMapIndexed { index, opening ->
        openings
            .drop(index + 1)
            .filter { it.overlaps(opening) }
            .map { DesignProblem.OpeningsOverlap(opening.id, it.id) }
    }

private fun WallDesign.smallBoxes(): List<DesignProblem> =
    layers.mapNotNull { layer ->
        val frame = layer.spec as? PictureFrame ?: return@mapNotNull null
        val span = spanOf(frame.region) ?: return@mapNotNull null
        val smallest = (frame.boxHeightsIn(span.endInclusive - span.start) + frame.boxWidthIn(wall.width)).min()
        DesignProblem.BoxTooSmall(layer.id, frame.moldingWidth).takeIf { smallest <= frame.moldingWidth * 2 }
    }

private fun WallDesign.crampedBattens(): List<DesignProblem> =
    layers.mapNotNull { layer ->
        val count =
            when (val spec = layer.spec) {
                is BoardAndBatten -> spec.battenCountIn(wall.width)
                is GridPanel -> spec.battenCountIn(wall.width)
                is Slats -> spec.slatCountIn(wall.width)
                else -> return@mapNotNull null
            }
        DesignProblem.BattensDoNotFit(layer.id).takeIf { count < 2 }
    }

private fun WallDesign.crownOverlaps(): List<DesignProblem> =
    layers.flatMap { crown ->
        val spec = crown.spec as? Crown
        if (spec == null || spec.drop <= Length.Zero) return@flatMap emptyList()
        layers
            .filter {
                val other = it.spec as? RunSpec ?: return@filter false
                other !is Crown && other.topOn(wall) > spec.bottomOn(wall) && other.topOn(wall) > other.bottomOn(wall)
            }.map { DesignProblem.CrownOverlaps(crown.id, it.id) }
    }

private fun WallDesign.railOverlaps(): List<DesignProblem> {
    val boards =
        layers.mapNotNull { layer ->
            (layer.spec as? Baseboard)?.takeIf { it.height > Length.Zero }?.let { layer.id to it }
        }
    return layers.flatMap { layer ->
        val rail = layer.spec as? ChairRail
        if (rail == null || rail.railHeight <= Length.Zero) return@flatMap emptyList()
        boards
            .filter { (_, board) -> rail.bottom < board.height && rail.top > Length.Zero }
            .map { (boardId, board) ->
                DesignProblem.RailOverlapsBaseboard(layer.id, boardId, rail.bottom, board.height)
            }
    }
}

private fun TrimLayer.validateOn(wall: Wall): List<DesignProblem> =
    buildList {
        spec.measurements.forEach { (measurement, value) ->
            if (value < Length.Zero || (value == Length.Zero && !measurement.isPosition)) {
                add(DesignProblem.MeasurementNotPositive(id, measurement))
            }
        }
        val run = spec as? RunSpec ?: return@buildList
        val top = run.topOn(wall)
        val bottom = run.bottomOn(wall)
        if (top <= bottom) return@buildList
        if (top > wall.height) {
            add(DesignProblem.LayerOutOfBounds(id, Side.TOP, top - wall.height))
        }
        if (bottom < Length.Zero) {
            add(DesignProblem.LayerOutOfBounds(id, Side.BOTTOM, -bottom))
        }
    }
