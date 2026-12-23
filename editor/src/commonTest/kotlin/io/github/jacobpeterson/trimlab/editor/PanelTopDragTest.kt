package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PanelTopDragTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val battens = LayerId("battens")
    private val top = HandleId.PanelTop(battens)
    private val editor =
        WallEditor(
            WallDesign(
                wall,
                listOf(TrimLayer(battens, BoardAndBatten.forWall(wall), TrimLayer.DefaultColor)),
                UnitSystem.IMPERIAL,
            ),
        )

    private val height: Length?
        get() =
            (
                editor.state.value.design
                    .layer(battens)
                    ?.spec as BoardAndBatten
            ).top

    private fun drag(to: Length) {
        editor.beginDrag(top)
        editor.dragTo(top, to, Length.Zero)
        editor.endDrag()
    }

    @Test
    fun draggingTheTopSetsTheHeight() {
        drag(Length.inches(60))

        assertEquals(Length.inches(60), height)
    }

    @Test
    fun draggedBackToTheCeilingItFillsWhateverWallItIsOn() {
        drag(Length.inches(60))
        drag(wall.height)
        assertNull(height)

        editor.setWall(wall.width, Length.feetAndInches(9))

        assertEquals(
            Length.feetAndInches(9),
            editor.state.value.scene.handles
                .single { it.id == top }
                .value,
        )
    }

    @Test
    fun theHeightCanBeTyped() {
        editor.setMeasurement(battens, Measurement.PANEL_HEIGHT, Length.inches(54))

        assertEquals(Length.inches(54), height)
    }

    @Test
    fun aRailTakesOver() {
        editor.addLayer(ChairRail(Length.inches(32), Length.inches(3)))

        assertTrue(
            editor.state.value.scene.handles
                .none { it.id == top },
        )
    }
}
