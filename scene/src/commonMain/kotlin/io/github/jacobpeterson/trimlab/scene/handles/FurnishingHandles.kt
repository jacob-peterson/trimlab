package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.WallArt
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.furnishingHandles(grid: Precision): List<Handle> {
    val furnishings =
        pieces.mapNotNull { piece -> (piece.layer.spec as? FurnishingSpec)?.let { piece.layer.id to it } }.distinct()
    return furnishings.flatMap { (layer, furnishing) ->
        val others = furnishings.filter { it.first != layer }.map { it.second }
        listOfNotNull(
            slide(layer, furnishing, others, grid),
            rise(layer, furnishing, others, grid).takeUnless { furnishing.standsOnFloor },
            widen(layer, furnishing, grid),
        ).map { it.withMagnetsInRange() }
    }
}

private fun Layout.slide(
    layer: LayerId,
    furnishing: FurnishingSpec,
    others: List<FurnishingSpec>,
    grid: Precision,
): Handle {
    val half = furnishing.width / 2
    val offset = furnishing.centre - furnishing.grip
    val cabinets = pieces.mapNotNull { it.layer.spec as? BuiltIn }.distinct()
    val centres =
        openings.map { it.left + it.width / 2 } + others.map { it.centre } + cabinets.map { it.left + it.width / 2 }
    return Handle(
        id = HandleId.FurnishingPosition(layer),
        axis = Axis.HORIZONTAL,
        at = Point(furnishing.grip, furnishing.middle),
        value = furnishing.grip,
        range = half - offset..maxOf(half, bounds.width - half) - offset,
        rules =
            SnapRules(
                grid,
                listOf(Guide.FromGeometry(Geometry.CENTRED, bounds.width / 2 - offset)) +
                    centres.map { Guide.FromGeometry(Geometry.IN_LINE, it - offset) },
            ),
        span = furnishing.bottom..furnishing.top,
        crossing = HandleId.FurnishingHeight(layer).takeUnless { furnishing.standsOnFloor },
    )
}

private fun Layout.rise(
    layer: LayerId,
    furnishing: FurnishingSpec,
    others: List<FurnishingSpec>,
    grid: Precision,
): Handle {
    val eyeLevel =
        furnishing.eyeLevel?.let { Guide.FromGeometry(Geometry.EYE_LEVEL, it - furnishing.height / 2) }
    val surfaces =
        surfaces()
            .filter { furnishing.standsOnSurfaces }
            .map { Guide.FromGeometry(Geometry.STANDING, it) }
    val neighbours = others.map { it.middle - furnishing.height / 2 }
    return Handle(
        id = HandleId.FurnishingHeight(layer),
        axis = Axis.VERTICAL,
        at = Point(furnishing.grip, furnishing.bottom),
        value = furnishing.bottom,
        range = Length.Zero..maxOf(Length.Zero, bounds.height - furnishing.height),
        rules =
            SnapRules(
                grid,
                listOfNotNull(eyeLevel) + surfaces + neighbours.map { Guide.FromGeometry(Geometry.IN_LINE, it) },
            ),
        span = furnishing.left..furnishing.right,
        gripped = false,
    )
}

private val FurnishingSpec.eyeLevel: Length?
    get() =
        when (this) {
            is Television -> Television.EyeLevel
            is WallArt -> WallArt.GalleryHeight
            else -> null
        }

private val FurnishingSpec.standsOnSurfaces: Boolean
    get() = this is Vase || (this is WallArt && picture.isMirror)

private fun Layout.surfaces(): List<Length> =
    pieces.groupBy { it.layer.spec }.flatMap { (spec, parts) ->
        when (spec) {
            is Mantel -> listOf(parts.maxOf { it.bounds.top })
            is BuiltIn -> listOf(spec.top).filter { !spec.hasShelves }
            is Shelves -> spec.undersides.map { it + spec.thickness }
            else -> emptyList()
        }
    }

private fun Layout.widen(
    layer: LayerId,
    furnishing: FurnishingSpec,
    grid: Precision,
): Handle {
    val centre = furnishing.centre
    val room = minOf(centre, bounds.width - centre) * 2
    val widest = minOf(room, furnishing.mostWidth(bounds.height - furnishing.bottom) ?: room)
    val narrowest = centre + furnishing.leastWidth / 2
    val stock =
        if (furnishing is Television) {
            Television.StockScreens.sizes.map {
                Guide.FromStandard(Television.StockScreens, centre + furnishing.withScreen(it).width / 2)
            }
        } else {
            emptyList()
        }
    return Handle(
        id = HandleId.FurnishingWidth(layer),
        axis = Axis.HORIZONTAL,
        at = Point(furnishing.right, furnishing.middle),
        value = furnishing.right,
        range = narrowest..maxOf(narrowest, centre + widest / 2),
        rules = SnapRules(grid, stock),
        span = furnishing.bottom..furnishing.top,
    )
}
