package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.Wood

enum class TrimKind(
    val slug: String,
) {
    BASEBOARD("baseboard"),
    CHAIR_RAIL("chair-rail"),
    CROWN("crown"),
    PICTURE_FRAME("picture-frame"),
    BOARD_AND_BATTEN("board-and-batten"),
    SHIPLAP("shiplap"),
    BEAD_BOARD("bead-board"),
    SLATS("slats"),
    GRID_PANEL("grid-panel"),
    CASING("casing"),
    MANTEL("mantel"),
    SHELVES("shelves"),
    BUILT_IN("built-in"),
    TELEVISION("television"),
    SPEAKERS("speakers"),
    ;

    val mayRepeat: Boolean get() = this == BUILT_IN || this == SPEAKERS

    val usualFinish: Finish?
        get() =
            when (this) {
                SLATS, SHELVES -> Wood.NATURAL_OAK
                TELEVISION, SPEAKERS -> MatteBlack
                else -> null
            }

    fun forWall(wall: Wall): TrimSpec =
        when (this) {
            BASEBOARD -> Baseboard.forWall(wall)
            CHAIR_RAIL -> ChairRail.forWall(wall)
            CROWN -> Crown.forWall(wall)
            PICTURE_FRAME -> PictureFrame.forWall(wall)
            BOARD_AND_BATTEN -> BoardAndBatten.forWall(wall)
            SHIPLAP -> Shiplap.forWall(wall)
            BEAD_BOARD -> BeadBoard.forWall(wall)
            SLATS -> Slats.forWall(wall)
            GRID_PANEL -> GridPanel.forWall(wall)
            CASING -> Casing.forWall(wall)
            MANTEL -> Mantel.of(MantelStyle.SURROUND)
            SHELVES -> Shelves.forWall(wall)
            BUILT_IN -> BuiltIn.forWall(wall)
            TELEVISION -> Television.forWall(wall)
            SPEAKERS -> Speakers.forWall(wall)
        }
}

private val MatteBlack = Finish.Painted(Rgb(0x1F1F21), Sheen.SATIN)
