package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec

internal fun TrimSpec.guidesFor(
    measurement: Measurement,
    wall: Wall,
): List<Guide> = standards.filter { it.measurement == measurement }.map { Guide.FromStandard(it, it.valueOn(wall)) }
