package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.trimlab.model.trim.Slats

internal fun Slats.slatsIn(
    region: Rect,
    stops: List<Rect>,
): List<Rect> = region.around(stops).flatMap { it.uprightsWithin(region, slatWidth, ::slatCountIn) }
