package io.github.jacobpeterson.trimlab.measure

enum class WallTap(
    val onWall: Boolean,
) {
    LEFT(onWall = true),
    RIGHT(onWall = true),
    FLOOR(onWall = false),
    CEILING(onWall = true),
    ;

    companion object {
        fun after(taps: Int): WallTap? = entries.getOrNull(taps)

        fun points(
            taps: List<Vec3>,
            wallNormal: Vec3,
        ): WallPoints? =
            taps.takeIf { it.size == entries.size }?.let {
                WallPoints(it[LEFT.ordinal], it[RIGHT.ordinal], it[FLOOR.ordinal], it[CEILING.ordinal], wallNormal)
            }
    }
}
