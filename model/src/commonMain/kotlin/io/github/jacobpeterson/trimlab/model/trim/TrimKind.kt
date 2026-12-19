package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.trimlab.model.Wall

enum class TrimKind(val slug: String) {
    BASEBOARD("baseboard"),
    CHAIR_RAIL("chair-rail"),
    CROWN("crown"),
    ;

    fun forWall(wall: Wall): TrimSpec = when (this) {
        BASEBOARD -> Baseboard.forWall(wall)
        CHAIR_RAIL -> ChairRail.forWall(wall)
        CROWN -> Crown.forWall(wall)
    }
}
