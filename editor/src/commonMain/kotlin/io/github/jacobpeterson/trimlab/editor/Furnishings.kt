package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec

internal fun WallDesign.withFurnishing(
    id: LayerId,
    change: (FurnishingSpec) -> FurnishingSpec,
): WallDesign? = withSpec(id) { (it as? FurnishingSpec)?.let(change) }
