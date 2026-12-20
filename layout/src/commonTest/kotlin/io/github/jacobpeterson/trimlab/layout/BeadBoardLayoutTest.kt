package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BeadBoardLayoutTest {
    private val wall = Wall(width = Length.inches(24), height = Length.inches(60))
    private val beadBoard =
        BeadBoard(beadSpacing = Length.inches(2), boardWidth = Length.inches(6), capHeight = Length.inches(1))
    private val base = Baseboard(Length.inches(4))
    private val rail = ChairRail(centerHeight = Length.inches(36), railHeight = Length.inches(2))

    private fun design(
        vararg specs: TrimSpec,
        wall: Wall = this.wall,
    ) = WallDesign(
        wall,
        specs.mapIndexed { i, spec -> TrimLayer(LayerId("layer-$i"), spec, TrimLayer.DefaultColor) },
        UnitSystem.IMPERIAL,
    )

    private fun parts(
        design: WallDesign,
        part: Part,
    ) = design
        .layout()
        .pieces
        .filter { it.part == part }
        .map { it.bounds }

    private fun rect(
        left: Long,
        bottom: Long,
        right: Long,
        top: Long,
    ) = Rect(Length.inches(left), Length.inches(bottom), Length.inches(right), Length.inches(top))

    private fun centres(beads: List<Rect>) = beads.map { it.left + it.width / 2 }

    @Test
    fun boardsStandOnTheBaseboardUnderACapBelowTheRail() {
        val design = design(base, rail, beadBoard)

        assertEquals(List(4) { rect(6L * it, 4, 6L * it + 6, 34) }, parts(design, Part.BEADED_BOARD))
        assertEquals(listOf(rect(0, 34, 24, 35)), parts(design, Part.CAP))
    }

    @Test
    fun eachBoardHasABeadEveryBeadSpacingButNotAtItsEdges() {
        val beads = parts(design(base, rail, beadBoard), Part.BEAD)

        assertEquals(listOf(2L, 4, 8, 10, 14, 16, 20, 22).map { Length.inches(it) }, centres(beads))
        assertTrue(
            beads.all {
                it.bottom == Length.inches(4) && it.top == Length.inches(34) &&
                    it.width == Length.inches(0, 1, 8)
            },
        )
    }

    @Test
    fun aWallThatIsNotAWholeNumberOfBoardsRipsBothEndBoardsEqually() {
        val design = design(beadBoard, wall = wall.copy(width = Length.inches(26)))

        assertEquals(
            listOf(Length.inches(4), Length.inches(6), Length.inches(6), Length.inches(6), Length.inches(4)),
            parts(design, Part.BEADED_BOARD).map { it.width },
        )
    }

    @Test
    fun aRippedFirstBoardKeepsItsBeadsMeasuredFromItsUncutEdge() {
        val beads = parts(design(beadBoard, wall = wall.copy(width = Length.inches(26))), Part.BEAD)

        assertEquals(listOf(Length.inches(2)), centres(beads).filter { it < Length.inches(4) })
        assertEquals(listOf(Length.inches(24)), centres(beads).filter { it > Length.inches(22) })
    }

    @Test
    fun aWallNarrowerThanOneBoardIsOneRippedBoard() {
        val design = design(beadBoard, wall = wall.copy(width = Length.inches(5)))

        assertEquals(listOf(rect(0, 0, 5, 59)), parts(design, Part.BEADED_BOARD))
        assertEquals(listOf(2L, 4).map { Length.inches(it) }, centres(parts(design, Part.BEAD)))
    }

    @Test
    fun theBoardsSitBehindTheBeadsAndTheCapInFront() {
        assertEquals(
            List(4) { Part.BEADED_BOARD } + List(8) { Part.BEAD } + Part.CAP,
            design(beadBoard).layout().pieces.map { it.part },
        )
    }
}
