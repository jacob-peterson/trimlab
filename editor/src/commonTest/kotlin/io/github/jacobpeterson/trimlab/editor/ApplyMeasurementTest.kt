package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.measure.WallGeometry
import io.github.jacobpeterson.trimlab.measure.WallMeasurement
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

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
}
