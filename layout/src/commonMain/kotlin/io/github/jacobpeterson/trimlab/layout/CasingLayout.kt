package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.trim.Casing

internal fun Casing.around(opening: Opening): List<Pair<Rect, Part>> {
    val outer = outline(opening)
    val sides = if (opening.kind == OpeningKind.DOOR) Part.CASING_LEG else Part.CASING_SIDE
    return listOfNotNull(
        outer.copy(right = opening.left) to sides,
        outer.copy(left = opening.right) to sides,
        outer.copy(bottom = opening.top) to Part.CASING_HEAD,
        (outer.copy(top = opening.bottom) to Part.CASING_SILL).takeIf { opening.kind != OpeningKind.DOOR },
    )
}

internal fun Casing.outline(opening: Opening): Rect =
    Rect(
        left = opening.left - width,
        bottom = if (opening.kind == OpeningKind.DOOR) opening.bottom else opening.bottom - width,
        right = opening.right + width,
        top = opening.top + width,
    )
