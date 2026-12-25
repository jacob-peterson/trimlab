package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.scene.handles.Geometry
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import kotlin.test.Test
import kotlin.test.assertEquals

class OpeningDragTest {
    private val door = OpeningId("door")
    private val window = OpeningId("window")
    private val design =
        WallDesign(
            Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8)),
            emptyList(),
            UnitSystem.IMPERIAL,
            openings =
                listOf(
                    Opening(door, OpeningKind.DOOR, Length.inches(6)),
                    Opening(window, OpeningKind.WINDOW, Length.inches(90)),
                ),
        )

    private fun WallEditor.drag(
        handle: HandleId,
        to: Length,
        pull: Length = Length.Zero,
    ): Guide? {
        beginDrag(handle)
        dragTo(handle, to, pull)
        val guide = state.value.activeGuide
        endDrag()
        return guide
    }

    private fun WallEditor.opening(id: OpeningId) = state.value.design.opening(id)!!

    @Test
    fun movingAnOpeningKeepsItsSize() {
        val editor = WallEditor(design)

        editor.drag(HandleId.OpeningPosition(window), Length.inches(100))

        assertEquals(
            Opening(window, OpeningKind.WINDOW, Length.inches(82)),
            editor.opening(window),
        )
        assertEquals(true, editor.state.value.canUndo)
    }

    @Test
    fun anOpeningSnapsToTheCentreOfTheWall() {
        val editor = WallEditor(design)

        val guide = editor.drag(HandleId.OpeningPosition(window), Length.inches(71), Length.inches(2))

        assertEquals(Guide.FromGeometry(Geometry.CENTRED, Length.inches(72)), guide)
        assertEquals(Length.inches(54), editor.opening(window).left)
    }

    @Test
    fun aWindowSnapsToTheFloorAndItsHeadIntoLineWithTheDoor() {
        val editor = WallEditor(design)

        assertEquals(
            Guide.FromGeometry(Geometry.FLOOR, Length.Zero),
            editor.drag(HandleId.OpeningSill(window), Length.inches(1), Length.inches(2)),
        )
        assertEquals(Length.Zero, editor.opening(window).bottom)

        assertEquals(
            Guide.FromGeometry(Geometry.IN_LINE, Length.inches(80)),
            editor.drag(HandleId.OpeningHeight(window), Length.inches(79), Length.inches(2)),
        )
        assertEquals(Length.inches(80), editor.opening(window).height)
    }

    @Test
    fun resizingAnOpeningKeepsItsLeftAndBottomEdges() {
        val editor = WallEditor(design)

        editor.drag(HandleId.OpeningWidth(door), Length.inches(38))
        editor.drag(HandleId.OpeningHeight(door), Length.inches(84))

        assertEquals(
            Opening(door, OpeningKind.DOOR, Length.inches(6), width = Length.inches(32), height = Length.inches(84)),
            editor.opening(door),
        )
    }

    @Test
    fun openingsSlidePastTheWallUntilOnlyALittleShows() {
        val editor = WallEditor(design)

        editor.drag(HandleId.OpeningPosition(door), -Length.inches(100))
        editor.drag(HandleId.OpeningPosition(window), Length.inches(300))

        assertEquals(Length.inches(3), editor.opening(door).right)
        assertEquals(Length.inches(141), editor.opening(window).left)
        assertEquals(emptyList(), editor.state.value.problems)
    }

    @Test
    fun anOpeningSnapsFlushWithTheEdgeOfTheWall() {
        val editor = WallEditor(design)

        val guide = editor.drag(HandleId.OpeningPosition(door), Length.inches(17), Length.inches(2))

        assertEquals(Guide.FromGeometry(Geometry.WALL_EDGE, Length.inches(18)), guide)
        assertEquals(Length.Zero, editor.opening(door).left)
    }

    @Test
    fun gripsStayOnThePartOfAnOpeningThatShows() {
        val editor = WallEditor(design)
        editor.drag(HandleId.OpeningPosition(window), Length.inches(144))

        val grips =
            editor.state.value.scene.handles
                .filter { it.id is HandleId.OfOpening && (it.id as HandleId.OfOpening).opening == window && it.gripped }

        assertEquals(
            listOf(HandleId.OpeningPosition(window), HandleId.OpeningSill(window), HandleId.OpeningHeight(window)),
            grips.map { it.id },
        )
        assertEquals(setOf(Length.inches(135)), grips.map { it.at.x }.toSet())
    }

    @Test
    fun anOutletStaysOnTheWall() {
        val outlet = Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(60))
        val editor = WallEditor(design.copy(openings = listOf(outlet)))

        editor.drag(HandleId.OpeningPosition(outlet.id), -Length.inches(10))

        assertEquals(Length.Zero, editor.opening(outlet.id).left)
    }

    @Test
    fun anOpeningPastTheWallKeepsItsShareWhenTheWallIsMeasured() {
        val editor = WallEditor(design)
        editor.drag(HandleId.OpeningPosition(window), Length.inches(144))

        editor.setWall(Length.inches(288), Length.feetAndInches(8), openingsStretch = true)

        assertEquals(Length.inches(252), editor.opening(window).left)
        assertEquals(Length.inches(324), editor.opening(window).right)
    }

    @Test
    fun anOutletMovesBothWaysInOneUndoableDrag() {
        val outlet = Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(60))
        val editor = WallEditor(design.copy(openings = design.openings + outlet))
        val grip = HandleId.OpeningPosition(outlet.id)

        editor.beginDrag(grip)
        editor.dragTo(grip, Length.inches(71), Length.inches(2), across = Length.inches(1))

        assertEquals(Guide.FromGeometry(Geometry.CENTRED, Length.inches(72)), editor.state.value.activeGuide)
        assertEquals(Guide.FromGeometry(Geometry.FLOOR, Length.Zero), editor.state.value.crossingGuide)

        editor.dragTo(grip, Length.inches(50), Length.Zero, across = Length.inches(20))
        editor.endDrag()

        assertEquals(
            outlet.copy(left = Length.inches(50) - outlet.width / 2, bottom = Length.inches(20)),
            editor.opening(outlet.id),
        )
        editor.undo()
        assertEquals(outlet, editor.opening(outlet.id))
    }

    @Test
    fun aDoorStaysOnTheFloor() {
        val handles =
            WallEditor(design)
                .state.value.scene.handles

        assertEquals(
            listOf(HandleId.OpeningPosition(door), HandleId.OpeningWidth(door), HandleId.OpeningHeight(door)),
            handles.map { it.id }.filter { it is HandleId.OfOpening && it.opening == door },
        )
    }
}
