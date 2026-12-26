package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length

enum class UnitSystem {
    IMPERIAL,
    METRIC,
}

data class WallDesign(
    val wall: Wall,
    val layers: List<TrimLayer>,
    val units: UnitSystem,
    val wallColor: Rgb = DefaultWallColor,
    val lowerWallColor: Rgb? = null,
    val wallSheen: Sheen = Sheen.EGGSHELL,
    val openings: List<Opening> = emptyList(),
    val wallOverPhoto: Boolean = true,
    val photoLight: PhotoLight = PhotoLight.AUTO,
    val wallFinish: WallFinish = WallFinish.PAINT,
    val lowerWallFinish: WallFinish = WallFinish.PAINT,
) {
    fun layer(id: LayerId): TrimLayer? = layers.firstOrNull { it.id == id }

    fun opening(id: OpeningId): Opening? = openings.firstOrNull { it.id == id }

    val isBlank: Boolean get() = layers.isEmpty() && openings.isEmpty()

    fun cleared(): WallDesign = WallDesign(wall, emptyList(), units)

    companion object {
        val DefaultWallColor = Rgb(0xECE7DE)
        private val StartingWall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))

        fun blank(units: UnitSystem = UnitSystem.IMPERIAL) = WallDesign(StartingWall, emptyList(), units)
    }
}
