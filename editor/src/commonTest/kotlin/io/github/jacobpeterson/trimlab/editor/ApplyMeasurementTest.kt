package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.measure.MeasuredOpening
import io.github.jacobpeterson.trimlab.measure.WallGeometry
import io.github.jacobpeterson.trimlab.measure.WallMeasurement
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ApplyMeasurementTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val empty = WallDesign(wall, emptyList(), UnitSystem.IMPERIAL)

    @Test
    fun aMeasuredWallIsRoundedToASixteenthInOneUndoEntry() {
        val editor = WallEditor(empty)

        editor.applyMeasurement(WallMeasurement(WallGeometry.metres(3.6), WallGeometry.metres(2.44)))

        assertEquals(Wall(Length.inches(141, 3, 4), Length.inches(96, 1, 16)), editor.state.value.design.wall)
        editor.undo()
        assertEquals(wall, editor.state.value.design.wall)
        assertFalse(editor.state.value.canUndo)
    }

    @Test
    fun aMetricWallIsRoundedToAMillimetre() {
        val editor = WallEditor(empty.copy(units = UnitSystem.METRIC))

        editor.applyMeasurement(WallMeasurement(WallGeometry.metres(3.6004), WallGeometry.metres(2.4396)))

        assertEquals(Wall(Length.millimetres(3600), Length.millimetres(2440)), editor.state.value.design.wall)
    }

    @Test
    fun anEmptyMeasurementChangesNothing() {
        val editor = WallEditor(empty)

        editor.applyMeasurement(WallMeasurement(Length.Zero, WallGeometry.metres(2.4)))

        assertEquals(wall, editor.state.value.design.wall)
        assertFalse(editor.state.value.canUndo)
    }

    @Test
    fun anOpeningReachingTheFloorIsADoorAndAnyOtherIsAWindow() {
        val editor = WallEditor(empty)

        editor.applyMeasurement(measured(door, window))

        assertEquals(
            listOf(
                Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(12)),
                Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(84)),
            ),
            editor.state.value.design.openings,
        )
    }

    @Test
    fun aClosetDoorMeasuredOffTheFloorAndPastTheEdgeLandsOnTheWall() {
        val editor = WallEditor(empty)
        val closet = MeasuredOpening(Length.inches(94), Length.inches(4), Length.inches(54), Length.inches(80))

        editor.applyMeasurement(WallMeasurement(Length.inches(143), Length.inches(96, 7, 8), listOf(closet)))

        assertEquals(
            listOf(Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(89), width = Length.inches(54))),
            editor.state.value.design.openings,
        )
    }

    @Test
    fun theWallAndItsOpeningsAreOneUndoEntry() {
        val editor = WallEditor(empty)

        editor.applyMeasurement(measured(door, window))
        editor.undo()

        assertEquals(empty, editor.state.value.design)
        assertFalse(editor.state.value.canUndo)
    }

    @Test
    fun scanningAnOpeningAgainReplacesTheOldOne() {
        val editor = WallEditor(empty)
        editor.applyMeasurement(measured(door, window))
        editor.selectOpening(OpeningId("door"))

        editor.applyMeasurement(measured(door.copy(left = Length.inches(14))))

        assertEquals(
            listOf(
                Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(84)),
                Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(14)),
            ),
            editor.state.value.design.openings,
        )
        assertTrue(
            editor.state.value.problems
                .isEmpty(),
        )
    }

    @Test
    fun aScanWithoutOpeningsKeepsTheOnesThere() {
        val editor = WallEditor(empty)
        editor.addOpening(OpeningKind.WINDOW)
        val placed = editor.state.value.design.openings

        editor.applyMeasurement(measured())

        assertEquals(placed, editor.state.value.design.openings)
    }

    @Test
    fun anOutletUnderAMeasuredOpeningStays() {
        val outlet = Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(20))
        val editor = WallEditor(empty.copy(openings = listOf(outlet)))

        editor.applyMeasurement(measured(door))

        assertEquals(
            listOf("outlet", "door"),
            editor.state.value.design.openings
                .map { it.id.value },
        )
    }

    private val door = MeasuredOpening(Length.inches(12), Length.inches(1), Length.inches(36), Length.inches(80))
    private val window = MeasuredOpening(Length.inches(84), Length.inches(36), Length.inches(36), Length.inches(48))

    private fun measured(vararg openings: MeasuredOpening) = WallMeasurement(wall.width, wall.height, openings.toList())
}
