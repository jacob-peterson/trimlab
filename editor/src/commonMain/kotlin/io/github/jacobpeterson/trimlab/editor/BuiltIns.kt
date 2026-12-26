package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn

internal fun WallDesign.withBuiltIn(
    id: LayerId,
    change: (BuiltIn) -> BuiltIn,
): WallDesign? = withSpec(id) { (it as? BuiltIn)?.let(change) }
