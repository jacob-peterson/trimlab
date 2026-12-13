package io.github.jacobpeterson.trimlab.model

/** Which system lengths are shown in. Stored lengths are exact either way. */
enum class UnitSystem {
    IMPERIAL,
    METRIC,
}

/**
 * A [wall] and the [layers] of trim on it, listed from the bottom of the stack
 * up. [units] only changes how lengths are displayed.
 */
data class WallDesign(val wall: Wall, val layers: List<TrimLayer>, val units: UnitSystem)
