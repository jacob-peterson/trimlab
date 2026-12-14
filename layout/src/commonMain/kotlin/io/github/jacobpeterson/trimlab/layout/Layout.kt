package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.Wall

/** Every piece of trim placed on [wall], in the order the layers are drawn. */
data class Layout(val wall: Wall, val pieces: List<Piece>) {
    val bounds: Rect get() = wall.bounds
}

data class Piece(val layer: TrimLayer, val bounds: Rect)

internal val Wall.bounds: Rect get() = Rect(Length.Zero, Length.Zero, width, height)
