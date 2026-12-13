package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length

/**
 * The bare wall that trim is hung on, as an exact [width] by [height].
 *
 * A wall is not checked when it is built: an impossible size is reported by
 * validation, so the editor can show a warning instead of crashing.
 */
data class Wall(val width: Length, val height: Length)
