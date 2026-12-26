package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect

sealed interface GripPlace {
    data object OnHandle : GripPlace

    data class Beside(
        val clearance: Length,
    ) : GripPlace

    data class AtCorner(
        val outline: Rect,
    ) : GripPlace

    data class Outside(
        val outline: Rect,
    ) : GripPlace
}
