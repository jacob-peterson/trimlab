package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PanelSegmentTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val four = Length.inches(4)
    private val frames =
        PictureFrame(
            boxCount = 4,
            sideMargin = four,
            gap = four,
            topMargin = four,
            bottomMargin = four,
            moldingWidth = Length.inches(1),
            region = Region.FULL_HEIGHT,
        )

    private fun layer(spec: TrimSpec) = TrimLayer(LayerId(spec.kind.slug), spec, Rgb(0xFFFFFF))

    private fun pieces(
        vararg specs: TrimSpec,
        openings: List<Opening>,
        of: TrimSpec = specs.first(),
    ): List<Piece> =
        WallDesign(wall, specs.map { layer(it) }, UnitSystem.IMPERIAL, openings = openings)
            .layout()
            .pieces
            .filter { it.layer.spec == of }

    private fun inches(
        left: Long,
        bottom: Long,
        right: Long,
        top: Long,
    ) = Rect(Length.inches(left), Length.inches(bottom), Length.inches(right), Length.inches(top))

    private val door = Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(48))

    @Test
    fun aDoorSplitsTheBoxesIntoSegmentsWithBoxesNearTheirBareWallWidth() {
        assertEquals(
            listOf(
                inches(4, 4, 44, 92),
                inches(88, 4, 112, 92),
                inches(116, 4, 140, 92),
                inches(48, 84, 84, 92),
            ),
            pieces(frames, openings = listOf(door)).map { it.bounds },
        )
    }

    @Test
    fun segmentsEndAtTheOutsideOfTheCasing() {
        val casing = Casing(Length.inches(2))

        assertEquals(
            listOf(
                inches(4, 4, 42, 92),
                inches(90, 4, 113, 92),
                inches(117, 4, 140, 92),
                inches(46, 86, 86, 92),
            ),
            pieces(frames, casing, openings = listOf(door)).map { it.bounds },
        )
    }

    @Test
    fun stackedRowsStayInRowOrderAcrossSegments() {
        val stacked = frames.copy(upperRowHeights = listOf(Length.inches(20)))

        assertEquals(
            listOf(
                inches(4, 4, 44, 64),
                inches(88, 4, 112, 64),
                inches(116, 4, 140, 64),
                inches(4, 68, 44, 88),
                inches(88, 68, 112, 88),
                inches(116, 68, 140, 88),
                inches(48, 84, 84, 88),
            ),
            pieces(stacked.copy(topMargin = Length.inches(8)), openings = listOf(door)).map { it.bounds },
        )
    }

    @Test
    fun aSegmentTooNarrowForABoxIsLeftBare() {
        val nearTheEnd = door.copy(left = Length.inches(6))
        val boxes = pieces(frames, openings = listOf(nearTheEnd)).map { it.bounds }

        assertTrue(boxes.none { it.left < Length.inches(6) })
        assertEquals(Length.inches(46), boxes.first().left)
    }

    @Test
    fun boxesFillTheWallOverAndUnderAWindow() {
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(48), height = Length.inches(36))

        assertEquals(
            listOf(inches(48, 4, 84, 32), inches(48, 76, 84, 92)),
            pieces(frames, openings = listOf(window)).filter { it.cutShort }.map { it.bounds }.sortedBy { it.bottom },
        )
    }

    @Test
    fun aWideWindowHasSeveralBoxesUnderIt() {
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(36), width = Length.inches(72))

        assertEquals(
            listOf(inches(36, 4, 70, 32), inches(74, 4, 108, 32)),
            pieces(frames, openings = listOf(window))
                .map { it.bounds }
                .filter { it.top == Length.inches(32) },
        )
    }

    @Test
    fun boxesUnderAWindowAtTheEndOfTheWallKeepTheSideMargin() {
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.Zero)

        assertEquals(
            inches(4, 4, 36, 32),
            pieces(frames, openings = listOf(window)).map { it.bounds }.single { it.top == Length.inches(32) },
        )
    }

    @Test
    fun theMarginAtAnOpeningTightensToFitTheSmallestBox() {
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(48), height = Length.inches(50))

        assertEquals(
            inches(48, 89, 84, 92),
            pieces(frames, openings = listOf(window)).map { it.bounds }.single { it.bottom > window.top },
        )
    }

    @Test
    fun theWallTooShortForABoxUnderAWindowIsLeftBare() {
        val window =
            Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(48), bottom = Length.inches(8))

        assertTrue(
            pieces(frames, openings = listOf(window)).filter { it.cutShort }.all { it.bounds.bottom > window.top },
        )
    }

    @Test
    fun aWindowAboveTheRegionLeavesTheRowWhole() {
        val rail = ChairRail(centerHeight = Length.inches(32), railHeight = Length.inches(3))
        val below = frames.copy(region = Region.BELOW_RAIL)
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(48))

        assertEquals(4, pieces(below, rail, openings = listOf(window)).size)
    }

    @Test
    fun outletsDoNotSplitTheRow() {
        val outlet = Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(60))

        assertEquals(4, pieces(frames, openings = listOf(outlet)).size)
    }

    @Test
    fun beadBoardRunsEdgeToEdgeInEachSegment() {
        val bead = BeadBoard(Length.inches(2), Length.inches(4), Length.inches(1), Region.FULL_HEIGHT)

        val caps = pieces(bead, openings = listOf(door)).filter { it.part == Part.CAP }.map { it.bounds }
        val boards = pieces(bead, openings = listOf(door)).filter { it.part == Part.BEADED_BOARD }.map { it.bounds }

        assertEquals(listOf(inches(0, 95, 144, 96)), caps)
        assertEquals(Length.inches(48), boards.last { it.right <= Length.inches(48) }.right)
        assertEquals(Length.inches(84), boards.first { it.left >= Length.inches(84) }.left)
        assertEquals(12 + 15 + 9, boards.size)
        assertEquals(9, boards.count { it.bottom == Length.inches(80) })
    }

    @Test
    fun beadBoardKeepsItsBoardsInLineAcrossAWindowAndNotchesTheOnesAtItsSides() {
        val bead = BeadBoard(Length.inches(2), Length.inches(4), Length.inches(1), Region.FULL_HEIGHT)
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(50))

        val pieces = pieces(bead, openings = listOf(window))
        val boards = pieces.filter { it.part == Part.BEADED_BOARD }
        val beads = pieces.filter { it.part == Part.BEAD }.map { it.bounds }

        assertTrue(boards.all { it.bounds.left.ticks % Length.inches(4).ticks == 0L })
        assertEquals(
            listOf(
                inches(48, 0, 52, 95) to listOf(inches(50, 36, 52, 84)),
                inches(84, 0, 88, 95) to listOf(inches(84, 36, 86, 84)),
            ),
            boards.filter { it.notches.isNotEmpty() }.map { it.bounds to it.notches },
        )
        assertEquals(
            listOf(Length.Zero to Length.inches(36), Length.inches(84) to Length.inches(95)),
            beads.filter { Length.inches(54) in it.left..it.right }.map { it.bottom to it.top },
        )
    }

    @Test
    fun battensStandAtBothSidesOfTheCasing() {
        val battens =
            BoardAndBatten(Length.inches(2), Length.inches(16), Length.inches(4), Length.inches(1), Region.FULL_HEIGHT)
        val casing = Casing(Length.inches(3))

        val pieces = pieces(battens, casing, openings = listOf(door))
        val (tall, overDoor) =
            pieces.filter { it.part == Part.BATTEN }.map { it.bounds }.partition { it.bottom == Length.Zero }
        val lefts = tall.map { it.left }
        val beside = lefts.filter { it in Length.inches(40)..Length.inches(90) }

        assertEquals(Length.Zero, lefts.first())
        assertEquals(listOf(Length.inches(43), Length.inches(87)), beside)
        assertEquals(Length.inches(142), lefts.last())
        assertEquals(
            listOf(inches(0, 91, 144, 95), inches(0, 95, 144, 96)),
            pieces.filter { it.part == Part.RAIL }.map { it.bounds },
        )
        assertEquals(2, overDoor.size)
        assertTrue(overDoor.all { it.left > Length.inches(45) && it.right < Length.inches(87) })
        assertEquals(
            inches(45, 83, 87, 91),
            pieces.filter { it.part == Part.BACKING }.map { it.bounds }.single { it.bottom > Length.Zero },
        )
    }

    @Test
    fun shiplapRowsAreCutBesideAWindowAndNotchedAtItsSillAndHead() {
        val shiplap = Shiplap(Length.inches(8), Length.Zero)
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(48))

        val boards = pieces(shiplap, openings = listOf(window))

        assertEquals(17, boards.size)
        assertEquals(
            listOf(
                Piece(boards.first().layer, inches(0, 32, 144, 40), Part.BOARD, listOf(inches(48, 36, 84, 40))),
                Piece(boards.first().layer, inches(0, 40, 48, 48), Part.BOARD),
                Piece(boards.first().layer, inches(84, 40, 144, 48), Part.BOARD),
            ),
            boards.filter { it.bounds.bottom in Length.inches(32)..Length.inches(40) },
        )
        assertEquals(
            listOf(inches(48, 80, 84, 84)),
            boards.single { it.bounds.bottom == Length.inches(80) }.notches,
        )
        assertTrue(boards.filter { it.bounds.bottom < Length.inches(32) }.all { it.notches.isEmpty() })
    }
}
