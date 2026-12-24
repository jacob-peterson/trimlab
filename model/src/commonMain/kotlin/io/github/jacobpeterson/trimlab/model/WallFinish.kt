package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length

enum class WallFinish(
    val wallpaperRepeat: Length? = null,
) {
    PAINT,
    LIMEWASH,
    STRIPES(wallpaperRepeat = Length.Zero),
    TRELLIS(wallpaperRepeat = Length.inches(9)),
    LEAVES(wallpaperRepeat = Length.inches(18)),
    GRASSCLOTH(wallpaperRepeat = Length.Zero),
}
