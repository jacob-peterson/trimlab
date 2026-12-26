package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import kotlin.test.Test
import kotlin.test.assertEquals

class RunEdgeDragTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val base = LayerId("base")
    private val crown = LayerId("crown")
    private val design =
        WallDesign(
            wall,
            listOf(
                TrimLayer(base, Baseboard(Length.inches(4, 1, 4)), TrimLayer.DefaultColor),
                TrimLayer(crown, Crown(Length.inches(3, 5, 8)), TrimLayer.DefaultColor),
            ),
            UnitSystem.IMPERIAL,
        )

    @Test
    fun draggingTheBaseboardsTopEdgeSetsItsHeight() {
        val editor = WallEditor(design)

        editor.beginDrag(HandleId.Of(base, Measurement.BASEBOARD_HEIGHT))
        editor.dragTo(HandleId.Of(base, Measurement.BASEBOARD_HEIGHT), Length.inches(5, 3, 16), Length.Zero)
        editor.endDrag()

        assertEquals(
            Baseboard(Length.inches(5, 3, 16)),
            editor.state.value.design
                .layer(base)
                ?.spec,
        )
        assertEquals(true, editor.state.value.canUndo)
    }

    @Test
    fun draggingTheCrownsBottomEdgeDownDeepensItsDrop() {
        val editor = WallEditor(design)

        editor.beginDrag(HandleId.CrownDrop(crown))
        editor.dragTo(HandleId.CrownDrop(crown), Length.inches(91), Length.Zero)
        editor.endDrag()

        assertEquals(
            Crown(Length.inches(5)),
            editor.state.value.design
                .layer(crown)
                ?.spec,
        )
    }
}
