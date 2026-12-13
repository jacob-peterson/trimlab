package io.github.jacobpeterson.trimlab.model

/** Which system lengths are shown in. Stored lengths are exact either way. */
enum class UnitSystem {
    IMPERIAL,
    METRIC,
}

/** A [wall] and the way it is being trimmed. [units] only changes how lengths are displayed. */
data class WallDesign(val wall: Wall, val units: UnitSystem)
