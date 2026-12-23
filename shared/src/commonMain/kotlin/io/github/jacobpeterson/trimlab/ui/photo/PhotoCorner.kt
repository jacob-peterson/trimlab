package io.github.jacobpeterson.trimlab.ui.photo

import io.github.jacobpeterson.trimlab.measure.PhotoCorners
import io.github.jacobpeterson.trimlab.measure.PhotoPoint

internal enum class PhotoCorner(
    val description: String,
) {
    TOP_LEFT("Top left corner"),
    TOP_RIGHT("Top right corner"),
    BOTTOM_RIGHT("Bottom right corner"),
    BOTTOM_LEFT("Bottom left corner"),
}

internal operator fun PhotoCorners.get(corner: PhotoCorner): PhotoPoint =
    when (corner) {
        PhotoCorner.TOP_LEFT -> topLeft
        PhotoCorner.TOP_RIGHT -> topRight
        PhotoCorner.BOTTOM_RIGHT -> bottomRight
        PhotoCorner.BOTTOM_LEFT -> bottomLeft
    }

internal fun PhotoCorners.moved(
    corner: PhotoCorner,
    across: Double,
    down: Double,
): PhotoCorners {
    val from = this[corner]
    val to = PhotoPoint((from.across + across).coerceIn(0.0, 1.0), (from.down + down).coerceIn(0.0, 1.0))
    return when (corner) {
        PhotoCorner.TOP_LEFT -> copy(topLeft = to)
        PhotoCorner.TOP_RIGHT -> copy(topRight = to)
        PhotoCorner.BOTTOM_RIGHT -> copy(bottomRight = to)
        PhotoCorner.BOTTOM_LEFT -> copy(bottomLeft = to)
    }
}

internal val PhotoCorners.holdAWall: Boolean get() = on(left = 0f, top = 0f, width = 1f, height = 1f).isUpright
