package io.github.jacobpeterson.trimlab.data

import io.github.jacobpeterson.trimlab.measure.PhotoCorners
import io.github.jacobpeterson.trimlab.measure.PhotoPoint

internal fun PhotoCorners.toText(): String =
    listOf(topLeft, topRight, bottomRight, bottomLeft).joinToString(" ") { "${it.across},${it.down}" }

internal fun photoCornersFromText(text: String): PhotoCorners? {
    val points =
        text.split(" ").mapNotNull { point ->
            val sides = point.split(",").mapNotNull { it.toDoubleOrNull() }
            if (sides.size == 2) PhotoPoint(sides[0], sides[1]) else null
        }
    if (points.size != CORNERS) return null
    return PhotoCorners(topLeft = points[0], topRight = points[1], bottomRight = points[2], bottomLeft = points[3])
}

private const val CORNERS = 4
