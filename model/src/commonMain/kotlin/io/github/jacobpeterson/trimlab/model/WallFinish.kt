package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length

enum class WallFinish(
    val wallpaperRepeat: Length? = null,
    val masonry: Boolean = false,
    val ownColor: Rgb? = null,
) {
    PAINT,
    LIMEWASH,
    STRIPES(wallpaperRepeat = Length.Zero),
    TRELLIS(wallpaperRepeat = Length.inches(9)),
    LEAVES(wallpaperRepeat = Length.inches(18)),
    GRASSCLOTH(wallpaperRepeat = Length.Zero),
    PAINTED_BRICK(masonry = true),
    WHITEWASHED_BRICK(masonry = true, ownColor = Rgb(0xD6CDC4)),
    RED_BRICK(masonry = true, ownColor = Rgb(0x966E5F)),
    STACKED_STONE(masonry = true, ownColor = Rgb(0x898074)),
    FIELDSTONE(masonry = true, ownColor = Rgb(0x978D80)),
    LIMESTONE(masonry = true, ownColor = Rgb(0xCEC4B2)),
    ;

    fun colorOver(paint: Rgb): Rgb = ownColor ?: paint
}
