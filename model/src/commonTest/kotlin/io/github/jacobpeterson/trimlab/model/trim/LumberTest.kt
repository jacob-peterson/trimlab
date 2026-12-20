package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LumberTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))

    @Test
    fun nominalBoardsAreNamedByTheirActualFace() {
        assertEquals(Lumber.ONE_BY_THREE, Lumber.withFace(Length.inches(2, 1, 2)))
        assertEquals("1×4", Lumber.withFace(Length.inches(3, 1, 2))?.nominal)
        assertNull(Lumber.withFace(Length.inches(3)))
    }

    @Test
    fun boardAndBattenTakesItsBattenRailAndCapFromStockLumber() {
        val spec = BoardAndBatten.forWall(wall)

        assertEquals(
            mapOf(
                Measurement.BATTEN_WIDTH to listOf("1×2", "1×3", "1×4"),
                Measurement.TOP_RAIL_HEIGHT to listOf("1×3", "1×4", "1×6"),
            ),
            spec.stockSizes.filterKeys { it != Measurement.CAP_HEIGHT }.mapValues { (_, sizes) ->
                sizes.map { Lumber.withFace(it)?.nominal }
            },
        )
        assertEquals(
            listOf(Length.inches(0, 3, 4), Length.inches(1, 1, 2), Length.inches(2, 1, 2)),
            spec.stockSizes[Measurement.CAP_HEIGHT],
        )
        assertEquals(Lumber.ONE_BY_THREE.face, spec.battenWidth)
        assertEquals(Lumber.ONE_BY_FOUR.face, spec.topRailHeight)
        assertEquals(Length.inches(0, 3, 4), spec.capHeight)
    }

    @Test
    fun pictureFrameMoldingComesInPanelMoldingWidths() {
        assertEquals(
            listOf(Length.inches(0, 3, 4), Length.inches(1, 1, 4), Length.inches(1, 5, 8), Length.inches(2, 1, 4)),
            PictureFrame.forWall(wall).stockSizes[Measurement.MOLDING_WIDTH],
        )
        assertEquals(Length.inches(1, 1, 4), PictureFrame.forWall(wall).moldingWidth)
    }

    @Test
    fun shiplapGapsRunFromASixteenthToAQuarter() {
        assertEquals(
            listOf(Length.inches(0, 1, 16), Length.inches(0, 1, 8), Length.inches(0, 3, 16), Length.inches(0, 1, 4)),
            Shiplap.forWall(wall).stockSizes[Measurement.BOARD_GAP],
        )
        assertEquals(Length.inches(0, 1, 8), Shiplap.forWall(wall).gap)
    }

    @Test
    fun beadBoardsCapIsAnEdgeOnOneByTwoByDefault() {
        assertEquals(Lumber.ONE_BY_TWO.face, BeadBoard.forWall(wall).capHeight)
        assertEquals(
            listOf(Measurement.CAP_HEIGHT),
            BeadBoard
                .forWall(wall)
                .stockSizes.keys
                .toList(),
        )
    }

    private val TrimSpec.stockSizes: Map<Measurement, List<Length>>
        get() = standards.filterIsInstance<Standard.StockSizes>().associate { it.measurement to it.sizes }
}
