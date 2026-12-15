package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Piece
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.scene.SceneElement.Bevel
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Label

/**
 * Turns a [Layout] into a [Scene]: the wall, then each piece of trim, then the
 * dimension labels on top, and a handle for each chair rail. A wall with no
 * area draws nothing.
 */
class SceneBuilder(private val wallColor: Rgb = DefaultWallColor) {
    fun build(layout: Layout): Scene {
        val bounds = layout.bounds
        if (bounds.isEmpty) return Scene(bounds, emptyList())

        val elements = buildList {
            add(Fill(bounds, wallColor))
            layout.pieces.forEach { add(it.shape()) }
            add(Label(Point(bounds.left, bounds.bottom), Axis.HORIZONTAL, bounds.width))
            add(Label(Point(bounds.right, bounds.bottom), Axis.VERTICAL, bounds.height))
            layout.pieces.forEach { add(it.label()) }
        }
        val railFloor = layout.pieces
            .filter { it.layer.spec is Baseboard }
            .maxOfOrNull { it.bounds.top }
            ?: bounds.bottom
        val handles = layout.pieces.mapNotNull { it.heightHandle(railFloor, bounds.top) }
        return Scene(bounds, elements, handles)
    }

    private fun Piece.heightHandle(floor: Length, ceiling: Length): Handle? {
        val spec = layer.spec as? ChairRail ?: return null
        if (spec.railHeight <= Length.Zero) return null
        val below = spec.railHeight / 2
        val lowest = floor + below
        val highest = ceiling - spec.railHeight + below
        if (lowest > highest) return null
        return Handle(
            id = HandleId.ChairRailHeight(layer.id),
            axis = Axis.VERTICAL,
            at = Point(bounds.left + bounds.width / 2, spec.centerHeight),
            value = spec.centerHeight,
            range = lowest..highest,
        )
    }

    private fun Piece.shape(): SceneElement {
        val color = layer.color
        val edge = layer.spec.profile.edgeDivisor?.let { bounds.height / it }
        return if (edge == null || edge <= Length.Zero) {
            Fill(bounds, color)
        } else {
            Bevel(
                bounds,
                edge,
                light = color.toward(White, LIGHT_PERCENT),
                mid = color,
                dark = color.toward(Black, DARK_PERCENT),
            )
        }
    }

    private fun Piece.label(): Label {
        val height = when (val spec = layer.spec) {
            is Baseboard -> bounds.top
            is ChairRail -> spec.centerHeight.coerceIn(bounds.bottom, bounds.top)
        }
        return Label(Point(bounds.left, Length.Zero), Axis.VERTICAL, height)
    }

    companion object {
        val DefaultWallColor = Rgb(0xECE7DE)

        internal const val LIGHT_PERCENT = 40
        internal const val DARK_PERCENT = 30
    }
}

private val Profile.edgeDivisor: Int?
    get() = when (this) {
        Profile.FLAT -> null
        Profile.BEVELED -> 4
        Profile.ROUNDED -> 3
        Profile.COLONIAL -> 6
    }
