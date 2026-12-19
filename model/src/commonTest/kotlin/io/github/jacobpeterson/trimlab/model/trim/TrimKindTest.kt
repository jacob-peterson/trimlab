package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.test.Test
import kotlin.test.assertEquals

class TrimKindTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))

    @Test
    fun eachKindMakesANewSpecOfItsOwnKind() {
        for (kind in TrimKind.entries) assertEquals(kind, kind.forWall(wall).kind)
    }

    @Test
    fun newTrimStartsFromItsStandards() {
        assertEquals(Baseboard(Length.inches(4, 1, 4)), TrimKind.BASEBOARD.forWall(wall))
        assertEquals(ChairRail(Length.feetAndInches(2, 8), Length.inches(2, 1, 2)), TrimKind.CHAIR_RAIL.forWall(wall))
        assertEquals(Crown(Length.inches(3, 5, 8)), TrimKind.CROWN.forWall(wall))
        assertEquals(PictureFrame.forWall(wall), TrimKind.PICTURE_FRAME.forWall(wall))
        assertEquals(BoardAndBatten.forWall(wall), TrimKind.BOARD_AND_BATTEN.forWall(wall))
        assertEquals(Shiplap.forWall(wall), TrimKind.SHIPLAP.forWall(wall))
    }
}
