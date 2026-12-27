package io.github.jacobpeterson.trimlab.cutlist

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Balance
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import kotlin.test.Test
import kotlin.test.assertEquals

class CutListTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))

    private fun design(
        vararg layers: Pair<String, TrimSpec>,
        wall: Wall = this.wall,
        units: UnitSystem = UnitSystem.IMPERIAL,
    ) = WallDesign(wall, layers.map { (id, spec) -> TrimLayer(LayerId(id), spec, TrimLayer.DefaultColor) }, units)

    private fun material(
        layer: String,
        part: Part,
        face: Length,
    ) = Material(LayerId(layer), part, face)

    @Test
    fun eachRunIsOneSquareCutTheWidthOfTheWall() {
        val cuts =
            design(
                "base" to Baseboard(Length.inches(4, 1, 4)),
                "rail" to ChairRail(Length.inches(32), Length.inches(3)),
            ).cutList().cuts

        assertEquals(
            listOf(
                Cut(material("base", Part.RUN, Length.inches(4, 1, 4)), Length.inches(144), 1, EndCut.SQUARE),
                Cut(material("rail", Part.RUN, Length.inches(3)), Length.inches(144), 1, EndCut.SQUARE),
            ),
            cuts,
        )
    }

    @Test
    fun battensAreCountedAndEachRailIsItsOwnMaterial() {
        val battens =
            BoardAndBatten(Length.inches(2), Length.inches(10), Length.inches(4), Length.inches(1), Region.FULL_HEIGHT)

        val cuts = design("battens" to battens, wall = Wall(Length.inches(26), Length.inches(30))).cutList().cuts

        assertEquals(
            listOf(
                Cut(material("battens", Part.BATTEN, Length.inches(2)), Length.inches(25), 3, EndCut.SQUARE),
                Cut(material("battens", Part.RAIL, Length.inches(4)), Length.inches(26), 1, EndCut.SQUARE),
                Cut(material("battens", Part.RAIL, Length.inches(1)), Length.inches(26), 1, EndCut.SQUARE),
            ),
            cuts,
        )
    }

    @Test
    fun rippedShiplapBoardsComeFromFullBoards() {
        val shiplap = Shiplap(Length.inches(5), Length.inches(0, 1, 8), Balance.SPLIT, Region.FULL_HEIGHT)

        val cuts = design("shiplap" to shiplap, wall = Wall(Length.inches(96), Length.inches(23))).cutList().cuts

        assertEquals(
            listOf(Cut(material("shiplap", Part.BOARD, Length.inches(5)), Length.inches(96), 5, EndCut.SQUARE)),
            cuts,
        )
    }

    @Test
    fun beadBoardIsFullBoardsTheHeightOfTheRegionUnderOneCap() {
        val beadBoard = BeadBoard(Length.inches(2), Length.inches(6), Length.inches(1), Region.FULL_HEIGHT)

        val cuts = design("bead-board" to beadBoard, wall = Wall(Length.inches(26), Length.inches(40))).cutList().cuts

        assertEquals(
            listOf(
                Cut(material("bead-board", Part.BEADED_BOARD, Length.inches(6)), Length.inches(39), 5, EndCut.SQUARE),
                Cut(material("bead-board", Part.CAP, Length.inches(1)), Length.inches(26), 1, EndCut.SQUARE),
            ),
            cuts,
        )
    }

    @Test
    fun eachBoxIsFourMiteredPiecesMeasuredOnTheLongEdge() {
        val frames =
            PictureFrame(
                boxCount = 2,
                sideMargin = Length.inches(4),
                gap = Length.inches(4),
                topMargin = Length.inches(5),
                bottomMargin = Length.inches(5),
                moldingWidth = Length.inches(1, 1, 4),
                region = Region.FULL_HEIGHT,
            )

        val cuts = design("frames" to frames, wall = Wall(Length.inches(40), Length.inches(30))).cutList().cuts

        val molding = material("frames", Part.BOX, Length.inches(1, 1, 4))
        assertEquals(
            listOf(Cut(molding, Length.inches(14), 4, EndCut.MITER), Cut(molding, Length.inches(20), 4, EndCut.MITER)),
            cuts,
        )
    }

    @Test
    fun anInnerBoxAddsFourMoreMiteredPiecesOfTheSameMolding() {
        val frames =
            PictureFrame(
                2,
                Length.inches(4),
                Length.inches(4),
                Length.inches(5),
                Length.inches(5),
                Length.inches(1),
                Region.FULL_HEIGHT,
                innerBoxGap = Length.inches(2),
            )

        val cuts = design("frames" to frames, wall = Wall(Length.inches(40), Length.inches(30))).cutList().cuts

        val molding = material("frames", Part.BOX, Length.inches(1))
        assertEquals(
            listOf(
                Cut(molding, Length.inches(14), 8, EndCut.MITER),
                Cut(molding, Length.inches(20), 4, EndCut.MITER),
                Cut(molding, Length.inches(8), 4, EndCut.MITER),
            ),
            cuts,
        )
    }

    @Test
    fun stackedBoxesShareTheirWidthCutsAndAddTheUpperHeight() {
        val frames =
            PictureFrame(
                2,
                Length.inches(4),
                Length.inches(4),
                Length.inches(5),
                Length.inches(5),
                Length.inches(1),
                Region.FULL_HEIGHT,
                upperRowHeights = listOf(Length.inches(6)),
            )

        val cuts = design("frames" to frames, wall = Wall(Length.inches(40), Length.inches(30))).cutList().cuts

        val molding = material("frames", Part.BOX, Length.inches(1))
        assertEquals(
            listOf(
                Cut(molding, Length.inches(14), 8, EndCut.MITER),
                Cut(molding, Length.inches(10), 4, EndCut.MITER),
                Cut(molding, Length.inches(6), 4, EndCut.MITER),
            ),
            cuts,
        )
    }

    @Test
    fun boxesThatDifferByLessThanASixteenthShareACut() {
        val frames =
            PictureFrame(
                3,
                Length.inches(4),
                Length.inches(4),
                Length.inches(5),
                Length.inches(5),
                Length.inches(1),
                Region.FULL_HEIGHT,
            )

        val cuts = design("frames" to frames, wall = Wall(Length.inches(100, 1, 64), Length.inches(30))).cutList().cuts

        val molding = material("frames", Part.BOX, Length.inches(1))
        assertEquals(
            listOf(Cut(molding, Length.inches(28), 6, EndCut.MITER), Cut(molding, Length.inches(20), 6, EndCut.MITER)),
            cuts,
        )
    }

    @Test
    fun lengthsAreRoundedToASixteenth() {
        val cuts =
            design(
                "base" to Baseboard(Length.inches(4)),
                wall = Wall(Length.inches(100, 1, 64), wall.height),
            ).cutList().cuts

        assertEquals(Length.inches(100), cuts.single().length)
    }

    @Test
    fun metricLengthsAreRoundedToAMillimetre() {
        val cuts =
            design(
                "base" to Baseboard(Length.millimetres(100)),
                wall = Wall(Length.inches(100), wall.height),
                units = UnitSystem.METRIC,
            ).cutList().cuts

        assertEquals(Length.millimetres(2540), cuts.single().length)
    }

    @Test
    fun cutsAreGroupedByLayer() {
        val list =
            design(
                "base" to Baseboard(Length.inches(4)),
                "rail" to ChairRail(Length.inches(32), Length.inches(3)),
            ).cutList()

        assertEquals(listOf(LayerId("base"), LayerId("rail")), list.byLayer.keys.toList())
    }

    @Test
    fun anEmptyWallNeedsNoCuts() {
        assertEquals(emptyList(), design().cutList().cuts)
    }
}
