package io.github.jacobpeterson.trimlab.model

enum class Measurement {
    BASEBOARD_HEIGHT,
    RAIL_CENTER_HEIGHT,
    RAIL_HEIGHT,
    CROWN_DROP,
    SIDE_MARGIN,
    BOX_GAP,
    TOP_MARGIN,
    BOTTOM_MARGIN,
    MOLDING_WIDTH,
    PANEL_HEIGHT,
    BATTEN_WIDTH,
    BATTEN_SPACING,
    TOP_RAIL_HEIGHT,
    CAP_HEIGHT,
    BOARD_FACE,
    BOARD_GAP,
    BEAD_SPACING,
    BOARD_WIDTH,
    SLAT_WIDTH,
    SLAT_GAP,
    ROW_SPACING,
    CASING_WIDTH,
    MANTEL_LEG_WIDTH,
    MANTEL_RISE,
    SHELF_THICKNESS,
    SHELF_OVERHANG,
    SHELF_DEPTH,
    SHELF_WIDTH,
    SHELF_GAP,
    SHELVES_FROM_LEFT,
    SHELVES_FROM_FLOOR,
    BUILT_IN_WIDTH,
    BUILT_IN_HEIGHT,
    CABINET_HEIGHT,
    CABINET_DEPTH,
    BUILT_IN_FROM_LEFT,
    SCREEN_SIZE,
    FURNISHING_GAP,
    FURNISHING_WIDTH,
    FURNISHING_HEIGHT,
    FURNISHING_FROM_LEFT,
    FURNISHING_FROM_FLOOR,
    ;

    val isPosition: Boolean
        get() =
            this in
                setOf(
                    SHELVES_FROM_LEFT,
                    SHELVES_FROM_FLOOR,
                    BUILT_IN_FROM_LEFT,
                    FURNISHING_FROM_LEFT,
                    FURNISHING_FROM_FLOOR,
                )
}
