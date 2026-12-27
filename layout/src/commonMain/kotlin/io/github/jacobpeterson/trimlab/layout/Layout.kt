package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.Wall

data class Layout(
    val wall: Wall,
    val pieces: List<Piece>,
    val openings: List<Opening> = emptyList(),
) {
    val bounds: Rect get() = wall.bounds
}

data class Piece(
    val layer: TrimLayer,
    val bounds: Rect,
    val part: Part = Part.RUN,
    val notches: List<Rect> = emptyList(),
    val cutShort: Boolean = false,
    val mirrored: Boolean = false,
    val uncut: Rect = bounds,
    val area: Rect? = null,
)

enum class Part {
    RUN,
    BOX,
    INNER_BOX,
    BACKING,
    BATTEN,
    SLAT,
    RAIL,
    BOARD,
    BEADED_BOARD,
    BEAD,
    CAP,
    CASING_LEG,
    CASING_SIDE,
    CASING_HEAD,
    CASING_SILL,
    MANTEL_LEG,
    MANTEL_HEADER,
    MANTEL_SHELF,
    SHELF,
    CABINET_BACK,
    CABINET_SIDE,
    CABINET_SHELF,
    CABINET_STILE,
    CABINET_RAIL,
    COUNTERTOP,
    DOOR_PANEL,
    DOOR_STILE,
    DOOR_RAIL,
    DOOR_PULL,
    SHELF_CONTENTS,
    TELEVISION,
    SPEAKER,
    SOUNDBAR,
    ART,
    SCONCE,
    VASE,
}

internal val Wall.bounds: Rect get() = Rect(Length.Zero, Length.Zero, width, height)
