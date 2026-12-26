package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.scene.handles.HandleId

internal fun FurnishingSpec.withCornerAt(
    corner: HandleId.FurnishingCorner,
    to: Length,
): FurnishingSpec {
    val wide = if (corner.onLeft) right - to else to - left
    val resized = if (keepsShape) widenedTo(wide) else stretchedTo(wide, height)
    return resized.movedTo(
        left = if (corner.onLeft) right - resized.width else left,
        bottom = if (corner.onTop) bottom else top - resized.height,
    )
}

internal fun FurnishingSpec.withEdgeAt(
    edge: HandleId.FurnishingEdge,
    to: Length,
): FurnishingSpec {
    val resized = stretchedTo(width, if (edge.onTop) to - bottom else top - to)
    return resized.movedTo(left = left, bottom = if (edge.onTop) bottom else top - resized.height)
}
