package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle

internal fun Mantel.around(opening: Opening): List<Pair<Rect, Part>> {
    val shelf = shelf(opening) to Part.MANTEL_SHELF
    val body = body(opening)
    return when (style) {
        MantelStyle.SURROUND -> {
            listOf(
                body.copy(right = opening.left, top = opening.top) to Part.MANTEL_LEG,
                body.copy(left = opening.right, top = opening.top) to Part.MANTEL_LEG,
                body.copy(bottom = opening.top) to Part.MANTEL_HEADER,
                shelf,
            )
        }

        MantelStyle.BEAM -> {
            listOf(shelf)
        }
    }
}

internal fun Mantel.outlines(opening: Opening): List<Rect> = listOf(body(opening), shelf(opening))

private fun Mantel.body(opening: Opening): Rect =
    when (style) {
        MantelStyle.SURROUND -> {
            Rect(opening.left - legWidth, opening.bottom, opening.right + legWidth, opening.top + rise)
        }

        MantelStyle.BEAM -> {
            Rect(opening.left, opening.bottom, opening.right, opening.top)
        }
    }

private fun Mantel.shelf(opening: Opening): Rect {
    val bottom = opening.top + rise
    return Rect(opening.left - reach, bottom, opening.right + reach, bottom + shelfThickness)
}
