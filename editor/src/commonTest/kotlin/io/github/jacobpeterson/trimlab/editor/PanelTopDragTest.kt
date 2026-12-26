package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.WainscotSpec
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PanelTopDragTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val panel = LayerId("panel")
    private val top = HandleId.Of(panel, Measurement.PANEL_HEIGHT)
    private val wainscots = listOf(BoardAndBatten.forWall(wall), BeadBoard.forWall(wall))

    private fun editing(spec: WainscotSpec) =
        WallEditor(WallDesign(wall, listOf(TrimLayer(panel, spec, TrimLayer.DefaultColor)), UnitSystem.IMPERIAL))

    private val WallEditor.height: Length?
        get() =
            (
                state.value.design
                    .layer(panel)
                    ?.spec as WainscotSpec
            ).top

    private val WallEditor.topHandle: Handle?
        get() =
            state.value.scene.handles
                .singleOrNull { it.id == top }

    private fun WallEditor.drag(to: Length) {
        beginDrag(top)
        dragTo(top, to, Length.Zero)
        endDrag()
    }

    @Test
    fun aNewPanelReachesHalfwayUpTheWallAndItsTopSnapsBackThere() {
        for (spec in wainscots) {
            val handle = editing(spec).topHandle

            assertEquals(Length.inches(48), handle?.value)
            assertEquals(listOf(Length.inches(48)), handle?.rules?.magnets?.map { it.at })
        }
    }

    @Test
    fun draggingTheTopSetsTheHeight() {
        for (spec in wainscots) {
            val editor = editing(spec)
            editor.drag(Length.inches(60))

            assertEquals(Length.inches(60), editor.height)
        }
    }

    @Test
    fun draggedToTheCeilingItFillsWhateverWallItIsOn() {
        for (spec in wainscots) {
            val editor = editing(spec)
            editor.drag(wall.height)
            assertNull(editor.height)

            editor.setWall(wall.width, Length.feetAndInches(9))

            assertEquals(Length.feetAndInches(9), editor.topHandle?.value)
        }
    }

    @Test
    fun theHeightCanBeTyped() {
        for (spec in wainscots) {
            val editor = editing(spec)
            editor.setMeasurement(panel, Measurement.PANEL_HEIGHT, Length.inches(54))

            assertEquals(Length.inches(54), editor.height)
        }
    }

    @Test
    fun aRailTakesOver() {
        for (spec in wainscots) {
            val editor = editing(spec)
            editor.addLayer(ChairRail(Length.inches(32), Length.inches(3)))

            assertNull(editor.topHandle)
        }
    }
}
