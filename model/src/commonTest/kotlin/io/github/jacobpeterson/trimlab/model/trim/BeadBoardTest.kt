package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.rangeOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BeadBoardTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val beadBoard = BeadBoard.forWall(wall)

    @Test
    fun aNewBeadBoardUsesThreeAndAHalfInchBoardsWithACentreBeadHalfwayUpTheWall() {
        assertEquals(
            BeadBoard(
                beadSpacing = Length.inches(1, 3, 4),
                boardWidth = Length.inches(3, 1, 2),
                capHeight = Length.inches(1, 1, 2),
                region = Region.BELOW_RAIL,
                top = Length.inches(48),
            ),
            beadBoard,
        )
        assertEquals(beadBoard, TrimKind.BEAD_BOARD.forWall(wall))
    }

    @Test
    fun eachMeasurementChangesItsOwnValue() {
        assertEquals(
            Length.inches(2),
            beadBoard.withMeasurement(Measurement.BEAD_SPACING, Length.inches(2))?.beadSpacing,
        )
        assertEquals(Length.inches(5), beadBoard.withMeasurement(Measurement.BOARD_WIDTH, Length.inches(5))?.boardWidth)
        assertEquals(Length.inches(2), beadBoard.withMeasurement(Measurement.CAP_HEIGHT, Length.inches(2))?.capHeight)
        assertEquals(Length.inches(40), beadBoard.withMeasurement(Measurement.PANEL_HEIGHT, Length.inches(40))?.top)
        assertNull(beadBoard.withMeasurement(Measurement.BOARD_FACE, Length.inches(2)))
    }

    @Test
    fun beadSpacingAndBoardWidthRunAcrossTheWallAndTheCapUpTheRegion() {
        val design =
            WallDesign(
                wall,
                listOf(TrimLayer(LayerId("bead-board"), beadBoard, TrimLayer.DefaultColor)),
                UnitSystem.IMPERIAL,
            )

        assertEquals(Length.Zero..wall.width, design.rangeOf(LayerId("bead-board"), Measurement.BEAD_SPACING))
        assertEquals(Length.Zero..wall.width, design.rangeOf(LayerId("bead-board"), Measurement.BOARD_WIDTH))
        assertEquals(Length.Zero..Length.inches(48), design.rangeOf(LayerId("bead-board"), Measurement.CAP_HEIGHT))
    }
}
