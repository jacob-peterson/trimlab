package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Balance
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.WideColumn
import io.github.jacobpeterson.trimlab.scene.handles.Geometry
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PanelDragTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val frames = LayerId("frames")
    private val pull = Length.inches(1, 1, 2)

    private fun editor(frame: PictureFrame = PictureFrame.forWall(wall)) =
        WallEditor(WallDesign(wall, listOf(TrimLayer(frames, frame, TrimLayer.DefaultColor)), UnitSystem.IMPERIAL))

    private val WallEditor.frame: PictureFrame get() =
        state.value.design
            .layer(frames)
            ?.spec as PictureFrame

    private fun WallEditor.drag(
        handle: HandleId,
        by: Length,
    ) {
        val from =
            state.value.scene.layerHandles
                .single { it.id == handle }
                .value
        beginDrag(handle)
        dragTo(handle, from + by, pull)
    }

    @Test
    fun draggingTheFirstBoxEdgePastHalfABoxAddsOrRemovesOne() {
        val editor = editor()
        val count = HandleId.BoxCount(frames)
        val edge = Length.inches(35)

        editor.drag(count, -Length.inches(15))
        assertEquals(4, editor.frame.boxCount)

        editor.dragTo(count, edge - Length.inches(16), pull)
        assertEquals(5, editor.frame.boxCount)

        editor.dragTo(count, edge + Length.inches(16), pull)
        assertEquals(3, editor.frame.boxCount)
    }

    @Test
    fun aSecondRowTakesAThirdOfTheBoxHeightInOneUndoEntry() {
        val editor = editor()

        editor.setBoxRows(frames, 2)

        assertEquals(listOf(Length.inches(28)), editor.frame.upperRowHeights)
        assertTrue(editor.state.value.canUndo)
        editor.undo()
        assertEquals(emptyList(), editor.frame.upperRowHeights)
    }

    @Test
    fun theUpperBoxHeightLandsOnTheGrid() {
        val editor = editor(PictureFrame.forWall(wall).copy(topMargin = Length.inches(4, 1, 8)))

        editor.setBoxRows(frames, 2)

        assertEquals(listOf(Length.inches(27, 15, 16)), editor.frame.upperRowHeights)
    }

    @Test
    fun noRowIsAddedPastTheMostThatFit() {
        val editor = editor()
        val most = editor.frame.mostRowsIn(wall.height)

        editor.setBoxRows(frames, most)
        editor.setBoxRows(frames, most + 1)

        assertEquals(most, editor.frame.rows)
    }

    @Test
    fun addingAChairRailOverTwoRowsKeepsTheirProportions() {
        val editor = editor()
        editor.setBoxRows(frames, 2)

        editor.addLayer(ChairRail.forWall(wall))

        assertEquals(emptyList(), editor.state.value.problems)
        assertEquals(
            8,
            editor.state.value.scene.pieces
                .count { it.layer == frames },
        )
        assertEquals(listOf(Length.inches(6, 1, 4)), editor.frame.upperRowHeights)
    }

    @Test
    fun removingTheRailGivesTheRowsTheirHeightBack() {
        val editor = editor()
        editor.setBoxRows(frames, 2)
        val tall = editor.frame.upperRowHeights

        editor.addLayer(ChairRail.forWall(wall))
        editor.deleteLayer(
            editor.state.value.design.layers
                .last()
                .id,
        )

        assertEquals(tall, editor.frame.upperRowHeights)
    }

    @Test
    fun draggingTheRailDownSqueezesTheRowsBelowItInProportion() {
        val editor = editor()
        editor.setBoxRows(frames, 2)
        editor.addLayer(ChairRail.forWall(wall))
        val rail =
            HandleId.Of(
                editor.state.value.design.layers
                    .last()
                    .id,
                Measurement.RAIL_CENTER_HEIGHT,
            )

        editor.drag(rail, -Length.inches(5))

        assertEquals(emptyList(), editor.state.value.problems)
        assertEquals(listOf(Length.inches(4, 9, 16)), editor.frame.upperRowHeights)
    }

    @Test
    fun choosingTheRowsAlreadyThereRecordsNothing() {
        val editor = editor()

        editor.setBoxRows(frames, 1)

        assertEquals(false, editor.state.value.canUndo)
    }

    @Test
    fun raisingTheSplitBetweenRowsShortensTheUpperBox() {
        val editor = editor(PictureFrame.forWall(wall).copy(upperRowHeights = listOf(Length.inches(6))))

        editor.drag(HandleId.RowSplit(frames, 0), Length.inches(2))

        assertEquals(listOf(Length.inches(4)), editor.frame.upperRowHeights)
    }

    @Test
    fun raisingAMiddleSplitGrowsTheRowBelowItAndShrinksTheRowAbove() {
        val rows = listOf(Length.inches(10), Length.inches(8))
        val editor = editor(PictureFrame.forWall(wall).copy(upperRowHeights = rows))

        editor.drag(HandleId.RowSplit(frames, 1), Length.inches(2))

        assertEquals(listOf(Length.inches(12), Length.inches(6)), editor.frame.upperRowHeights)
    }

    @Test
    fun steppingTheBoxCountEdgeLeftAddsOneBoxAndRightTakesOneAway() {
        val editor = editor()
        val count = HandleId.BoxCount(frames)

        editor.stepHandle(count, -1)
        assertEquals(5, editor.frame.boxCount)

        editor.stepHandle(count, 1)
        editor.stepHandle(count, 1)
        assertEquals(3, editor.frame.boxCount)

        editor.undo()
        assertEquals(4, editor.frame.boxCount)
    }

    @Test
    fun steppingTheSideMarginMovesItOneSnapStep() {
        val editor = editor()
        val margin = PictureFrame.forWall(wall).sideMargin

        editor.stepHandle(HandleId.Of(frames, Measurement.SIDE_MARGIN), 3)

        assertEquals(margin + Length.inches(0, 3, 16), editor.frame.sideMargin)
    }

    @Test
    fun aBoxCountDragIsOneUndoEntry() {
        val editor = editor()
        val count = HandleId.BoxCount(frames)

        editor.drag(count, -Length.inches(16))
        editor.dragTo(count, Length.inches(5), pull)
        editor.endDrag()
        assertEquals(5, editor.frame.boxCount)
        assertTrue(editor.state.value.canUndo)

        editor.undo()
        assertEquals(4, editor.frame.boxCount)
    }

    @Test
    fun theSideMarginDragsOntoTheGapAndNamesTheGuide() {
        val editor = editor(PictureFrame.forWall(wall).copy(sideMargin = Length.inches(6)))
        val margin = HandleId.Of(frames, Measurement.SIDE_MARGIN)

        editor.drag(margin, -Length.inches(1, 1, 2))

        assertEquals(Length.inches(4), editor.frame.sideMargin)
        val equal = Guide.FromGeometry(Geometry.EQUAL_MARGIN_AND_GAP, Length.inches(4))
        assertEquals(equal, editor.state.value.activeGuide)
    }

    @Test
    fun theGapDragsOntoTheMarginAndOffItOntoTheGrid() {
        val editor = editor(PictureFrame.forWall(wall).copy(gap = Length.inches(2)))
        val gap = HandleId.Of(frames, Measurement.BOX_GAP)

        editor.drag(gap, Length.inches(1, 1, 2))
        assertEquals(Length.inches(4), editor.frame.gap)

        editor.dragTo(gap, Length.inches(7) + Length(5), pull)
        assertEquals(Length.inches(7), editor.frame.gap)
        assertEquals(null, editor.state.value.activeGuide)
    }

    @Test
    fun draggingTheBattenSpacingChangesTheTargetAndTheEnginePicksTheCount() {
        val battens = LayerId("battens")
        val editor =
            WallEditor(
                WallDesign(
                    wall,
                    listOf(TrimLayer(battens, BoardAndBatten.forWall(wall), TrimLayer.DefaultColor)),
                    UnitSystem.IMPERIAL,
                ),
            )
        val spacing = HandleId.Of(battens, Measurement.BATTEN_SPACING)

        fun count() =
            editor.state.value.scene.pieces
                .count { it.layer == battens } - 3

        assertEquals(9, count())
        editor.drag(spacing, Length.inches(8))
        editor.endDrag()

        val spec =
            editor.state.value.design
                .layer(battens)
                ?.spec as BoardAndBatten
        assertEquals(Length.inches(24), spec.targetSpacing)
        assertEquals(6, count())
    }

    @Test
    fun movingPictureFramesAboveTheRailRefitsTheirRowsInOneUndoEntry() {
        val design =
            WallDesign(
                wall,
                listOf(
                    TrimLayer(LayerId("rail"), ChairRail(Length.inches(32), Length.inches(2)), TrimLayer.DefaultColor),
                    TrimLayer(
                        frames,
                        PictureFrame.forWall(wall).withRows(2, Length.inches(31)),
                        TrimLayer.DefaultColor,
                    ),
                ),
                UnitSystem.IMPERIAL,
            )
        val editor = WallEditor(design)

        editor.setSpec(frames, editor.frame.withRegion(Region.ABOVE_RAIL))

        assertEquals(Region.ABOVE_RAIL, editor.frame.region)
        assertTrue(editor.frame.upperRowHeights.single() > Length.inches(10))
        editor.undo()
        assertEquals(design, editor.state.value.design)
    }

    @Test
    fun aLayerChangesItsSettingsButNotItsKind() {
        val shiplap = LayerId("shiplap")
        val rail = LayerId("rail")
        val editor =
            WallEditor(
                WallDesign(
                    wall,
                    listOf(
                        TrimLayer(shiplap, Shiplap.forWall(wall), TrimLayer.DefaultColor),
                        TrimLayer(rail, ChairRail(Length.inches(32), Length.inches(2)), TrimLayer.DefaultColor),
                    ),
                    UnitSystem.IMPERIAL,
                ),
            )

        val toppedOff = Shiplap.forWall(wall).copy(balance = Balance.TOP)
        editor.setSpec(shiplap, toppedOff)
        editor.setSpec(rail, toppedOff)

        assertEquals(
            Balance.TOP,
            (
                editor.state.value.design
                    .layer(shiplap)
                    ?.spec as Shiplap
            ).balance,
        )
        editor.undo()
        assertFalse(editor.state.value.canUndo)
    }

    @Test
    fun draggingTheBeadSpacingSnapsToACentreBead() {
        val beadBoard = LayerId("bead-board")
        val editor =
            WallEditor(
                WallDesign(
                    wall,
                    listOf(TrimLayer(beadBoard, BeadBoard.forWall(wall), TrimLayer.DefaultColor)),
                    UnitSystem.IMPERIAL,
                ),
            )
        val spacing = HandleId.Of(beadBoard, Measurement.BEAD_SPACING)

        editor.drag(spacing, Length.inches(1, 5, 8))
        assertEquals(Length.inches(3, 3, 8), editor.beadSpacing(beadBoard))

        editor.dragTo(spacing, Length.inches(1, 7, 8), pull)
        editor.endDrag()
        assertEquals(Length.inches(1, 3, 4), editor.beadSpacing(beadBoard))
    }

    @Test
    fun draggingTheBoardFaceUpWidensEveryBoardInOneUndoEntry() {
        val shiplap = LayerId("shiplap")
        val editor =
            WallEditor(
                WallDesign(
                    wall,
                    listOf(TrimLayer(shiplap, Shiplap.forWall(wall), TrimLayer.DefaultColor)),
                    UnitSystem.IMPERIAL,
                ),
            )
        val face = HandleId.Of(shiplap, Measurement.BOARD_FACE)

        editor.drag(face, Length.inches(2, 1, 4))
        editor.endDrag()

        assertEquals(
            Length.inches(7, 1, 2),
            (
                editor.state.value.design
                    .layer(shiplap)
                    ?.spec as Shiplap
            ).boardFace,
        )
        editor.undo()
        assertEquals(
            Shiplap.forWall(wall),
            editor.state.value.design
                .layer(shiplap)
                ?.spec,
        )
    }

    private fun WallEditor.beadSpacing(layer: LayerId): Length =
        (
            state.value.design
                .layer(layer)
                ?.spec as BeadBoard
        ).beadSpacing

    private val wideFrame = PictureFrame.forWall(wall).copy(boxCount = 3, wideColumn = WideColumn(1, Length.inches(64)))

    @Test
    fun draggingTheWideColumnsEdgeKeepsTheEdgeUnderTheFinger() {
        val editor = editor(wideFrame)
        val wide = HandleId.WideColumn(frames)

        editor.drag(wide, Length.inches(5))

        assertEquals(Length.inches(74), editor.frame.wideColumn?.width)
        assertEquals(
            Length.inches(104 + 5),
            editor.state.value.scene.handles
                .single { it.id == wide }
                .at.x,
        )
        editor.endDrag()
        editor.undo()
        assertEquals(wideFrame, editor.frame)
    }

    @Test
    fun theLastColumnWidensToTheLeft() {
        val editor = editor(wideFrame.copy(wideColumn = WideColumn(2, Length.inches(64))))

        editor.drag(HandleId.WideColumn(frames), -Length.inches(8))

        assertEquals(Length.inches(72), editor.frame.wideColumn?.width)
    }

    @Test
    fun aWideColumnThatNoLongerFitsIsKeptAtTheWidthDrawn() {
        val editor = editor(wideFrame.copy(sideMargin = Length.inches(50)))

        editor.setSpec(frames, editor.frame.copy(wideColumn = WideColumn(0, Length.inches(64))))

        assertEquals(Length.inches(36) - editor.frame.smallestBox * 2, editor.frame.wideColumn?.width)
    }

    @Test
    fun aNarrowerWallKeepsTheColumnsInProportion() {
        val editor = editor(wideFrame)

        editor.setWall(Length.inches(80), wall.height)

        assertEquals(Length.inches(32), editor.frame.wideColumn?.width)
    }

    @Test
    fun framesMoveBothWaysAtOnceWithoutChangingSize() {
        val editor =
            editor(PictureFrame.forWall(wall).copy(sideMargin = Length.inches(20), topMargin = Length.inches(30)))
        val before = editor.boxes()

        editor.beginDrag(HandleId.Of(frames, Measurement.FRAMES_FROM_LEFT))
        editor.dragTo(
            HandleId.Of(frames, Measurement.FRAMES_FROM_LEFT),
            Length.inches(27),
            Length.Zero,
            across = Length.inches(9),
        )
        editor.endDrag()

        val after = editor.boxes()
        assertEquals(before.map { it.width to it.height }, after.map { it.width to it.height })
        assertEquals(before.first().left + Length.inches(7), after.first().left)
        assertEquals(Length.inches(9), after.first().bottom)
        editor.undo()
        assertEquals(before, editor.boxes())
    }

    @Test
    fun aHeightIsSetFromTheBottomUp() {
        val editor = editor()

        editor.setMeasurement(frames, Measurement.FRAME_HEIGHT, Length.inches(40))

        assertEquals(Length.inches(4), editor.boxes().first().bottom)
        assertEquals(Length.inches(44), editor.boxes().first().top)
    }

    @Test
    fun framesCannotBeMadeTallerThanTheRoomAboveThem() {
        val editor = editor()
        val before = editor.frame

        editor.setMeasurement(frames, Measurement.FRAME_HEIGHT, Length.inches(95))

        assertEquals(before, editor.frame)
    }

    @Test
    fun aCornerChangesTheWidthAndHeightAndLeavesTheOppositeCornerAlone() {
        val corners = listOf(true, false).flatMap { left -> listOf(true, false).map { top -> left to top } }
        for ((left, top) in corners) {
            val editor = editor(wideFrame)
            val corner = HandleId.FrameCorner(frames, onLeft = left, onTop = top)
            val before = editor.outline()
            val handles = editor.state.value.scene.handles
            val grabbed = handles.single { it.id == corner }
            val crossing = handles.single { it.id == grabbed.crossing }
            val inwards = Length.inches(if (left) 20 else -20)
            val upwards = Length.inches(if (top) -30 else 30)

            editor.beginDrag(corner)
            for (share in listOf(2, 1)) {
                editor.dragTo(
                    corner,
                    grabbed.value + inwards / share,
                    Length.Zero,
                    across = crossing.value + upwards / share,
                )
            }
            editor.endDrag()

            val expected =
                Rect(
                    left = if (left) before.left + inwards else before.left,
                    bottom = if (top) before.bottom else before.bottom + upwards,
                    right = if (left) before.right else before.right + inwards,
                    top = if (top) before.top + upwards else before.top,
                )
            assertEquals(expected, editor.outline())
            assertEquals(Length.inches(54), editor.frame.wideColumn?.width)
            editor.undo()
            assertEquals(before, editor.outline())
        }
    }

    @Test
    fun aWidthIsSetFromTheLeftAndMakesRoomToMoveSideways() {
        val editor = editor()

        editor.setMeasurement(frames, Measurement.FRAMES_WIDTH, Length.inches(80))
        assertEquals(Length.inches(4), editor.outline().left)
        assertEquals(Length.inches(84), editor.outline().right)

        editor.setMeasurement(frames, Measurement.FRAMES_FROM_LEFT, Length.inches(50))
        assertEquals(Length.inches(50), editor.outline().left)
        assertEquals(Length.inches(130), editor.outline().right)
    }

    private fun editorBesideADoor(left: Length): WallEditor {
        val door = Opening(OpeningId("door"), OpeningKind.DOOR, left)
        val layer = TrimLayer(frames, PictureFrame.forWall(wall), TrimLayer.DefaultColor)
        return WallEditor(WallDesign(wall, listOf(layer), UnitSystem.IMPERIAL, openings = listOf(door)))
    }

    private fun WallEditor.edge(
        onLeft: Boolean,
        onTop: Boolean,
        by: Length,
    ): Pair<List<Rect>, List<Rect>> {
        val before = boxes()
        drag(HandleId.FrameCorner(frames, onLeft, onTop), by)
        endDrag()
        return before to boxes()
    }

    @Test
    fun theTopLeftCornerIsOnTheFrameOverADoorAndMovesOnlyThatFrame() {
        for (left in listOf(Length.Zero, Length.inches(5))) {
            val editor = editorBesideADoor(left)
            val over = editor.boxes().minBy { it.left }
            val corner =
                editor.state.value.scene.handles
                    .single { it.id == HandleId.FrameCorner(frames, onLeft = true, onTop = true) }
            assertEquals(over.left to over.top, corner.at.x to corner.at.y)

            val (before, after) = editor.edge(onLeft = true, onTop = true, by = Length.inches(6))

            assertEquals(before.map { if (it == over) it.copy(left = it.left + Length.inches(6)) else it }, after)
        }
    }

    @Test
    fun theCornerBesideADoorMovesAwayFromItAndLeavesTheOthersAlone() {
        val editor = editorBesideADoor(Length.Zero)

        val (before, after) = editor.edge(onLeft = true, onTop = false, by = Length.inches(6))

        assertEquals(before.size, after.size)
        assertEquals(before.minBy { it.left }, after.minBy { it.left })
        assertEquals(before.maxOf { it.right }, after.maxOf { it.right })
        assertEquals(
            before.filter { it.bottom == Length.inches(4) }.minOf { it.left } + Length.inches(6),
            after.filter { it.bottom == Length.inches(4) }.minOf { it.left },
        )
    }

    private fun WallEditor.outline() = boxes().reduce(Rect::joinedWith)

    private fun WallEditor.boxes() =
        state.value.scene.pieces
            .filter { it.layer == frames }
            .map { it.rect }
}
