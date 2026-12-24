package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.GridPanel
import io.github.jacobpeterson.trimlab.model.trim.Slats
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.scene.handles.Geometry
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import kotlin.test.Test
import kotlin.test.assertEquals

class SlatsAndGridDragTest {
    private val wall = Wall(Length.inches(98), Length.inches(98))
    private val layer = LayerId("trim")
    private val grid = GridPanel(Length.inches(2), Length.inches(22), Length.inches(30))

    private fun editing(spec: TrimSpec) =
        WallEditor(WallDesign(wall, listOf(TrimLayer(layer, spec, TrimLayer.DefaultColor)), UnitSystem.IMPERIAL))

    private fun WallEditor.drag(
        handle: HandleId,
        to: Length,
        pull: Length = Length.Zero,
    ): TrimSpec? {
        beginDrag(handle)
        dragTo(handle, to, pull)
        endDrag()
        return state.value.design
            .layer(layer)
            ?.spec
    }

    @Test
    fun draggingTheSecondSlatSetsTheGap() {
        val slats = Slats(Length.inches(2), Length.inches(1))

        assertEquals(
            slats.copy(targetGap = Length.inches(3)),
            editing(slats).drag(HandleId.SlatGap(layer), Length.inches(3)),
        )
    }

    @Test
    fun theHeightGripSitsOnTheMiddleSlat() {
        val top =
            editing(Slats(Length.inches(2), Length.inches(1)))
                .state.value.scene.handles
                .single { it.id == HandleId.PanelTop(layer) }

        assertEquals(Length.inches(49), top.at.x)
    }

    @Test
    fun aGridsColumnsAndRowsAreDraggedApart() {
        assertEquals(
            grid.copy(targetSpacing = Length.inches(14)),
            editing(grid).drag(HandleId.BattenSpacing(layer), Length.inches(14)),
        )
        assertEquals(
            grid.copy(targetRowSpacing = Length.inches(10)),
            editing(grid).drag(HandleId.RowSpacing(layer), Length.inches(10)),
        )
    }

    @Test
    fun rowsSnapToMakeSquares() {
        val editor = editing(grid)
        val rules =
            editor.state.value.scene.handles
                .single { it.id == HandleId.RowSpacing(layer) }
                .rules

        assertEquals(listOf<Guide>(Guide.FromGeometry(Geometry.SQUARE, Length.inches(22))), rules.magnets)
        assertEquals(
            grid.copy(targetRowSpacing = Length.inches(22)),
            editor.drag(HandleId.RowSpacing(layer), Length.inches(23), pull = Length.inches(2)),
        )
    }
}
