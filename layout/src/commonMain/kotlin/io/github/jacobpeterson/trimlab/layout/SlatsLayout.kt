package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.trimlab.model.trim.Slats

internal fun Slats.slatsByArea(
    region: Rect,
    stops: List<Rect>,
): Map<Rect, List<Rect>> = region.around(stops).associateWith { it.uprightsWithin(region, slatWidth, ::slatCountIn) }
