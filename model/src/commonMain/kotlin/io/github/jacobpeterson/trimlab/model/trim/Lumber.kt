package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length

enum class Lumber(
    val nominal: String,
    val face: Length,
) {
    ONE_BY_TWO("1×2", Length.inches(1, 1, 2)),
    ONE_BY_THREE("1×3", Length.inches(2, 1, 2)),
    ONE_BY_FOUR("1×4", Length.inches(3, 1, 2)),
    ONE_BY_SIX("1×6", Length.inches(5, 1, 2)),
    ONE_BY_EIGHT("1×8", Length.inches(7, 1, 4)),
    ;

    companion object {
        fun withFace(face: Length): Lumber? = entries.firstOrNull { it.face == face }
    }
}

internal val CapHeights: List<Length> = listOf(Length.inches(0, 3, 4), Lumber.ONE_BY_TWO.face, Lumber.ONE_BY_THREE.face)
