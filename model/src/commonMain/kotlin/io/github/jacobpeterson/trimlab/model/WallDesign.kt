package io.github.jacobpeterson.trimlab.model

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
) {
    fun layer(id: LayerId): TrimLayer? = layers.firstOrNull { it.id == id }

    companion object {
        val DefaultWallColor = Rgb(0xECE7DE)
    }
}
